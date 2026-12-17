package com.example.dogapp.repository

import com.example.dogapp.model.Cita
import com.example.dogapp.utils.Constants
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject

class CitaRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    fun obtenerCitas(onResult: (List<Cita>) -> Unit) {
        obtenerCitas(onResult) { onResult(emptyList()) }
    }

    fun obtenerCitas(onResult: (List<Cita>) -> Unit, onError: () -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onError()
            return
        }
        db.collection(Constants.COLECCION_CITAS)
            .whereEqualTo("usuarioId", uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val citas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Cita::class.java)?.copy(id = doc.id)
                }.sortedBy { it.turno }
                if (auth.currentUser?.uid == uid) onResult(citas) else onError()
            }
            .addOnFailureListener { onError() }
    }

    fun obtenerCitaPorId(id: String, onResult: (Cita?) -> Unit) {
        obtenerCitaPorId(id, onResult) { onResult(null) }
    }

    fun obtenerCitaPorId(id: String, onResult: (Cita?) -> Unit, onError: () -> Unit) {
        if (id.isBlank()) {
            onResult(null)
            return
        }
        val uid = auth.currentUser?.uid ?: run {
            onError()
            return
        }
        db.collection(Constants.COLECCION_CITAS)
            .document(id)
            .get()
            .addOnSuccessListener { doc ->
                val cita = if (doc.exists() && doc.getString("usuarioId") == uid &&
                    auth.currentUser?.uid == uid) {
                    doc.toObject(Cita::class.java)?.copy(id = doc.id)
                } else {
                    null
                }
                onResult(cita)
            }
            .addOnFailureListener { onError() }
    }

    fun guardarCita(cita: Cita, onResult: (Boolean) -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onResult(false)
            return
        }
        val citaRef = db.collection(Constants.COLECCION_CITAS).document()
        val contadorRef = db.collection(Constants.COLECCION_CONTADORES)
            .document(Constants.DOCUMENTO_CONTADOR_TURNOS)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(contadorRef)
            val ultimoTurno = snapshot.getLong(Constants.CAMPO_ULTIMO_TURNO)?.toInt() ?: 0
            val nuevoTurno = ultimoTurno + 1
            transaction.set(
                contadorRef,
                mapOf(Constants.CAMPO_ULTIMO_TURNO to nuevoTurno)
            )
            transaction.set(citaRef, cita.copy(id = citaRef.id, turno = nuevoTurno, usuarioId = uid))
            Unit
        }.addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun actualizarCita(cita: Cita, onResult: (Boolean) -> Unit) {
        if (cita.id.isBlank()) {
            onResult(false)
            return
        }
        val uid = auth.currentUser?.uid ?: run {
            onResult(false)
            return
        }
        val ref = db.collection(Constants.COLECCION_CITAS).document(cita.id)
        db.runTransaction { transaction ->
            if (transaction.get(ref).getString("usuarioId") != uid) {
                false
            } else {
                transaction.update(
                    ref,
                    mapOf(
                        "nombreMascota" to cita.nombreMascota,
                        "raza" to cita.raza,
                        "propietario" to cita.propietario,
                        "telefono" to cita.telefono,
                        "imagenUrl" to cita.imagenUrl,
                    )
                )
                true
            }
        }.addOnSuccessListener { onResult(it) }
            .addOnFailureListener { onResult(false) }
    }

    fun eliminarCita(id: String, onResult: (Boolean) -> Unit) {
        if (id.isBlank()) {
            onResult(false)
            return
        }
        val uid = auth.currentUser?.uid ?: run {
            onResult(false)
            return
        }
        val ref = db.collection(Constants.COLECCION_CITAS).document(id)
        db.runTransaction { transaction ->
            if (transaction.get(ref).getString("usuarioId") != uid) {
                false
            } else {
                transaction.delete(ref)
                true
            }
        }.addOnSuccessListener { onResult(it) }
            .addOnFailureListener { onResult(false) }
    }
}
