package com.example.dogapp.model

data class Cita(
    val id: String = "",
    val turno: Int = 0,
    val nombreMascota: String = "",
    val raza: String = "",
    val propietario: String = "",
    val telefono: String = "",
    val sintoma: String = "",
    val imagenUrl: String = "",
    val usuarioId: String = "",
)
