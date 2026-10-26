package com.example.oursour.model

// Metricas del panel de administrador
data class IngredienteTop(
    val ingredienteId: Int,
    val nombre: String,
    val veces: Long
)

data class RecetaTop(
    val recetaId: Int,
    val titulo: String,
    val veces: Long
)

// Forma de todos los errores del backend
data class ApiError(
    val status: Int,
    val codigo: String,
    val mensaje: String
)
