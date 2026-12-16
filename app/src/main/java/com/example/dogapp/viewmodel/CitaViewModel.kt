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
import kotlinx.coroutines.launch

@HiltViewModel
class CitaViewModel @Inject constructor(
    private val repository: CitaRepository,
    private val razaRepository: RazaRepository,
) : ViewModel() {

    enum class EstadoCreacion { INICIAL, GUARDANDO, GUARDADA, ERROR }

    enum class EstadoEdicion { INICIAL, CARGANDO, LISTA, NO_DISPONIBLE, GUARDANDO, GUARDADA, ERROR }

    enum class EstadoDetalle { CARGANDO, LISTA, NO_DISPONIBLE, ERROR }

    enum class EstadoEliminacion { INICIAL, EN_CURSO, ELIMINADA, NO_DISPONIBLE, ERROR }

    enum class EstadoLista { CARGANDO, LISTA, VACIA, ERROR }

    private val _estadoLista = MutableLiveData(EstadoLista.CARGANDO)
    val estadoLista: LiveData<EstadoLista> get() = _estadoLista
    private var solicitudLista = 0

    private val _listaCitas = MutableLiveData<List<Cita>>()
    val listaCitas: LiveData<List<Cita>> get() = _listaCitas

    private val _estadoDetalle = MutableLiveData(EstadoDetalle.CARGANDO)
    val estadoDetalle: LiveData<EstadoDetalle> get() = _estadoDetalle

    private val _citaSeleccionada = MutableLiveData<Cita?>()
    val citaSeleccionada: LiveData<Cita?> get() = _citaSeleccionada

    private val _estadoCreacion = MutableLiveData(EstadoCreacion.INICIAL)
    val estadoCreacion: LiveData<EstadoCreacion> get() = _estadoCreacion

    private val _estadoEdicion = MutableLiveData(EstadoEdicion.INICIAL)
    val estadoEdicion: LiveData<EstadoEdicion> get() = _estadoEdicion

    private val _estadoEliminacion = MutableLiveData(EstadoEliminacion.INICIAL)
    val estadoEliminacion: LiveData<EstadoEliminacion> get() = _estadoEliminacion

    private var citaIdEdicion: String? = null
    private var solicitudCarga = 0

    fun cargarCitas() {
        val solicitudActual = ++solicitudLista
        _estadoLista.value = EstadoLista.CARGANDO
        repository.obtenerCitas(
            onResult = { citas ->
                if (solicitudActual == solicitudLista) {
                    _listaCitas.value = citas
                    _estadoLista.value = if (citas.isEmpty()) EstadoLista.VACIA else EstadoLista.LISTA
                }
            },
            onError = {
                if (solicitudActual == solicitudLista) {
                    _listaCitas.value = emptyList()
                    _estadoLista.value = EstadoLista.ERROR
                }
            },
        )
    }

    fun cargarCita(id: String) {
        if (_estadoEliminacion.value != EstadoEliminacion.INICIAL) return

        val solicitudActual = ++solicitudCarga
        _citaSeleccionada.value = null
        if (id.isBlank()) {
            _estadoDetalle.value = EstadoDetalle.NO_DISPONIBLE
            return
        }

        _estadoDetalle.value = EstadoDetalle.CARGANDO
        repository.obtenerCitaPorId(
            id = id,
            onResult = { cita ->
                if (solicitudActual == solicitudCarga) {
                    val seleccion = cita?.takeIf { it.id == id }
                    _citaSeleccionada.value = seleccion
                    _estadoDetalle.value =
                        if (seleccion == null) EstadoDetalle.NO_DISPONIBLE else EstadoDetalle.LISTA
                }
            },
            onError = {
                if (solicitudActual == solicitudCarga) {
                    _estadoDetalle.value = EstadoDetalle.ERROR
                }
            },
        )
    }

    fun guardarCita(cita: Cita) {
        val estado = _estadoCreacion.value
        if (estado != EstadoCreacion.INICIAL && estado != EstadoCreacion.ERROR) return

        _estadoCreacion.value = EstadoCreacion.GUARDANDO
        viewModelScope.launch {
            val imagenUrl = cita.imagenUrl.ifBlank {
                razaRepository.obtenerImagenPorRaza(cita.raza)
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

    fun editarCita(nombre: String, raza: String, propietario: String, telefono: String) {
        val estado = _estadoEdicion.value
        if (estado != EstadoEdicion.LISTA && estado != EstadoEdicion.ERROR) return
        val original = _citaSeleccionada.value ?: return
        if (original.id != citaIdEdicion || !puedeEditarCita(nombre, raza, propietario, telefono)) return

        _estadoEdicion.value = EstadoEdicion.GUARDANDO
        viewModelScope.launch {
            val razaActualizada = raza.trim()
            val imagenUrl = if (razaActualizada.equals(original.raza.trim(), ignoreCase = true)) {
                original.imagenUrl
            } else {
                razaRepository.obtenerImagenPorRaza(razaActualizada)
            }
            val citaActualizada = original.copy(
                nombreMascota = nombre.trim(),
                raza = razaActualizada,
                propietario = propietario.trim(),
                telefono = telefono,
                imagenUrl = imagenUrl,
            )
            repository.actualizarCita(citaActualizada) { exito ->
                if (exito) {
                    _citaSeleccionada.value = citaActualizada
                    cargarCitas()
                    _estadoEdicion.value = EstadoEdicion.GUARDADA
                } else {
                    _estadoEdicion.value = EstadoEdicion.ERROR
                }
            }
        }
    }

    fun eliminarCita(id: String) {
        if (_estadoEliminacion.value != EstadoEliminacion.INICIAL) return
        if (id.isBlank()) return

        solicitudCarga++
        _estadoEliminacion.value = EstadoEliminacion.EN_CURSO
        repository.eliminarCita(id) { exito ->
            if (exito) {
                if (_citaSeleccionada.value?.id == id) {
                    _citaSeleccionada.value = null
                }
                cargarCitas()
                _estadoEliminacion.value = EstadoEliminacion.ELIMINADA
            } else {
                _estadoEliminacion.value = EstadoEliminacion.ERROR
            }
        }
    }

    fun consumirErrorCreacion() {
        if (_estadoCreacion.value == EstadoCreacion.ERROR) {
            _estadoCreacion.value = EstadoCreacion.INICIAL
        }
    }

    fun consumirResultadoEliminacion() {
        _estadoEliminacion.value = EstadoEliminacion.INICIAL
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
}
