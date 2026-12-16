package com.example.dogapp.repository

import com.example.dogapp.model.Cita
import com.example.dogapp.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject

class CitaRepository @Inject constructor(
    private val db: FirebaseFirestore
) {

    fun obtenerCitas(onResult: (List<Cita>) -> Unit) {
        obtenerCitas(onResult) { onResult(emptyList()) }
    }

    fun obtenerCitas(onResult: (List<Cita>) -> Unit, onError: () -> Unit) {
        db.collection(Constants.COLECCION_CITAS)
            .get()
            .addOnSuccessListener { snapshot ->
                val citas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Cita::class.java)?.copy(id = doc.id)
                }.sortedBy { it.turno }
                onResult(citas)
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
        db.collection(Constants.COLECCION_CITAS)
            .document(id)
            .get()
            .addOnSuccessListener { doc ->
                val cita = if (doc.exists()) {
                    doc.toObject(Cita::class.java)?.copy(id = doc.id)
                } else {
                    null
                }
                onResult(cita)
            }
            .addOnFailureListener { onError() }
    }

    fun guardarCita(cita: Cita, onResult: (Boolean) -> Unit) {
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
            transaction.set(citaRef, cita.copy(id = citaRef.id, turno = nuevoTurno))
            Unit
        }.addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun actualizarCita(cita: Cita, onResult: (Boolean) -> Unit) {
        if (cita.id.isBlank()) {
            onResult(false)
            return
        }
        db.collection(Constants.COLECCION_CITAS)
            .document(cita.id)
            .update(
                mapOf(
                    "nombreMascota" to cita.nombreMascota,
                    "raza" to cita.raza,
                    "propietario" to cita.propietario,
                    "telefono" to cita.telefono,
                    "imagenUrl" to cita.imagenUrl,
                )
            )
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun eliminarCita(id: String, onResult: (Boolean) -> Unit) {
        if (id.isBlank()) {
            onResult(false)
            return
        }
        db.collection(Constants.COLECCION_CITAS)
            .document(id)
            .delete()
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }
}
