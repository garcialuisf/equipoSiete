package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.model.Cita
import com.example.dogapp.repository.CitaRepository
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class CitaViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock
    lateinit var repository: CitaRepository

    private lateinit var viewModel: CitaViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        viewModel = CitaViewModel(repository)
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
        }.whenever(repository).obtenerCitas(any())

        // when
        viewModel.cargarCitas()

        // then
        assertEquals(citasEsperadas, viewModel.listaCitas.value)
        verify(repository).obtenerCitas(any())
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
        }.whenever(repository).obtenerCitaPorId(eq("cita-1"), any())

        // when
        viewModel.cargarCita("cita-1")

        // then
        assertEquals(citaEsperada, viewModel.citaSeleccionada.value)
        verify(repository).obtenerCitaPorId(eq("cita-1"), any())
    }
}
