package com.example.oursour.model

import androidx.room.Entity

// Ingrediente que el usuario marco como "frecuente" (la estrella en la despensa).
// Solo vive en el telefono (Room). La clave lleva el correo para que dos usuarios
// que usan el mismo telefono no vean los frecuentes del otro.
@Entity(tableName = "frecuente", primaryKeys = ["usuarioEmail", "ingredienteId"])
data class Frecuente(
    val usuarioEmail: String,
    val ingredienteId: Int
)
