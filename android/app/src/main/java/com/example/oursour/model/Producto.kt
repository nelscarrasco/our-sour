package com.example.oursour.model

data class Producto(
    val id: Int,
    val sku: String,
    val nombre: String,
    val descripcion: String?,
    val precioUnitario: Double,
    val stockSimulado: Int,
    val ingredienteId: Int?,
    val activo: Boolean
)

// Lo que se envia al backend para crear un producto (admin)
data class ProductoRequest(
    val sku: String,
    val nombre: String,
    val descripcion: String?,
    val precioUnitario: Double,
    val stockSimulado: Int,
    val ingredienteId: Int?
)
