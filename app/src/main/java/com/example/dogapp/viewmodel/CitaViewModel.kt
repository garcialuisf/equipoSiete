// ViewModel que gestiona el estado y la lógica de presentación de citas para la interfaz de usuario.
package com.example.dogapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dogapp.model.Cita
import com.example.dogapp.repository.CitaRepository
import com.example.dogapp.repository.RazaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@HiltViewModel
class CitaViewModel @Inject constructor(
    private val repository: CitaRepository,
    private val razaRepository: RazaRepository,
) : ViewModel() {

    enum class EstadoCreacion { INICIAL, GUARDANDO, GUARDADA, ERROR }

    enum class EstadoEdicion { INICIAL, CARGANDO, LISTA, NO_DISPONIBLE, GUARDANDO, GUARDADA, ERROR }

    enum class EstadoEliminacion { INICIAL, EN_CURSO, ELIMINADA, NO_DISPONIBLE, ERROR }

    private val _estadoEliminacion = MutableLiveData(EstadoEliminacion.INICIAL)
    val estadoEliminacion: LiveData<EstadoEliminacion> get() = _estadoEliminacion

    private val _estadoCreacion = MutableLiveData(EstadoCreacion.INICIAL)
    val estadoCreacion: LiveData<EstadoCreacion> get() = _estadoCreacion
    private val _estadoEdicion = MutableLiveData(EstadoEdicion.INICIAL)
    val estadoEdicion: LiveData<EstadoEdicion> get() = _estadoEdicion
    private var citaIdEdicion: String? = null

    private val _listaCitas = MutableLiveData<List<Cita>>()
    val listaCitas: LiveData<List<Cita>> get() = _listaCitas

    private var solicitudCarga = 0
    private val _citaSeleccionada = MutableLiveData<Cita?>()
    val citaSeleccionada: LiveData<Cita?> get() = _citaSeleccionada

    init {
        cargarCitas()
    }

    fun cargarCitas() {
        repository.obtenerCitas { citas ->
            _listaCitas.value = citas
        }
    }

    fun guardarNuevaCita(cita: Cita) {
        val estado = _estadoCreacion.value
        if (estado != EstadoCreacion.INICIAL && estado != EstadoCreacion.ERROR) return

        _estadoCreacion.value = EstadoCreacion.GUARDANDO
        viewModelScope.launch {
            val imagenUrl = try {
                razaRepository.obtenerImagenPorRaza(cita.raza)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _estadoCreacion.value = EstadoCreacion.ERROR
                return@launch
            }
            repository.guardarCita(cita.copy(imagenUrl = imagenUrl)) { exito ->
                if (exito) {
                    cargarCitas()
                    _estadoCreacion.value = EstadoCreacion.GUARDADA
                } else {
                    _estadoCreacion.value = EstadoCreacion.ERROR
                }
            }
        }
    }

    fun consumirErrorCreacion() {
        if (_estadoCreacion.value == EstadoCreacion.ERROR) {
            _estadoCreacion.value = EstadoCreacion.INICIAL
        }
    }

    fun eliminarCitaSeleccionada(id: String) {
        if (_estadoEliminacion.value != EstadoEliminacion.INICIAL) return
        val cita = _citaSeleccionada.value?.takeIf { it.id == id } ?: return

        solicitudCarga++
        _estadoEliminacion.value = EstadoEliminacion.EN_CURSO
        repository.eliminarCita(cita.id) { exito ->
            if (exito) {
                _citaSeleccionada.value = null
                cargarCitas()
                _estadoEliminacion.value = EstadoEliminacion.ELIMINADA
            } else {
                _estadoEliminacion.value = EstadoEliminacion.ERROR
            }
        }
    }

    fun consumirResultadoEliminacion() {
        _estadoEliminacion.value = EstadoEliminacion.INICIAL
    }

    fun cargarCita(id: String) {
        if (_estadoEliminacion.value != EstadoEliminacion.INICIAL) return

        val solicitudActual = ++solicitudCarga
        repository.obtenerCitaPorId(id) { cita ->
            if (solicitudActual == solicitudCarga &&
                _estadoEliminacion.value == EstadoEliminacion.INICIAL
            ) {
                _citaSeleccionada.value = cita
            }
        }
    }

    fun cargarCitaParaEditar(id: String) {
        if (citaIdEdicion == id) return
        citaIdEdicion = id
        _estadoEdicion.value = EstadoEdicion.CARGANDO
        repository.obtenerCitaPorId(id) { cita ->
            _citaSeleccionada.value = cita
            _estadoEdicion.value = if (cita == null) EstadoEdicion.NO_DISPONIBLE else EstadoEdicion.LISTA
        }
    }

    fun puedeEditarCita(nombre: String, raza: String, propietario: String, telefono: String): Boolean {
        return nombre.isNotBlank() && nombre.length <= 15 &&
            raza.isNotBlank() &&
            propietario.isNotBlank() && propietario.length <= 30 &&
            telefono.isNotEmpty() && telefono.length <= 10 && telefono.all { it in '0'..'9' }
    }

    fun editarCita(nombre: String, raza: String, propietario: String, telefono: String) {
        val original = _citaSeleccionada.value ?: return
        val estado = _estadoEdicion.value
        if (estado != EstadoEdicion.LISTA && estado != EstadoEdicion.ERROR) return
        if (!puedeEditarCita(nombre, raza, propietario, telefono)) return

        _estadoEdicion.value = EstadoEdicion.GUARDANDO
        viewModelScope.launch {
            val razaNueva = raza.trim()
            val imagen = try {
                if (razaNueva.equals(original.raza.trim(), ignoreCase = true)) {
                    original.imagenUrl
                } else {
                    razaRepository.obtenerImagenPorRaza(razaNueva)
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _estadoEdicion.value = EstadoEdicion.ERROR
                return@launch
            }
            val actualizada = original.copy(
                nombreMascota = nombre.trim(),
                raza = razaNueva,
                propietario = propietario.trim(),
                telefono = telefono,
                imagenUrl = imagen,
            )
            repository.actualizarCita(actualizada) { exito ->
                if (exito) {
                    cargarCitas()
                    _estadoEdicion.value = EstadoEdicion.GUARDADA
                } else {
                    _estadoEdicion.value = EstadoEdicion.ERROR
                }
            }
        }
    }
}
