package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.Ingrediente
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.AuthRepository
import com.example.oursour.repository.IngredienteRepository
import kotlinx.coroutines.launch

class DespensaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = IngredienteRepository(
        RetrofitClient.api, db.ingredienteDao(), db.despensaDao(), db.sesionDao(), db.frecuenteDao()
    )
    private val authRepository = AuthRepository(RetrofitClient.api, db.sesionDao(), db.despensaDao())

    // "" significa todas las categorias
    val categorias = listOf("", "DESTILADO", "LICOR", "JUGO", "FRUTA", "OTRO")

    var ingredientes by mutableStateOf(listOf<Ingrediente>())
        private set
    var seleccionados by mutableStateOf(setOf<Int>())
        private set
    // ingredientes marcados con la estrella (se guardan en Room)
    var frecuentes by mutableStateOf(setOf<Int>())
        private set
    var busqueda by mutableStateOf("")
        private set
    var categoria by mutableStateOf("")
        private set
    var nombreUsuario by mutableStateOf("")
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensajeError by mutableStateOf("")
        private set
    // sin red o con el servicio caido: se avisa y se deshabilita el match
    var sinConexion by mutableStateOf(false)
        private set

    init {
        cargar()
    }

    fun cargar() {
        cargando = true
        mensajeError = ""
        viewModelScope.launch {
            nombreUsuario = authRepository.obtenerSesion()?.nombre ?: ""
            seleccionados = repository.obtenerDespensa().toSet()
            frecuentes = repository.obtenerFrecuentes().toSet()
            try {
                ingredientes = repository.obtenerIngredientes()
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            sinConexion = repository.sinConexion
            cargando = false
        }
    }

    fun onBusquedaChange(valor: String) {
        busqueda = valor
    }

    fun onCategoriaChange(valor: String) {
        categoria = valor
    }

    // lista que se muestra: filtrada por categoria y por el texto buscado
    fun ingredientesFiltrados(): List<Ingrediente> {
        return ingredientes.filter { ingrediente ->
            (categoria == "" || ingrediente.categoria == categoria) &&
                ingrediente.nombre.contains(busqueda.trim(), ignoreCase = true)
        }
    }

    fun tieneIngrediente(ingrediente: Ingrediente): Boolean {
        return seleccionados.contains(ingrediente.id)
    }

    // marcar o desmarcar un ingrediente: se guarda al tiro en Room
    fun alternar(ingrediente: Ingrediente) {
        val ingredienteId = ingrediente.id
        viewModelScope.launch {
            if (seleccionados.contains(ingredienteId)) {
                repository.quitarDeDespensa(ingredienteId)
                seleccionados = seleccionados - ingredienteId
            } else {
                repository.agregarADespensa(ingredienteId)
                seleccionados = seleccionados + ingredienteId
            }
        }
    }

    fun esFrecuente(ingrediente: Ingrediente): Boolean {
        return frecuentes.contains(ingrediente.id)
    }

    // marcar o quitar la estrella: se guarda en Room, no necesita red
    fun alternarFrecuente(ingrediente: Ingrediente) {
        viewModelScope.launch {
            if (frecuentes.contains(ingrediente.id)) {
                repository.quitarFrecuente(ingrediente.id)
                frecuentes = frecuentes - ingrediente.id
            } else {
                repository.agregarFrecuente(ingrediente.id)
                frecuentes = frecuentes + ingrediente.id
            }
        }
    }

    // los frecuentes que todavia no estan en la despensa: se sugieren para agregarlos de un toque
    fun frecuentesSugeridos(): List<Ingrediente> {
        return ingredientes.filter { frecuentes.contains(it.id) && !seleccionados.contains(it.id) }
    }

    fun vaciar() {
        viewModelScope.launch {
            repository.vaciarDespensa()
            seleccionados = setOf()
        }
    }

    fun cerrarSesion(onListo: () -> Unit) {
        viewModelScope.launch {
            authRepository.cerrarSesion()
            onListo()
        }
    }
}
