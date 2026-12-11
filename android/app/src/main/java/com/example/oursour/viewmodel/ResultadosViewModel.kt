package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.MatchResponse
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.IngredienteRepository
import com.example.oursour.repository.RecetaRepository
import kotlinx.coroutines.launch

class ResultadosViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val ingredienteRepository = IngredienteRepository(
        RetrofitClient.api, db.ingredienteDao(), db.despensaDao(), db.sesionDao(), db.frecuenteDao()
    )
    private val recetaRepository = RecetaRepository(RetrofitClient.api, db.sesionDao())

    // Los cuatro estados de la pantalla: CARGANDO, ERROR, VACIO o LISTO
    var estado by mutableStateOf("CARGANDO")
        private set
    var resultado by mutableStateOf<MatchResponse?>(null)
        private set
    var mensajeError by mutableStateOf("")
        private set

    init {
        buscar()
    }

    fun buscar() {
        estado = "CARGANDO"
        viewModelScope.launch {
            try {
                val despensa = ingredienteRepository.obtenerDespensa()
                val respuesta = recetaRepository.buscarRecetas(despensa)
                resultado = respuesta
                estado = if (estaVacio(respuesta)) "VACIO" else "LISTO"
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
                estado = "ERROR"
            }
        }
    }

    private fun estaVacio(respuesta: MatchResponse): Boolean {
        return respuesta.preparables.isEmpty() && respuesta.casiPreparables.isEmpty() &&
            respuesta.otrasConTusIngredientes.isEmpty()
    }
}
