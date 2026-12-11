package com.example.oursour.repository

import com.example.oursour.dao.DespensaDao
import com.example.oursour.dao.FrecuenteDao
import com.example.oursour.dao.IngredienteDao
import com.example.oursour.dao.SesionDao
import com.example.oursour.model.Despensa
import com.example.oursour.model.Frecuente
import com.example.oursour.model.Ingrediente
import com.example.oursour.network.ApiService
import retrofit2.HttpException
import java.io.IOException

class IngredienteRepository(
    private val api: ApiService,
    private val ingredienteDao: IngredienteDao,
    private val despensaDao: DespensaDao,
    private val sesionDao: SesionDao,
    private val frecuenteDao: FrecuenteDao
) {

    // true si la ultima carga no pudo hablar con el servidor (sin red o servicio caido)
    var sinConexion = false
        private set

    // Trae los ingredientes del backend y los guarda en Room.
    // Si no hay internet, devuelve los que quedaron guardados la ultima vez.
    suspend fun obtenerIngredientes(): List<Ingrediente> {
        return try {
            val desdeServidor = api.ingredientes(bearer())
            ingredienteDao.borrarTodos()
            ingredienteDao.insertarTodos(desdeServidor)
            sinConexion = false
            desdeServidor
        } catch (e: Exception) {
            sinConexion = e is IOException || (e is HttpException && e.code() >= 500)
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

    // ---------- frecuentes (solo Room, funcionan sin red) ----------

    suspend fun obtenerFrecuentes(): List<Int> {
        val email = sesionDao.obtener()?.email ?: return listOf()
        return frecuenteDao.obtenerDe(email).map { it.ingredienteId }
    }

    suspend fun agregarFrecuente(ingredienteId: Int) {
        val email = sesionDao.obtener()?.email ?: return
        frecuenteDao.agregar(Frecuente(email, ingredienteId))
    }

    suspend fun quitarFrecuente(ingredienteId: Int) {
        val email = sesionDao.obtener()?.email ?: return
        frecuenteDao.quitar(Frecuente(email, ingredienteId))
    }

    private suspend fun bearer(): String {
        return "Bearer " + (sesionDao.obtener()?.token ?: "")
    }
}
