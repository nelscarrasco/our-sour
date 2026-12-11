package com.example.oursour.repository

import com.example.oursour.dao.SesionDao
import com.example.oursour.model.CambiarEstadoRequest
import com.example.oursour.model.Ingrediente
import com.example.oursour.model.IngredienteRequest
import com.example.oursour.model.IngredienteTop
import com.example.oursour.model.Pedido
import com.example.oursour.model.PedidoResumen
import com.example.oursour.model.Producto
import com.example.oursour.model.ProductoRequest
import com.example.oursour.model.RecetaDetalle
import com.example.oursour.model.RecetaRequest
import com.example.oursour.model.RecetaResumen
import com.example.oursour.model.RecetaTop
import com.example.oursour.network.ApiService

// Todo lo del panel de administrador (requiere ROLE_ADMIN)
class AdminRepository(
    private val api: ApiService,
    private val sesionDao: SesionDao
) {

    // ---------- pedidos ----------
    suspend fun obtenerPedidos(): List<PedidoResumen> {
        return api.pedidosAdmin(bearer()).contenido
    }

    suspend fun cambiarEstado(pedidoId: Long, nuevoEstado: String): Pedido {
        return api.cambiarEstado(bearer(), pedidoId, CambiarEstadoRequest(nuevoEstado))
    }

    // ---------- catalogo ----------
    suspend fun obtenerIngredientes(): List<Ingrediente> {
        return api.ingredientes(bearer())
    }

    suspend fun crearIngrediente(nombre: String, categoria: String): Ingrediente {
        return api.crearIngrediente(bearer(), IngredienteRequest(nombre, categoria))
    }

    suspend fun editarIngrediente(id: Int, nombre: String, categoria: String): Ingrediente {
        return api.editarIngrediente(bearer(), id, IngredienteRequest(nombre, categoria))
    }

    suspend fun eliminarIngrediente(id: Int) {
        api.eliminarIngrediente(bearer(), id)
    }

    suspend fun obtenerProductos(): List<Producto> {
        return api.productos(bearer()).contenido
    }

    suspend fun crearProducto(producto: ProductoRequest): Producto {
        return api.crearProducto(bearer(), producto)
    }

    suspend fun editarProducto(id: Int, producto: ProductoRequest): Producto {
        return api.editarProducto(bearer(), id, producto)
    }

    suspend fun eliminarProducto(id: Int) {
        api.eliminarProducto(bearer(), id)
    }

    // ---------- recetas ----------
    suspend fun obtenerRecetas(): List<RecetaResumen> {
        return api.recetas(bearer()).contenido
    }

    suspend fun obtenerReceta(id: Int): RecetaDetalle {
        return api.receta(bearer(), id)
    }

    suspend fun crearReceta(receta: RecetaRequest): RecetaDetalle {
        return api.crearReceta(bearer(), receta)
    }

    suspend fun editarReceta(id: Int, receta: RecetaRequest): RecetaDetalle {
        return api.editarReceta(bearer(), id, receta)
    }

    suspend fun eliminarReceta(id: Int) {
        api.eliminarReceta(bearer(), id)
    }

    // ---------- metricas ----------
    suspend fun ingredientesTop(): List<IngredienteTop> {
        return api.ingredientesTop(bearer())
    }

    suspend fun recetasTop(): List<RecetaTop> {
        return api.recetasTop(bearer())
    }

    private suspend fun bearer(): String {
        return "Bearer " + (sesionDao.obtener()?.token ?: "")
    }
}
