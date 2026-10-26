package com.example.oursour.datos

import com.example.oursour.model.AgregarItemRequest
import com.example.oursour.model.AuthResponse
import com.example.oursour.model.CambiarEstadoRequest
import com.example.oursour.model.CantidadRequest
import com.example.oursour.model.Ingrediente
import com.example.oursour.model.IngredienteRequest
import com.example.oursour.model.IngredienteTop
import com.example.oursour.model.LoginRequest
import com.example.oursour.model.MatchRequest
import com.example.oursour.model.MatchResponse
import com.example.oursour.model.Pagina
import com.example.oursour.model.Pedido
import com.example.oursour.model.PedidoResumen
import com.example.oursour.model.Producto
import com.example.oursour.model.ProductoRequest
import com.example.oursour.model.RecetaDetalle
import com.example.oursour.model.RecetaTop
import com.example.oursour.model.RegistroRequest

// Operaciones de datos que usan los repositorios.
// En esta etapa las implementa DatosLocales (en memoria, sin backend). En la Unidad 3 se
// implementan con Retrofit hacia el backend, y los repositorios no cambian.
// "token" identifica la sesion del usuario que hace la operacion.
interface ApiService {

    // ---------- autenticacion ----------
    suspend fun login(body: LoginRequest): AuthResponse
    suspend fun registro(body: RegistroRequest): AuthResponse

    // ---------- catalogo ----------
    suspend fun ingredientes(token: String): List<Ingrediente>
    suspend fun match(token: String, body: MatchRequest): MatchResponse
    suspend fun receta(token: String, id: Int): RecetaDetalle

    // ---------- carrito ----------
    suspend fun carrito(token: String): Pedido
    suspend fun agregarAlCarrito(token: String, body: AgregarItemRequest): Pedido
    suspend fun cambiarCantidad(token: String, itemId: Long, body: CantidadRequest): Pedido
    suspend fun quitarDelCarrito(token: String, itemId: Long): Pedido
    suspend fun confirmarCarrito(token: String): Pedido

    // ---------- pedidos ----------
    suspend fun pedidos(token: String, size: Int = 50): Pagina<PedidoResumen>
    suspend fun cancelarPedido(token: String, id: Long): Pedido

    // ---------- administrador ----------
    suspend fun pedidosAdmin(token: String, size: Int = 50): Pagina<PedidoResumen>
    suspend fun cambiarEstado(token: String, id: Long, body: CambiarEstadoRequest): Pedido
    suspend fun productos(token: String, size: Int = 50): Pagina<Producto>
    suspend fun crearProducto(token: String, body: ProductoRequest): Producto
    suspend fun eliminarProducto(token: String, id: Int)
    suspend fun crearIngrediente(token: String, body: IngredienteRequest): Ingrediente
    suspend fun eliminarIngrediente(token: String, id: Int)
    suspend fun ingredientesTop(token: String): List<IngredienteTop>
    suspend fun recetasTop(token: String): List<RecetaTop>
}
