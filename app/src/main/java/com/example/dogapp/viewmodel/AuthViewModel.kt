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

    enum class EstadoLogin { INICIAL, EN_CURSO, EXITOSO, ERROR }

    private val _estadoLogin = MutableLiveData(EstadoLogin.INICIAL)
    val estadoLogin: LiveData<EstadoLogin> = _estadoLogin

    fun iniciarSesion(correo: String, contrasena: String) {
        if (_estadoLogin.value != EstadoLogin.INICIAL) return

        val correoValido = correo.isNotBlank() &&
            correo.length <= 40 &&
            PatternsCompat.EMAIL_ADDRESS.matcher(correo).matches()
        val contrasenaValida = contrasena.length == 6 && contrasena.all { it in '0'..'9' }
        if (!correoValido || !contrasenaValida) {
            _estadoLogin.value = EstadoLogin.ERROR
            return
        }

        _estadoLogin.value = EstadoLogin.EN_CURSO
        repository.iniciarSesion(correo, contrasena) { exitoso ->
            _estadoLogin.value = if (exitoso) EstadoLogin.EXITOSO else EstadoLogin.ERROR
        }
    }

    fun consumirResultado(): EstadoLogin? = when (val estado = _estadoLogin.value) {
        EstadoLogin.EXITOSO, EstadoLogin.ERROR -> {
            _estadoLogin.value = EstadoLogin.INICIAL
            estado
        }
        else -> null
    }
}
