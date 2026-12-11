package com.example.oursour.repository

import com.example.oursour.dao.SesionDao
import com.example.oursour.model.MatchRequest
import com.example.oursour.model.MatchResponse
import com.example.oursour.model.RecetaDetalle
import com.example.oursour.network.ApiService

class RecetaRepository(
    private val api: ApiService,
    private val sesionDao: SesionDao
) {

    // recetas que se pueden preparar (o casi) con los ingredientes de la despensa.
    // "Te falta poco" = como maximo 2 faltantes; las que usan tus ingredientes pero les falta
    // mas llegan aparte, en otrasConTusIngredientes.
    suspend fun buscarRecetas(ingredienteIds: List<Int>): MatchResponse {
        val pedido = MatchRequest(
            ingredienteIds = ingredienteIds,
            incluirCasiPreparables = true,
            maxFaltantes = 2
        )
        return api.match(bearer(), pedido)
    }

    suspend fun obtenerReceta(id: Int): RecetaDetalle {
        return api.receta(bearer(), id)
    }

    private suspend fun bearer(): String {
        return "Bearer " + (sesionDao.obtener()?.token ?: "")
    }
}
