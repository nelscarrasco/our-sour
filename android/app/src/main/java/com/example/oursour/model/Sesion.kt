package com.example.oursour.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Sesion del usuario logueado. Se guarda en Room (una sola fila, id = 1)
// para que la app recuerde el login al cerrarse.
@Entity(tableName = "sesion")
data class Sesion(
    @PrimaryKey val id: Int = 1,
    val token: String,
    val email: String,
    val nombre: String,
    val esAdmin: Boolean
)
