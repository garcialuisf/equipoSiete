package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.repository.AuthRepository
import com.example.dogapp.viewmodel.AuthViewModel.EstadoLogin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions

class AuthViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val repository: AuthRepository = mock()
    private val viewModel = AuthViewModel(repository)

    @Test
    fun inicioExitoso_publicaEnCursoYExitoso() {
        assertEquals(EstadoLogin.INICIAL, viewModel.estadoLogin.value)

        viewModel.iniciarSesion(CORREO, CONTRASENA)

        assertEquals(EstadoLogin.EN_CURSO, viewModel.estadoLogin.value)
        respuestaPendiente().invoke(true)
        assertEquals(EstadoLogin.EXITOSO, viewModel.estadoLogin.value)
    }

    @Test
    fun inicioFallido_publicaError() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)

        respuestaPendiente().invoke(false)

        assertEquals(EstadoLogin.ERROR, viewModel.estadoLogin.value)
    }

    @Test
    fun correoVacio_impideLaSolicitud() {
        verificarCredencialesInvalidas("", CONTRASENA)
    }

    @Test
    fun correoInvalido_impideLaSolicitud() {
        verificarCredencialesInvalidas("usuario@", CONTRASENA)
    }

    @Test
    fun correoMayorDeCuarenta_impideLaSolicitud() {
        verificarCredencialesInvalidas("a".repeat(30) + "@example.test", CONTRASENA)
    }

    @Test
    fun contrasenaVacia_impideLaSolicitud() {
        verificarCredencialesInvalidas(CORREO, "")
    }

    @Test
    fun contrasenaMenorDeSeis_impideLaSolicitud() {
        verificarCredencialesInvalidas(CORREO, "12345")
    }

    @Test
    fun contrasenaMayorDeSeis_impideLaSolicitud() {
        verificarCredencialesInvalidas(CORREO, "1234567")
    }

    @Test
    fun contrasenaConLetras_impideLaSolicitud() {
        verificarCredencialesInvalidas(CORREO, "12a456")
    }

    @Test
    fun contrasenaConDigitosNoAscii_impideLaSolicitud() {
        verificarCredencialesInvalidas(CORREO, "１２３４５６")
    }

    @Test
    fun contrasenaConCerosIniciales_seEnviaSinCambios() {
        val contrasena = "000123"
        viewModel.iniciarSesion(CORREO, contrasena)

        respuestaPendiente(contrasena).invoke(true)

        assertEquals(EstadoLogin.EXITOSO, viewModel.estadoLogin.value)
    }

    @Test
    fun segundaSolicitud_seIgnoraMientrasHayUnaEnCurso() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        viewModel.iniciarSesion("otro@example.test", CONTRASENA)

        assertEquals(EstadoLogin.EN_CURSO, viewModel.estadoLogin.value)
        assertNull(viewModel.consumirResultado())
        verify(repository).iniciarSesion(eq(CORREO), eq(CONTRASENA), any())
        verifyNoMoreInteractions(repository)
    }

    @Test
    fun errorConsumido_restaurarEstadoPermiteReintentar() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        respuestaPendiente().invoke(false)

        assertEquals(EstadoLogin.ERROR, viewModel.consumirResultado())
        assertEquals(EstadoLogin.INICIAL, viewModel.estadoLogin.value)
        assertNull(viewModel.consumirResultado())

        val segundoCorreo = "otro@example.test"
        viewModel.iniciarSesion(segundoCorreo, CONTRASENA)
        verify(repository).iniciarSesion(eq(segundoCorreo), eq(CONTRASENA), any())
        assertEquals(EstadoLogin.EN_CURSO, viewModel.estadoLogin.value)
    }

    @Test
    fun exitoConsumido_noSePuedeUsarOtraVez() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        respuestaPendiente().invoke(true)

        assertEquals(EstadoLogin.EXITOSO, viewModel.consumirResultado())
        assertEquals(EstadoLogin.INICIAL, viewModel.estadoLogin.value)
        assertNull(viewModel.consumirResultado())
    }

    private fun verificarCredencialesInvalidas(correo: String, contrasena: String) {
        viewModel.iniciarSesion(correo, contrasena)

        assertEquals(EstadoLogin.ERROR, viewModel.estadoLogin.value)
        verifyNoInteractions(repository)
    }

    private fun respuestaPendiente(contrasena: String = CONTRASENA): (Boolean) -> Unit {
        val respuesta = argumentCaptor<(Boolean) -> Unit>()
        verify(repository).iniciarSesion(eq(CORREO), eq(contrasena), respuesta.capture())
        return respuesta.firstValue
    }

    private companion object {
        const val CORREO = "usuario@example.test"
        const val CONTRASENA = "123456"
    }
}
