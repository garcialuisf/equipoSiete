package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.repository.CitaRepository
import org.junit.Before
import org.junit.Rule
import org.mockito.Mock
import org.mockito.MockitoAnnotations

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

    // Estructura de pruebas:
    // given - preparación de datos y comportamiento simulado del repositorio
    // when - ejecución del método público del ViewModel
    // then - verificación de LiveData e interacciones con el repositorio
}
