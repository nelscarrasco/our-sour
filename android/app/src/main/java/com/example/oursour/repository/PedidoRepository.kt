package com.example.oursour.repository

import com.example.oursour.dao.SesionDao
import com.example.oursour.model.AgregarItemRequest
import com.example.oursour.model.CantidadRequest
import com.example.oursour.model.Pedido
import com.example.oursour.model.PedidoResumen
import com.example.oursour.network.ApiService

// Carrito y pedidos del consumidor
class PedidoRepository(
    private val api: ApiService,
    private val sesionDao: SesionDao
) {

    suspend fun obtenerCarrito(): Pedido {
        return api.carrito(bearer())
    }

    suspend fun agregarAlCarrito(productoId: Int, cantidad: Int): Pedido {
        return api.agregarAlCarrito(bearer(), AgregarItemRequest(productoId, cantidad))
    }

    suspend fun cambiarCantidad(itemId: Long, cantidad: Int): Pedido {
        return api.cambiarCantidad(bearer(), itemId, CantidadRequest(cantidad))
    }

    suspend fun quitarDelCarrito(itemId: Long): Pedido {
        return api.quitarDelCarrito(bearer(), itemId)
    }

    suspend fun confirmarCarrito(): Pedido {
        return api.confirmarCarrito(bearer())
    }

    suspend fun obtenerPedidos(): List<PedidoResumen> {
        return api.pedidos(bearer()).contenido
    }

    suspend fun cancelarPedido(id: Long): Pedido {
        return api.cancelarPedido(bearer(), id)
    }

    private suspend fun bearer(): String {
        return "Bearer " + (sesionDao.obtener()?.token ?: "")
    }
}
