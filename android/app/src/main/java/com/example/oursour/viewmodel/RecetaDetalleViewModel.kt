package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.RecetaDetalle
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.IngredienteRepository
import com.example.oursour.repository.PedidoRepository
import com.example.oursour.repository.RecetaRepository
import kotlinx.coroutines.launch

class RecetaDetalleViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val recetaRepository = RecetaRepository(RetrofitClient.api, db.sesionDao())
    private val ingredienteRepository = IngredienteRepository(
        RetrofitClient.api, db.ingredienteDao(), db.despensaDao(), db.sesionDao(), db.frecuenteDao()
    )
    private val pedidoRepository = PedidoRepository(RetrofitClient.api, db.sesionDao())

    var receta by mutableStateOf<RecetaDetalle?>(null)
        private set
    var despensa by mutableStateOf(setOf<Int>())
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensajeError by mutableStateOf("")
        private set
    // aviso corto despues de agregar al carro (exito o error)
    var mensaje by mutableStateOf("")
        private set

    fun cargar(recetaId: Int) {
        if (receta?.id == recetaId) return
        cargando = true
        mensajeError = ""
        viewModelScope.launch {
            try {
                despensa = ingredienteRepository.obtenerDespensa().toSet()
                receta = recetaRepository.obtenerReceta(recetaId)
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }

    // un ingrediente obligatorio que no esta en la despensa es un "faltante"
    fun esFaltante(ingredienteId: Int, opcional: Boolean): Boolean {
        return !opcional && !despensa.contains(ingredienteId)
    }

    fun agregarAlCarro(productoId: Int, nombre: String) {
        viewModelScope.launch {
            try {
                pedidoRepository.agregarAlCarrito(productoId, 1)
                mensaje = "$nombre agregado al carro."
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    fun limpiarMensaje() {
        mensaje = ""
    }
}
