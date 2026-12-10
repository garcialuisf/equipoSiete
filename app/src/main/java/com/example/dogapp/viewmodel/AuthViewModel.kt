package com.example.dogapp.viewmodel

import androidx.core.util.PatternsCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.dogapp.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    enum class EstadoAuth {
        INICIAL, EN_CURSO, LOGIN_EXITOSO, ERROR_LOGIN, REGISTRO_EXITOSO, ERROR_REGISTRO,
    }

    private val _estadoAuth = MutableLiveData(EstadoAuth.INICIAL)
    val estadoAuth: LiveData<EstadoAuth> = _estadoAuth

    fun iniciarSesion(correo: String, contrasena: String) {
        autenticar(correo, contrasena, EstadoAuth.LOGIN_EXITOSO, EstadoAuth.ERROR_LOGIN) { resultado ->
            repository.iniciarSesion(correo, contrasena, resultado)
        }
    }

    fun registrarUsuario(correo: String, contrasena: String) {
        autenticar(correo, contrasena, EstadoAuth.REGISTRO_EXITOSO, EstadoAuth.ERROR_REGISTRO) { resultado ->
            repository.registrarUsuario(correo, contrasena, resultado)
        }
    }

    private fun autenticar(
        correo: String,
        contrasena: String,
        estadoExitoso: EstadoAuth,
        estadoError: EstadoAuth,
        solicitar: ((Boolean) -> Unit) -> Unit,
    ) {
        if (_estadoAuth.value != EstadoAuth.INICIAL) return

        val correoValido = correo.isNotBlank() &&
            correo.length <= 40 &&
            PatternsCompat.EMAIL_ADDRESS.matcher(correo).matches()
        val contrasenaValida = contrasena.length == 6 && contrasena.all { it in '0'..'9' }
        if (!correoValido || !contrasenaValida) {
            _estadoAuth.value = estadoError
            return
        }

        _estadoAuth.value = EstadoAuth.EN_CURSO
        solicitar { exitoso ->
            _estadoAuth.value = if (exitoso) estadoExitoso else estadoError
        }
    }

    fun consumirResultado(): EstadoAuth? = when (val estado = _estadoAuth.value) {
        EstadoAuth.LOGIN_EXITOSO, EstadoAuth.ERROR_LOGIN,
        EstadoAuth.REGISTRO_EXITOSO, EstadoAuth.ERROR_REGISTRO -> {
            _estadoAuth.value = EstadoAuth.INICIAL
            estado
        }
        else -> null
    }
}
