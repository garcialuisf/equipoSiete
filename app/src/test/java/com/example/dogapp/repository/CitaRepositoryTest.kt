package com.example.dogapp.repository

import com.example.dogapp.model.Cita
import com.example.dogapp.utils.Constants
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class CitaRepositoryTest {
    @Test
    fun obtenerCitas_filtraPorUidDeLaSesion() {
        val db = mock<FirebaseFirestore>()
        val auth = mock<FirebaseAuth>()
        val usuario = mock<FirebaseUser>()
        val coleccion = mock<CollectionReference>()
        val consulta = mock<Query>()
        val tarea = mock<Task<QuerySnapshot>>()
        whenever(auth.currentUser).thenReturn(usuario)
        whenever(usuario.uid).thenReturn("usuario-A")
        whenever(db.collection(Constants.COLECCION_CITAS)).thenReturn(coleccion)
        whenever(coleccion.whereEqualTo("usuarioId", "usuario-A")).thenReturn(consulta)
        whenever(consulta.get()).thenReturn(tarea)
        whenever(tarea.addOnSuccessListener(any())).thenReturn(tarea)

        CitaRepository(db, auth).obtenerCitas({}, {})

        verify(coleccion).whereEqualTo("usuarioId", "usuario-A")
        verify(consulta).get()
    }

    @Test
    fun sinSesion_noConsultaNiModificaFirestore() {
        val db = mock<FirebaseFirestore>()
        val auth = mock<FirebaseAuth>()
        val repository = CitaRepository(db, auth)
        var errores = 0
        val resultados = mutableListOf<Boolean>()

        repository.obtenerCitas({ error("Lectura inesperada") }) { errores++ }
        repository.obtenerCitaPorId("cita-A", { error("Lectura inesperada") }) { errores++ }
        repository.guardarCita(Cita(), resultados::add)
        repository.actualizarCita(Cita(id = "cita-A"), resultados::add)
        repository.eliminarCita("cita-A", resultados::add)

        assertEquals(2, errores)
        assertEquals(listOf(false, false, false), resultados)
        verifyNoInteractions(db)
    }
}
