package com.example.dogapp.repository

import com.example.dogapp.model.Cita
import com.example.dogapp.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject

class CitaRepository @Inject constructor(
    private val db: FirebaseFirestore
) {

    fun obtenerCitas(onResult: (List<Cita>) -> Unit) {
        db.collection(Constants.COLECCION_CITAS)
            .get()
            .addOnSuccessListener { snapshot ->
                val citas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Cita::class.java)?.copy(id = doc.id)
                }.sortedBy { it.turno }
                onResult(citas)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    fun obtenerCitaPorId(id: String, onResult: (Cita?) -> Unit) {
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
            .addOnFailureListener {
                onResult(null)
            }
    }

    fun guardarCita(cita: Cita, onResult: (Boolean) -> Unit) {
        val docRef = db.collection(Constants.COLECCION_CITAS).document()
        docRef.set(cita.copy(id = docRef.id))
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun actualizarCita(cita: Cita, onResult: (Boolean) -> Unit) {
        if (cita.id.isBlank()) {
            onResult(false)
            return
        }
        db.collection(Constants.COLECCION_CITAS)
            .document(cita.id)
            .set(cita)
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
