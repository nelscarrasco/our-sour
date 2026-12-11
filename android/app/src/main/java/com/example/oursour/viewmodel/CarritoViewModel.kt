package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.ItemPedido
import com.example.oursour.model.Pedido
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.PedidoRepository
import kotlinx.coroutines.launch

class CarritoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = PedidoRepository(RetrofitClient.api, db.sesionDao())

    var carrito by mutableStateOf<Pedido?>(null)
        private set
    // cuando no es null, la pantalla muestra la confirmacion de compra
    var pedidoConfirmado by mutableStateOf<Pedido?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensajeError by mutableStateOf("")
        private set

    init {
        cargar()
    }

    fun cargar() {
        ejecutar { repository.obtenerCarrito() }
    }

    fun sumar(item: ItemPedido) {
        ejecutar { repository.cambiarCantidad(item.id, item.cantidad + 1) }
    }

    // con cantidad 1, restar equivale a quitar el producto
    fun restar(item: ItemPedido) {
        if (item.cantidad <= 1) {
            quitar(item)
        } else {
            ejecutar { repository.cambiarCantidad(item.id, item.cantidad - 1) }
        }
    }

    fun quitar(item: ItemPedido) {
        ejecutar { repository.quitarDelCarrito(item.id) }
    }

    fun confirmar() {
        cargando = true
        mensajeError = ""
        viewModelScope.launch {
            try {
                pedidoConfirmado = repository.confirmarCarrito()
                carrito = repository.obtenerCarrito()
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }

    fun cerrarConfirmacion() {
        pedidoConfirmado = null
    }

    // todas las acciones devuelven el carrito actualizado: se reemplaza el que se muestra
    private fun ejecutar(accion: suspend () -> Pedido) {
        cargando = true
        mensajeError = ""
        viewModelScope.launch {
            try {
                carrito = accion()
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }
}
