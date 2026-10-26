package com.example.oursour.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Ingrediente del catalogo. Viene del backend y se guarda en Room
// para que la despensa funcione sin internet.
@Entity(tableName = "ingrediente")
data class Ingrediente(
    @PrimaryKey val id: Int,
    val nombre: String,
    val categoria: String,
    val activo: Boolean = true
)

// Lo que se envia al backend para crear un ingrediente (admin)
data class IngredienteRequest(
    val nombre: String,
    val categoria: String
)
