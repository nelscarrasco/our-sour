package com.example.oursour.repository

import com.example.oursour.dao.DespensaDao
import com.example.oursour.dao.IngredienteDao
import com.example.oursour.dao.SesionDao
import com.example.oursour.model.Despensa
import com.example.oursour.model.Ingrediente
import com.example.oursour.network.ApiService

class IngredienteRepository(
    private val api: ApiService,
    private val ingredienteDao: IngredienteDao,
    private val despensaDao: DespensaDao,
    private val sesionDao: SesionDao
) {

    // Trae los ingredientes del backend y los guarda en Room.
    // Si no hay internet, devuelve los que quedaron guardados la ultima vez.
    suspend fun obtenerIngredientes(): List<Ingrediente> {
        return try {
            val desdeServidor = api.ingredientes(bearer())
            ingredienteDao.borrarTodos()
            ingredienteDao.insertarTodos(desdeServidor)
            desdeServidor
        } catch (e: Exception) {
            val guardados = ingredienteDao.obtenerTodos()
            if (guardados.isEmpty()) throw e
            guardados
        }
    }

    suspend fun obtenerDespensa(): List<Int> {
        return despensaDao.obtenerTodos().map { it.ingredienteId }
    }

    suspend fun agregarADespensa(ingredienteId: Int) {
        despensaDao.agregar(Despensa(ingredienteId))
    }

    suspend fun quitarDeDespensa(ingredienteId: Int) {
        despensaDao.quitar(Despensa(ingredienteId))
    }

    suspend fun vaciarDespensa() {
        despensaDao.vaciar()
    }

    private suspend fun bearer(): String {
        return "Bearer " + (sesionDao.obtener()?.token ?: "")
    }
}
