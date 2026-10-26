package com.example.oursour.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Ingrediente que el usuario marco como "lo tengo en casa".
// Solo vive en el telefono (Room), el backend no la guarda.
@Entity(tableName = "despensa")
data class Despensa(
    @PrimaryKey val ingredienteId: Int
)
