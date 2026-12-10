package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.repository.AuthRepository
import com.example.dogapp.viewmodel.AuthViewModel.EstadoAuth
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
        assertEquals(EstadoAuth.INICIAL, viewModel.estadoAuth.value)

        viewModel.iniciarSesion(CORREO, CONTRASENA)

        assertEquals(EstadoAuth.EN_CURSO, viewModel.estadoAuth.value)
        respuestaPendiente().invoke(true)
        assertEquals(EstadoAuth.LOGIN_EXITOSO, viewModel.estadoAuth.value)
    }

    @Test
    fun inicioFallido_publicaError() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)

        respuestaPendiente().invoke(false)

        assertEquals(EstadoAuth.ERROR_LOGIN, viewModel.estadoAuth.value)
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

        assertEquals(EstadoAuth.LOGIN_EXITOSO, viewModel.estadoAuth.value)
    }

    @Test
    fun segundaSolicitud_seIgnoraMientrasHayUnaEnCurso() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        viewModel.iniciarSesion("otro@example.test", CONTRASENA)

        assertEquals(EstadoAuth.EN_CURSO, viewModel.estadoAuth.value)
        assertNull(viewModel.consumirResultado())
        verify(repository).iniciarSesion(eq(CORREO), eq(CONTRASENA), any())
        verifyNoMoreInteractions(repository)
    }

    @Test
    fun errorConsumido_restaurarEstadoPermiteReintentar() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        respuestaPendiente().invoke(false)

        assertEquals(EstadoAuth.ERROR_LOGIN, viewModel.consumirResultado())
        assertEquals(EstadoAuth.INICIAL, viewModel.estadoAuth.value)
        assertNull(viewModel.consumirResultado())

        val segundoCorreo = "otro@example.test"
        viewModel.iniciarSesion(segundoCorreo, CONTRASENA)
        verify(repository).iniciarSesion(eq(segundoCorreo), eq(CONTRASENA), any())
        assertEquals(EstadoAuth.EN_CURSO, viewModel.estadoAuth.value)
    }

    @Test
    fun exitoConsumido_noSePuedeUsarOtraVez() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        respuestaPendiente().invoke(true)

        assertEquals(EstadoAuth.LOGIN_EXITOSO, viewModel.consumirResultado())
        assertEquals(EstadoAuth.INICIAL, viewModel.estadoAuth.value)
        assertNull(viewModel.consumirResultado())
    }

    @Test
    fun registroExitoso_publicaEstadoDeRegistro() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)

        assertEquals(EstadoAuth.EN_CURSO, viewModel.estadoAuth.value)
        respuestaRegistroPendiente().invoke(true)
        assertEquals(EstadoAuth.REGISTRO_EXITOSO, viewModel.estadoAuth.value)
    }

    @Test
    fun registroRechazado_publicaErrorDeRegistro() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)

        respuestaRegistroPendiente().invoke(false)

        assertEquals(EstadoAuth.ERROR_REGISTRO, viewModel.estadoAuth.value)
    }

    @Test
    fun registroConCorreoVacio_impideLaSolicitud() {
        verificarRegistroInvalido("", CONTRASENA)
    }

    @Test
    fun registroConCorreoInvalido_impideLaSolicitud() {
        verificarRegistroInvalido("usuario@", CONTRASENA)
    }

    @Test
    fun registroConCorreoMayorDeCuarenta_impideLaSolicitud() {
        verificarRegistroInvalido("a".repeat(30) + "@example.test", CONTRASENA)
    }

    @Test
    fun registroConContrasenaVacia_impideLaSolicitud() {
        verificarRegistroInvalido(CORREO, "")
    }

    @Test
    fun registroConContrasenaCorta_impideLaSolicitud() {
        verificarRegistroInvalido(CORREO, "12345")
    }

    @Test
    fun registroConContrasenaLarga_impideLaSolicitud() {
        verificarRegistroInvalido(CORREO, "1234567")
    }

    @Test
    fun registroConContrasenaNoNumerica_impideLaSolicitud() {
        verificarRegistroInvalido(CORREO, "12a456")
    }

    @Test
    fun registroConDigitosNoAscii_impideLaSolicitud() {
        verificarRegistroInvalido(CORREO, "１２３４５６")
    }

    @Test
    fun registroConCerosIniciales_enviaLaContrasenaSinCambios() {
        val contrasena = "000123"
        viewModel.registrarUsuario(CORREO, contrasena)

        respuestaRegistroPendiente(contrasena).invoke(true)

        assertEquals(EstadoAuth.REGISTRO_EXITOSO, viewModel.estadoAuth.value)
    }

    @Test
    fun registroEnCurso_bloqueaOtroRegistro() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)
        viewModel.registrarUsuario("otro@example.test", CONTRASENA)

        verify(repository).registrarUsuario(eq(CORREO), eq(CONTRASENA), any())
        verifyNoMoreInteractions(repository)
        assertEquals(EstadoAuth.EN_CURSO, viewModel.estadoAuth.value)
    }

    @Test
    fun registroEnCurso_bloqueaLogin() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)
        viewModel.iniciarSesion(CORREO, CONTRASENA)

        verify(repository).registrarUsuario(eq(CORREO), eq(CONTRASENA), any())
        verifyNoMoreInteractions(repository)
    }

    @Test
    fun loginEnCurso_bloqueaRegistro() {
        viewModel.iniciarSesion(CORREO, CONTRASENA)
        viewModel.registrarUsuario(CORREO, CONTRASENA)

        verify(repository).iniciarSesion(eq(CORREO), eq(CONTRASENA), any())
        verifyNoMoreInteractions(repository)
    }

    @Test
    fun registroExitoso_seConsumeUnaSolaVez() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)
        respuestaRegistroPendiente().invoke(true)

        assertEquals(EstadoAuth.REGISTRO_EXITOSO, viewModel.consumirResultado())
        assertEquals(EstadoAuth.INICIAL, viewModel.estadoAuth.value)
        assertNull(viewModel.consumirResultado())
    }

    @Test
    fun errorDeRegistroConsumido_restaurarEstadoInicial() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)
        respuestaRegistroPendiente().invoke(false)

        assertEquals(EstadoAuth.ERROR_REGISTRO, viewModel.consumirResultado())
        assertEquals(EstadoAuth.INICIAL, viewModel.estadoAuth.value)
        assertNull(viewModel.consumirResultado())
    }

    @Test
    fun errorDeRegistroConsumido_permiteReintentar() {
        viewModel.registrarUsuario(CORREO, CONTRASENA)
        respuestaRegistroPendiente().invoke(false)
        viewModel.consumirResultado()

        val segundoCorreo = "otro@example.test"
        viewModel.registrarUsuario(segundoCorreo, CONTRASENA)

        verify(repository).registrarUsuario(eq(segundoCorreo), eq(CONTRASENA), any())
        assertEquals(EstadoAuth.EN_CURSO, viewModel.estadoAuth.value)
    }

    private fun verificarRegistroInvalido(correo: String, contrasena: String) {
        viewModel.registrarUsuario(correo, contrasena)

        assertEquals(EstadoAuth.ERROR_REGISTRO, viewModel.estadoAuth.value)
        verifyNoInteractions(repository)
    }

    private fun respuestaRegistroPendiente(contrasena: String = CONTRASENA): (Boolean) -> Unit {
        val respuesta = argumentCaptor<(Boolean) -> Unit>()
        verify(repository).registrarUsuario(eq(CORREO), eq(contrasena), respuesta.capture())
        return respuesta.firstValue
    }

    private fun verificarCredencialesInvalidas(correo: String, contrasena: String) {
        viewModel.iniciarSesion(correo, contrasena)

        assertEquals(EstadoAuth.ERROR_LOGIN, viewModel.estadoAuth.value)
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
