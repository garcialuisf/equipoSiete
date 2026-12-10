package com.example.dogapp.repository

import com.google.firebase.auth.FirebaseAuth
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
) {

    fun iniciarSesion(correo: String, contrasena: String, onResult: (Boolean) -> Unit) {
        firebaseAuth.signInWithEmailAndPassword(correo, contrasena)
            .addOnCompleteListener { tarea ->
                onResult(tarea.isSuccessful && tarea.result?.user != null)
            }
    }

    fun registrarUsuario(correo: String, contrasena: String, onResult: (Boolean) -> Unit) {
        firebaseAuth.createUserWithEmailAndPassword(correo, contrasena)
            .addOnCompleteListener { tarea ->
                onResult(tarea.isSuccessful && tarea.result?.user != null)
            }
    }
}
