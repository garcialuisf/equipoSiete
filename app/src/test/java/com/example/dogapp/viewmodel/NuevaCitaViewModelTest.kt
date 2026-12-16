package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.model.Cita
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NuevaCitaViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val viewModel = NuevaCitaViewModel()

    @Test
    fun puedeGuardar_aceptaLosCuatroCamposDiligenciados() {
        assertTrue(viewModel.puedeGuardar("Luna", "Poodle", "Ana Pérez", "3001234567"))
    }

    @Test
    fun puedeGuardar_rechazaCadaCampoNuloVacioOConSoloEspacios() {
        for (valorInvalido in listOf(null, "", "   ")) {
            assertFalse("Nombre", viewModel.puedeGuardar(valorInvalido, "Poodle", "Ana Pérez", "3001234567"))
            assertFalse("Raza", viewModel.puedeGuardar("Luna", valorInvalido, "Ana Pérez", "3001234567"))
            assertFalse("Propietario", viewModel.puedeGuardar("Luna", "Poodle", valorInvalido, "3001234567"))
            assertFalse("Teléfono", viewModel.puedeGuardar("Luna", "Poodle", "Ana Pérez", valorInvalido))
        }
    }

    @Test
    fun tieneSintomaSeleccionado_rechazaLaOpcionInicialYLaAusenciaDeSeleccion() {
        assertFalse(viewModel.tieneSintomaSeleccionado(-1))
        assertFalse(viewModel.tieneSintomaSeleccionado(0))
    }

    @Test
    fun tieneSintomaSeleccionado_aceptaUnaOpcionDeLaLista() {
        assertTrue(viewModel.tieneSintomaSeleccionado(1))
        assertTrue(viewModel.tieneSintomaSeleccionado(6))
    }

    @Test
    fun prepararCita_devuelveNullSiFaltaUnCampoObligatorio() {
        diligenciarFormulario()
        viewModel.raza.value = "   "

        assertNull(viewModel.prepararCita("No come"))
    }

    @Test
    fun prepararCita_devuelveNullSiElSintomaEstaVacio() {
        diligenciarFormulario()

        assertNull(viewModel.prepararCita(""))
        assertNull(viewModel.prepararCita("   "))
    }

    @Test
    fun prepararCita_conservaLosDatosYRecortaNombreRazaYPropietario() {
        diligenciarFormulario()

        val cita = viewModel.prepararCita("No come")

        assertEquals(
            Cita(
                nombreMascota = "Luna",
                raza = "Poodle",
                propietario = "Ana Pérez",
                telefono = "0301234567",
                sintoma = "No come",
            ),
            cita,
        )
    }

    private fun diligenciarFormulario() {
        viewModel.nombre.value = "  Luna  "
        viewModel.raza.value = "  Poodle  "
        viewModel.propietario.value = "  Ana Pérez  "
        viewModel.telefono.value = "0301234567"
    }
}
