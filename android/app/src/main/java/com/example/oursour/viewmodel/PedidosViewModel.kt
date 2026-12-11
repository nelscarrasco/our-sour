package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.PedidoResumen
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.PedidoRepository
import kotlinx.coroutines.launch

class PedidosViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = PedidoRepository(RetrofitClient.api, db.sesionDao())

    var pedidos by mutableStateOf(listOf<PedidoResumen>())
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensajeError by mutableStateOf("")
        private set

    init {
        cargar()
    }

    fun cargar() {
        cargando = true
        mensajeError = ""
        viewModelScope.launch {
            try {
                pedidos = repository.obtenerPedidos()
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }

    // solo un pedido SOLICITADO se puede cancelar
    fun puedeCancelar(pedido: PedidoResumen): Boolean {
        return pedido.estado == "SOLICITADO"
    }

    fun cancelar(pedido: PedidoResumen) {
        viewModelScope.launch {
            try {
                repository.cancelarPedido(pedido.id)
                pedidos = repository.obtenerPedidos()
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
        }
    }
}
