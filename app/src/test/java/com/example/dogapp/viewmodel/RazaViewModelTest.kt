package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.repository.RazaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class RazaViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val repository: RazaRepository = mock()

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun alIniciar_publicaLasRazasDespuesDeCargarlas() = runTest {
        val razas = listOf("boxer", "poodle")
        whenever(repository.obtenerRazas()).thenReturn(razas)
        val viewModel = RazaViewModel(repository)

        assertNull(viewModel.razas.value)
        runCurrent()

        assertEquals(razas, viewModel.razas.value)
        verify(repository).obtenerRazas()
    }

    @Test
    fun alIniciar_publicaUnaListaVaciaSiNoHayRazas() = runTest {
        whenever(repository.obtenerRazas()).thenReturn(emptyList())
        val viewModel = RazaViewModel(repository)

        runCurrent()

        assertEquals(emptyList<String>(), viewModel.razas.value)
    }

    @Test
    fun obtenerImagenPorRaza_devuelveLaUrlDelRepositorio() = runTest {
        val imagenUrl = "https://example.com/boxer.jpg"
        whenever(repository.obtenerRazas()).thenReturn(emptyList())
        whenever(repository.obtenerImagenPorRaza("boxer")).thenReturn(imagenUrl)
        val viewModel = RazaViewModel(repository)

        assertEquals(imagenUrl, viewModel.obtenerImagenPorRaza("boxer"))
        verify(repository).obtenerImagenPorRaza("boxer")
    }

    @Test
    fun obtenerImagenPorRaza_devuelveUrlVaciaSiNoHayImagen() = runTest {
        whenever(repository.obtenerRazas()).thenReturn(emptyList())
        whenever(repository.obtenerImagenPorRaza("poodle")).thenReturn("")
        val viewModel = RazaViewModel(repository)

        assertEquals("", viewModel.obtenerImagenPorRaza("poodle"))
    }
}
