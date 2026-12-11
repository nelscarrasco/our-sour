package com.example.oursour.network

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
import com.example.oursour.model.RecetaRequest
import com.example.oursour.model.RecetaResumen
import com.example.oursour.model.RecetaTop
import com.example.oursour.model.RegistroRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints del api-gateway (docs/api-contract.md).
// Las rutas protegidas reciben el token en la cabecera Authorization: "Bearer <token>".
interface ApiService {

    // ---------- autenticacion ----------
    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/v1/auth/registro")
    suspend fun registro(@Body body: RegistroRequest): AuthResponse

    // ---------- catalogo ----------
    @GET("api/v1/ingredientes")
    suspend fun ingredientes(@Header("Authorization") token: String): List<Ingrediente>

    @POST("api/v1/recetas/match")
    suspend fun match(@Header("Authorization") token: String, @Body body: MatchRequest): MatchResponse

    @GET("api/v1/recetas/{id}")
    suspend fun receta(@Header("Authorization") token: String, @Path("id") id: Int): RecetaDetalle

    // ---------- carrito ----------
    @GET("api/v1/carrito")
    suspend fun carrito(@Header("Authorization") token: String): Pedido

    @POST("api/v1/carrito/items")
    suspend fun agregarAlCarrito(@Header("Authorization") token: String, @Body body: AgregarItemRequest): Pedido

    @PUT("api/v1/carrito/items/{itemId}")
    suspend fun cambiarCantidad(
        @Header("Authorization") token: String,
        @Path("itemId") itemId: Long,
        @Body body: CantidadRequest
    ): Pedido

    @DELETE("api/v1/carrito/items/{itemId}")
    suspend fun quitarDelCarrito(@Header("Authorization") token: String, @Path("itemId") itemId: Long): Pedido

    @POST("api/v1/carrito/confirmar")
    suspend fun confirmarCarrito(@Header("Authorization") token: String): Pedido

    // ---------- pedidos ----------
    @GET("api/v1/pedidos")
    suspend fun pedidos(@Header("Authorization") token: String, @Query("size") size: Int = 50): Pagina<PedidoResumen>

    @POST("api/v1/pedidos/{id}/cancelar")
    suspend fun cancelarPedido(@Header("Authorization") token: String, @Path("id") id: Long): Pedido

    // ---------- administrador ----------
    @GET("api/v1/admin/pedidos")
    suspend fun pedidosAdmin(@Header("Authorization") token: String, @Query("size") size: Int = 50): Pagina<PedidoResumen>

    @PATCH("api/v1/admin/pedidos/{id}/estado")
    suspend fun cambiarEstado(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body body: CambiarEstadoRequest
    ): Pedido

    @GET("api/v1/productos")
    suspend fun productos(@Header("Authorization") token: String, @Query("size") size: Int = 50): Pagina<Producto>

    @POST("api/v1/productos")
    suspend fun crearProducto(@Header("Authorization") token: String, @Body body: ProductoRequest): Producto

    @PUT("api/v1/productos/{id}")
    suspend fun editarProducto(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: ProductoRequest
    ): Producto

    @DELETE("api/v1/productos/{id}")
    suspend fun eliminarProducto(@Header("Authorization") token: String, @Path("id") id: Int)

    @POST("api/v1/ingredientes")
    suspend fun crearIngrediente(@Header("Authorization") token: String, @Body body: IngredienteRequest): Ingrediente

    @PUT("api/v1/ingredientes/{id}")
    suspend fun editarIngrediente(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: IngredienteRequest
    ): Ingrediente

    @DELETE("api/v1/ingredientes/{id}")
    suspend fun eliminarIngrediente(@Header("Authorization") token: String, @Path("id") id: Int)

    @GET("api/v1/admin/metricas/ingredientes-top")
    suspend fun ingredientesTop(@Header("Authorization") token: String): List<IngredienteTop>

    @GET("api/v1/admin/metricas/recetas-top")
    suspend fun recetasTop(@Header("Authorization") token: String): List<RecetaTop>

    // ---------- recetas (administrador) ----------
    @GET("api/v1/recetas")
    suspend fun recetas(@Header("Authorization") token: String, @Query("size") size: Int = 50): Pagina<RecetaResumen>

    @POST("api/v1/recetas")
    suspend fun crearReceta(@Header("Authorization") token: String, @Body body: RecetaRequest): RecetaDetalle

    @PUT("api/v1/recetas/{id}")
    suspend fun editarReceta(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: RecetaRequest
    ): RecetaDetalle

    @DELETE("api/v1/recetas/{id}")
    suspend fun eliminarReceta(@Header("Authorization") token: String, @Path("id") id: Int)
}
