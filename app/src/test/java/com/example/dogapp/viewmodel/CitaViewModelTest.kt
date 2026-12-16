package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.model.Cita
import com.example.dogapp.repository.CitaRepository
import com.example.dogapp.repository.RazaRepository
import com.example.dogapp.viewmodel.CitaViewModel.EstadoCreacion
import com.example.dogapp.viewmodel.CitaViewModel.EstadoDetalle
import com.example.dogapp.viewmodel.CitaViewModel.EstadoEdicion
import com.example.dogapp.viewmodel.CitaViewModel.EstadoEliminacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class CitaViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock
    lateinit var repository: CitaRepository

    @Mock
    lateinit var razaRepository: RazaRepository

    private lateinit var viewModel: CitaViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        MockitoAnnotations.openMocks(this)
        viewModel = CitaViewModel(repository, razaRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cargarCitas_distingueErrorDeListaVaciaAlReintentar() {
        var responder: (List<Cita>) -> Unit = {}
        var fallar: () -> Unit = {}
        doAnswer { invocation ->
            responder = invocation.getArgument(0)
            fallar = invocation.getArgument(1)
            null
        }.whenever(repository).obtenerCitas(any(), any())

        viewModel.cargarCitas()
        assertEquals(CitaViewModel.EstadoLista.CARGANDO, viewModel.estadoLista.value)
        fallar()
        assertEquals(CitaViewModel.EstadoLista.ERROR, viewModel.estadoLista.value)

        viewModel.cargarCitas()
        assertEquals(CitaViewModel.EstadoLista.CARGANDO, viewModel.estadoLista.value)
        responder(emptyList())
        assertEquals(CitaViewModel.EstadoLista.VACIA, viewModel.estadoLista.value)
    }

    @Test
    fun cargarCitas_descartaRespuestaDeUnaSolicitudAnterior() {
        val respuestas = mutableListOf<(List<Cita>) -> Unit>()
        doAnswer { invocation ->
            respuestas.add(invocation.getArgument(0))
            null
        }.whenever(repository).obtenerCitas(any(), any())

        viewModel.cargarCitas()
        viewModel.cargarCitas()
        val vigente = listOf(Cita(id = "cita-vigente", turno = 5))
        respuestas[1](vigente)
        respuestas[0](emptyList())

        assertEquals(vigente, viewModel.listaCitas.value)
        assertEquals(CitaViewModel.EstadoLista.LISTA, viewModel.estadoLista.value)
    }

    @Test
    fun cargarCitas_actualizaListaCitasConListaSimulada() {
        // given
        val citasEsperadas = listOf(
            Cita(
                id = "cita-1",
                turno = 1,
                nombreMascota = "Firulais",
                raza = "Labrador",
                propietario = "Ana Perez",
                telefono = "3001234567",
                sintoma = "No come",
            ),
            Cita(
                id = "cita-2",
                turno = 2,
                nombreMascota = "Max",
                raza = "Beagle",
                propietario = "Luis Gomez",
                telefono = "3019876543",
                sintoma = "Solo duerme",
            ),
        )
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[0] as (List<Cita>) -> Unit).invoke(citasEsperadas)
            null
        }.whenever(repository).obtenerCitas(any(), any())

        // when
        viewModel.cargarCitas()

        // then
        assertEquals(citasEsperadas, viewModel.listaCitas.value)
        verify(repository).obtenerCitas(any(), any())
    }

    @Test
    fun cargarCita_actualizaCitaSeleccionadaConCitaSimulada() {
        // given
        val citaEsperada = Cita(
            id = "cita-1",
            turno = 1,
            nombreMascota = "Rocky",
            raza = "Bulldog",
            propietario = "Carlos Ruiz",
            telefono = "3105551234",
            sintoma = "Tiene pulgas",
        )
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[1] as (Cita?) -> Unit).invoke(citaEsperada)
            null
        }.whenever(repository).obtenerCitaPorId(eq("cita-1"), any(), any())

        // when
        viewModel.cargarCita("cita-1")

        // then
        assertEquals(citaEsperada, viewModel.citaSeleccionada.value)
        verify(repository).obtenerCitaPorId(eq("cita-1"), any(), any())
    }

    @Test
    fun cargarCita_distingueDocumentoAusenteDeFalloDeFirestore() {
        var responder: (Cita?) -> Unit = {}
        var fallar: () -> Unit = {}
        doAnswer { invocation ->
            responder = invocation.getArgument(1)
            fallar = invocation.getArgument(2)
            null
        }.whenever(repository).obtenerCitaPorId(eq("abc-42"), any(), any())

        viewModel.cargarCita("abc-42")
        assertEquals(EstadoDetalle.CARGANDO, viewModel.estadoDetalle.value)
        responder(null)
        assertEquals(EstadoDetalle.NO_DISPONIBLE, viewModel.estadoDetalle.value)
        assertNull(viewModel.citaSeleccionada.value)

        viewModel.cargarCita("abc-42")
        fallar()
        assertEquals(EstadoDetalle.ERROR, viewModel.estadoDetalle.value)
        assertNull(viewModel.citaSeleccionada.value)
    }

    @Test
    fun cargarCita_ignoraIdEnBlancoYRespuestasAnteriores() {
        val respuestas = mutableListOf<(Cita?) -> Unit>()
        doAnswer { invocation ->
            respuestas.add(invocation.getArgument(1))
            null
        }.whenever(repository).obtenerCitaPorId(any(), any(), any())

        viewModel.cargarCita("primera-cita")
        viewModel.cargarCita("segunda-cita")
        val seleccion = Cita(id = "segunda-cita", turno = 12)
        respuestas[1](seleccion)
        respuestas[0](Cita(id = "primera-cita", turno = 4))

        assertEquals(seleccion, viewModel.citaSeleccionada.value)
        assertEquals(EstadoDetalle.LISTA, viewModel.estadoDetalle.value)

        viewModel.cargarCita(" ")
        verify(repository, never()).obtenerCitaPorId(eq(" "), any(), any())
        assertEquals(EstadoDetalle.NO_DISPONIBLE, viewModel.estadoDetalle.value)
        assertNull(viewModel.citaSeleccionada.value)
    }

    @Test
    fun eliminarCita_ignoraPulsacionRepetidaYPermiteReintentarTrasError() {
        var responder: (Boolean) -> Unit = {}
        doAnswer { invocation ->
            responder = invocation.getArgument(1)
            null
        }.whenever(repository).eliminarCita(eq("abc-42"), any())

        viewModel.eliminarCita(" ")
        verify(repository, never()).eliminarCita(eq(" "), any())

        viewModel.eliminarCita("abc-42")
        viewModel.eliminarCita("abc-42")
        verify(repository).eliminarCita(eq("abc-42"), any())
        assertEquals(EstadoEliminacion.EN_CURSO, viewModel.estadoEliminacion.value)

        responder(false)
        assertEquals(EstadoEliminacion.ERROR, viewModel.estadoEliminacion.value)
        verify(repository, never()).obtenerCitas(any(), any())

        viewModel.consumirResultadoEliminacion()
        viewModel.eliminarCita("abc-42")
        verify(repository, times(2)).eliminarCita(eq("abc-42"), any())
        responder(true)
        assertEquals(EstadoEliminacion.ELIMINADA, viewModel.estadoEliminacion.value)
        verify(repository).obtenerCitas(any(), any())
    }

    @Test
    fun guardarCita_esperaConfirmacionConImagenYRecargaLista() = runTest {
        // given
        val nuevaCita = Cita(
            nombreMascota = "Luna",
            raza = "Poodle",
            propietario = "Maria Diaz",
            telefono = "3001112233",
            sintoma = "No come",
        )
        val imagenUrl = "https://example.com/luna.jpg"
        whenever(razaRepository.obtenerImagenPorRaza(nuevaCita.raza)).thenReturn(imagenUrl)
        val citaConImagen = nuevaCita.copy(imagenUrl = imagenUrl)
        val listaActualizada = listOf(citaConImagen.copy(id = "cita-1", turno = 1))
        var confirmarGuardado: (Boolean) -> Unit = {}
        doAnswer { invocation ->
            confirmarGuardado = invocation.getArgument(1)
            null
        }.whenever(repository).guardarCita(eq(citaConImagen), any())
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[0] as (List<Cita>) -> Unit).invoke(listaActualizada)
            null
        }.whenever(repository).obtenerCitas(any(), any())

        // when
        viewModel.guardarCita(nuevaCita)
        assertEquals(EstadoCreacion.GUARDANDO, viewModel.estadoCreacion.value)
        viewModel.guardarCita(nuevaCita)
        runCurrent()

        // then
        verify(razaRepository).obtenerImagenPorRaza(nuevaCita.raza)
        verify(repository).guardarCita(eq(citaConImagen), any())
        verify(repository, never()).obtenerCitas(any(), any())
        assertEquals(EstadoCreacion.GUARDANDO, viewModel.estadoCreacion.value)

        confirmarGuardado(true)
        verify(repository).obtenerCitas(any(), any())
        assertEquals(EstadoCreacion.GUARDADA, viewModel.estadoCreacion.value)
        assertEquals(listaActualizada, viewModel.listaCitas.value)
    }

    @Test
    fun guardarCita_sinImagenIntentaGuardarYPermiteReintentarSiFalla() = runTest {
        // given
        val nuevaCita = Cita(nombreMascota = "Luna", raza = "Poodle")
        whenever(razaRepository.obtenerImagenPorRaza(nuevaCita.raza)).thenReturn("")
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[1] as (Boolean) -> Unit).invoke(false)
            null
        }.whenever(repository).guardarCita(eq(nuevaCita), any())

        // when
        viewModel.guardarCita(nuevaCita)
        runCurrent()

        // then
        verify(repository).guardarCita(eq(nuevaCita), any())
        assertEquals(EstadoCreacion.ERROR, viewModel.estadoCreacion.value)

        // when
        viewModel.consumirErrorCreacion()

        // then
        assertEquals(EstadoCreacion.INICIAL, viewModel.estadoCreacion.value)
    }

    @Test
    fun editarCita_buscaImagenParaLaNuevaRazaYEsperaConfirmacion() = runTest {
        val citaOriginal = Cita(
            id = "cita-1",
            turno = 1,
            nombreMascota = "Toby",
            raza = "Poodle",
            propietario = "Pedro Silva",
            telefono = "3204445566",
            sintoma = "Tiene garrapatas",
            imagenUrl = "https://example.com/poodle.jpg",
        )
        val imagenUrl = "https://example.com/boxer.jpg"
        val citaActualizada = citaOriginal.copy(raza = "Boxer", imagenUrl = imagenUrl)
        val listaActualizada = listOf(citaActualizada)
        cargarCitaParaEditar(citaOriginal)
        whenever(razaRepository.obtenerImagenPorRaza("Boxer")).thenReturn(imagenUrl)
        var confirmarActualizacion: (Boolean) -> Unit = {}
        doAnswer { invocation ->
            confirmarActualizacion = invocation.getArgument(1)
            null
        }.whenever(repository).actualizarCita(eq(citaActualizada), any())
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[0] as (List<Cita>) -> Unit).invoke(listaActualizada)
            null
        }.whenever(repository).obtenerCitas(any(), any())

        viewModel.editarCita("Toby", " Boxer ", "Pedro Silva", "3204445566")
        assertEquals(EstadoEdicion.GUARDANDO, viewModel.estadoEdicion.value)
        viewModel.editarCita("Otro nombre", "Boxer", "Pedro Silva", "3204445566")
        runCurrent()

        verify(razaRepository).obtenerImagenPorRaza("Boxer")
        verify(repository).actualizarCita(eq(citaActualizada), any())
        verify(repository, never()).obtenerCitas(any(), any())
        assertEquals(EstadoEdicion.GUARDANDO, viewModel.estadoEdicion.value)
        confirmarActualizacion(true)

        verify(repository).obtenerCitas(any(), any())
        assertEquals(EstadoEdicion.GUARDADA, viewModel.estadoEdicion.value)
        assertEquals(citaActualizada, viewModel.citaSeleccionada.value)
        assertEquals(listaActualizada, viewModel.listaCitas.value)
    }

    @Test
    fun editarCita_mismaRazaConservaImagenYUnErrorMantieneLaCitaOriginal() = runTest {
        val citaOriginal = Cita(
            id = "cita-1",
            nombreMascota = "Toby",
            raza = "Boxer",
            propietario = "Pedro Silva",
            telefono = "3204445566",
            imagenUrl = "https://example.com/boxer.jpg",
        )
        val citaActualizada = citaOriginal.copy(nombreMascota = "Max", raza = "boxer")
        cargarCitaParaEditar(citaOriginal)
        doAnswer { invocation ->
            invocation.getArgument<(Boolean) -> Unit>(1)(false)
            null
        }.whenever(repository).actualizarCita(eq(citaActualizada), any())

        viewModel.editarCita("Max", "boxer", "Pedro Silva", "3204445566")
        runCurrent()

        verify(razaRepository, never()).obtenerImagenPorRaza(any())
        verify(repository).actualizarCita(eq(citaActualizada), any())
        verify(repository, never()).obtenerCitas(any(), any())
        assertEquals(EstadoEdicion.ERROR, viewModel.estadoEdicion.value)
        assertEquals(citaOriginal, viewModel.citaSeleccionada.value)
    }

    @Test
    fun editarCita_sinCitaCargadaNoConsultaImagenNiActualiza() = runTest {
        viewModel.editarCita("Toby", "Boxer", "Pedro Silva", "3204445566")
        runCurrent()

        verify(razaRepository, never()).obtenerImagenPorRaza(any())
        verify(repository, never()).actualizarCita(any(), any())
        assertEquals(EstadoEdicion.INICIAL, viewModel.estadoEdicion.value)
    }

    @Test
    fun editarCita_conTelefonoInvalidoMantieneLaCitaSinCambios() = runTest {
        val original = Cita(id = "cita-1", nombreMascota = "Toby", raza = "Boxer")
        cargarCitaParaEditar(original)

        viewModel.editarCita("Max", "Poodle", "Pedro Silva", "320A")
        runCurrent()

        verify(razaRepository, never()).obtenerImagenPorRaza(any())
        verify(repository, never()).actualizarCita(any(), any())
        assertEquals(EstadoEdicion.LISTA, viewModel.estadoEdicion.value)
        assertEquals(original, viewModel.citaSeleccionada.value)
    }

    @Test
    fun editarCita_sinImagenPermiteReintentarYGuardaLaUrlVacia() = runTest {
        val original = Cita(
            id = "cita-1",
            turno = 5,
            nombreMascota = "Toby",
            raza = "Boxer",
            propietario = "Pedro Silva",
            telefono = "3204445566",
            sintoma = "No come",
            imagenUrl = "https://example.com/boxer.jpg",
        )
        val actualizada = original.copy(raza = "Poodle", imagenUrl = "")
        cargarCitaParaEditar(original)
        whenever(razaRepository.obtenerImagenPorRaza("Poodle")).thenReturn("")
        val confirmarActualizaciones = mutableListOf<(Boolean) -> Unit>()
        doAnswer { invocation ->
            confirmarActualizaciones.add(invocation.getArgument(1))
            null
        }.whenever(repository).actualizarCita(eq(actualizada), any())

        viewModel.editarCita("Toby", "Poodle", "Pedro Silva", "3204445566")
        runCurrent()
        confirmarActualizaciones.single()(false)
        assertEquals(EstadoEdicion.ERROR, viewModel.estadoEdicion.value)
        assertEquals(original, viewModel.citaSeleccionada.value)

        viewModel.editarCita("Toby", "Poodle", "Pedro Silva", "3204445566")
        runCurrent()
        confirmarActualizaciones.last()(true)

        verify(repository, times(2)).actualizarCita(eq(actualizada), any())
        assertEquals(EstadoEdicion.GUARDADA, viewModel.estadoEdicion.value)
        assertEquals(actualizada, viewModel.citaSeleccionada.value)
    }

    private fun cargarCitaParaEditar(cita: Cita) {
        doAnswer { invocation ->
            invocation.getArgument<(Cita?) -> Unit>(1)(cita)
            null
        }.whenever(repository).obtenerCitaPorId(eq(cita.id), any())
        viewModel.cargarCitaParaEditar(cita.id)
    }

    @Test
    fun eliminarCita_eliminaEnRepositorioYRecargaLista() {
        // given
        val citaId = "cita-1"
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[1] as (Boolean) -> Unit).invoke(true)
            null
        }.whenever(repository).eliminarCita(eq(citaId), any())
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[0] as (List<Cita>) -> Unit).invoke(emptyList())
            null
        }.whenever(repository).obtenerCitas(any(), any())

        // when
        viewModel.eliminarCita(citaId)

        // then
        verify(repository).eliminarCita(eq(citaId), any())
        verify(repository).obtenerCitas(any(), any())
        assertEquals(EstadoEliminacion.ELIMINADA, viewModel.estadoEliminacion.value)
        assertNull(viewModel.citaSeleccionada.value)
        assertEquals(emptyList<Cita>(), viewModel.listaCitas.value)
    }

    @Test
    fun eliminarCita_errorYConsumirResultadoEliminacionReiniciaEstado() {
        // given
        val citaId = "cita-1"
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[1] as (Boolean) -> Unit).invoke(false)
            null
        }.whenever(repository).eliminarCita(eq(citaId), any())

        // when
        viewModel.eliminarCita(citaId)

        // then
        assertEquals(EstadoEliminacion.ERROR, viewModel.estadoEliminacion.value)

        // when
        viewModel.consumirResultadoEliminacion()

        // then
        assertEquals(EstadoEliminacion.INICIAL, viewModel.estadoEliminacion.value)
    }

    @Test
    fun cargarCitaParaEditar_cargaCitaYMarcaEstadoLista() {
        // given
        val cita = Cita(id = "cita-2", turno = 2, nombreMascota = "Coco", raza = "Pug")
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[1] as (Cita?) -> Unit).invoke(cita)
            null
        }.whenever(repository).obtenerCitaPorId(eq("cita-2"), any())

        // when
        viewModel.cargarCitaParaEditar("cita-2")

        // then
        verify(repository).obtenerCitaPorId(eq("cita-2"), any())
        assertEquals(cita, viewModel.citaSeleccionada.value)
        assertEquals(EstadoEdicion.LISTA, viewModel.estadoEdicion.value)
    }

    @Test
    fun puedeEditarCita_validaCamposCorrectamente() {
        // given
        val nombreValido = "Firulais"
        val razaValida = "Labrador"
        val propietarioValido = "Ana Perez"
        val telefonoValido = "3001234567"

        // when
        val resultadoValido = viewModel.puedeEditarCita(
            nombreValido,
            razaValida,
            propietarioValido,
            telefonoValido,
        )
        val resultadoInvalido = viewModel.puedeEditarCita(
            "",
            razaValida,
            propietarioValido,
            "300abc",
        )

        // then
        assertTrue(resultadoValido)
        assertFalse(resultadoInvalido)
    }
}
