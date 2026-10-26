package com.example.oursour.model

// El carrito es un pedido en estado ABIERTO
data class Pedido(
    val id: Long,
    val estado: String,
    val total: Double,
    val creadoEn: String,
    val actualizadoEn: String,
    val items: List<ItemPedido>
)

data class ItemPedido(
    val id: Long,
    val productoId: Int,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double
)

// Fila del historial de pedidos
data class PedidoResumen(
    val id: Long,
    val estado: String,
    val total: Double,
    val cantidadItems: Int,
    val creadoEn: String,
    val usuarioEmail: String?
)

// Respuesta paginada del backend
data class Pagina<T>(
    val contenido: List<T>,
    val pagina: Int,
    val tamano: Int,
    val totalElementos: Long,
    val totalPaginas: Int
)

data class AgregarItemRequest(
    val productoId: Int,
    val cantidad: Int
)

data class CantidadRequest(
    val cantidad: Int
)

data class CambiarEstadoRequest(
    val nuevoEstado: String
)
