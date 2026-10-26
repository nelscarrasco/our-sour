package com.example.oursour.datos

import com.example.oursour.model.AgregarItemRequest
import com.example.oursour.model.AuthResponse
import com.example.oursour.model.CambiarEstadoRequest
import com.example.oursour.model.CantidadRequest
import com.example.oursour.model.Faltante
import com.example.oursour.model.Ingrediente
import com.example.oursour.model.IngredienteRequest
import com.example.oursour.model.IngredienteTop
import com.example.oursour.model.ItemPedido
import com.example.oursour.model.LoginRequest
import com.example.oursour.model.MatchRequest
import com.example.oursour.model.MatchResponse
import com.example.oursour.model.Pagina
import com.example.oursour.model.Pedido
import com.example.oursour.model.PedidoResumen
import com.example.oursour.model.Producto
import com.example.oursour.model.ProductoRequest
import com.example.oursour.model.RecetaDetalle
import com.example.oursour.model.RecetaIngrediente
import com.example.oursour.model.RecetaMatch
import com.example.oursour.model.RecetaResumen
import com.example.oursour.model.RecetaTop
import com.example.oursour.model.RegistroRequest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Implementacion local de los datos de la app: usuarios, catalogo, recetas, carrito y pedidos
// viven en memoria mientras la app esta abierta. Aplica las mismas reglas que el backend
// (docs/api-contract.md) para que la app se comporte igual cuando se conecte en la Unidad 3.
object DatosLocales : ApiService {

    // ---------- estado en memoria ----------

    private class UsuarioLocal(val id: Long, val email: String, val password: String,
                               val nombre: String, val esAdmin: Boolean)

    private class ItemLocal(val id: Long, val productoId: Int, val nombre: String,
                            var cantidad: Int, val precio: Double)

    private class PedidoLocal(val id: Long, val usuarioId: Long, val usuarioEmail: String,
                              var estado: String, val creadoEn: String, var actualizadoEn: String,
                              val items: MutableList<ItemLocal>)

    private val usuarios = mutableListOf(
        UsuarioLocal(1, "admin@oursour.cl", "Admin123!", "Equipo Comercial", true),
        UsuarioLocal(2, "valentina@demo.cl", "Demo123!", "Valentina Rojas", false),
        UsuarioLocal(3, "matias@demo.cl", "Demo123!", "Matias Soto", false)
    )

    private val ingredientes = Semilla.ingredientes
        .map { Ingrediente(it.id, it.nombre, it.categoria, true) }
        .toMutableList()

    private val productos = Semilla.productos
        .map { Producto(it.id, it.sku, it.nombre, it.descripcion, it.precio, it.stock, it.ingredienteId, true) }
        .toMutableList()

    private val pedidos = mutableListOf(
        PedidoLocal(1, 2, "valentina@demo.cl", "SOLICITADO", haceDias(6), haceDias(6), mutableListOf(
            ItemLocal(1, 1, "Mix Sour Clásico 500 ml", 2, 4990.0),
            ItemLocal(2, 5, "Jarabe de Goma Premium 250 ml", 1, 3290.0))),
        PedidoLocal(3, 3, "matias@demo.cl", "EN_PREPARACION", haceDias(3), haceDias(3), mutableListOf(
            ItemLocal(5, 4, "Mix Mojito 500 ml", 1, 4990.0),
            ItemLocal(6, 7, "Jugo de Arándano Premium 1 L", 2, 4390.0)))
    )

    // metricas: cuantas veces se busco cada ingrediente y se abrio cada receta (parten del seed)
    private val busquedasPorIngrediente = mutableMapOf(
        1 to 4L, 13 to 4L, 26 to 3L, 29 to 5L, 2 to 1L, 14 to 1L, 30 to 1L, 16 to 1L,
        25 to 1L, 27 to 1L, 17 to 1L, 15 to 1L, 5 to 1L, 19 to 1L, 28 to 1L, 32 to 1L
    )
    private val visitasPorReceta = mutableMapOf(
        1 to 4L, 7 to 2L, 2 to 1L, 10 to 1L, 9 to 1L, 13 to 1L, 4 to 1L, 3 to 1L
    )

    private var siguienteUsuarioId = 4L
    private var siguientePedidoId = 4L
    private var siguienteItemId = 7L

    // ---------- autenticacion ----------

    override suspend fun login(body: LoginRequest): AuthResponse {
        val usuario = usuarios.find { it.email.equals(body.email, ignoreCase = true) && it.password == body.password }
            ?: throw ErrorApp("Correo o contraseña incorrectos.")
        return respuestaDeSesion(usuario)
    }

    override suspend fun registro(body: RegistroRequest): AuthResponse {
        if (usuarios.any { it.email.equals(body.email, ignoreCase = true) }) {
            throw ErrorApp("Ya existe una cuenta con ese correo.")
        }
        // el registro siempre crea un consumidor; las cuentas admin vienen en los datos de prueba
        val nuevo = UsuarioLocal(siguienteUsuarioId++, body.email, body.password, body.nombre, false)
        usuarios.add(nuevo)
        return respuestaDeSesion(nuevo)
    }

    private fun respuestaDeSesion(usuario: UsuarioLocal): AuthResponse {
        val roles = if (usuario.esAdmin) listOf("ROLE_ADMIN") else listOf("ROLE_USER")
        return AuthResponse("local-${usuario.id}", usuario.email, usuario.nombre, roles)
    }

    // el token tiene la forma "Bearer local-<id del usuario>"
    private fun usuarioDe(token: String): UsuarioLocal {
        val id = token.substringAfter("local-").toLongOrNull()
        return usuarios.find { it.id == id }
            ?: throw ErrorApp("Tu sesión no es válida. Cierra sesión y vuelve a entrar.")
    }

    private fun exigirAdmin(token: String) {
        if (!usuarioDe(token).esAdmin) throw ErrorApp("No tienes permisos para esta acción.")
    }

    // ---------- catalogo ----------

    override suspend fun ingredientes(token: String): List<Ingrediente> {
        usuarioDe(token)
        return ingredientes.filter { it.activo }.sortedBy { it.nombre }
    }

    override suspend fun receta(token: String, id: Int): RecetaDetalle {
        usuarioDe(token)
        val receta = Semilla.recetas.find { it.id == id } ?: throw ErrorApp("La receta no existe.")
        visitasPorReceta[id] = (visitasPorReceta[id] ?: 0L) + 1
        val filas = Semilla.recetaIngredientes.filter { it.recetaId == id }
            .sortedWith(compareBy({ it.opcional }, { nombreIngrediente(it.ingredienteId) }))
        val lista = filas.map { fila ->
            RecetaIngrediente(fila.ingredienteId, nombreIngrediente(fila.ingredienteId),
                categoriaIngrediente(fila.ingredienteId), fila.cantidad, fila.unidad, fila.opcional,
                productoQueCubre(fila.ingredienteId))
        }
        val destacado = productos.find { it.id == receta.productoId && it.activo }
        return RecetaDetalle(receta.id, receta.titulo, receta.descripcion, receta.preparacion,
            receta.conAlcohol, null, destacado, lista)
    }

    // ---------- match: recetas segun la despensa ----------

    override suspend fun match(token: String, body: MatchRequest): MatchResponse {
        usuarioDe(token)
        val maxFaltantes = minOf(body.maxFaltantes, 3)
        val pedidosIds = body.ingredienteIds.distinct()
        val activos = ingredientes.filter { it.activo }.map { it.id }.toSet()
        val despensa = pedidosIds.filter { it in activos }.toSet()
        val ignorados = pedidosIds.filter { it !in activos }
        despensa.forEach { busquedasPorIngrediente[it] = (busquedasPorIngrediente[it] ?: 0L) + 1 }

        // lo que decide que recetas coinciden: la despensa sin el hielo
        val propios = despensa - Semilla.ID_HIELO
        if (propios.isEmpty()) {
            return sugerenciasDeInicio(despensa, ignorados)
        }

        val preparables = mutableListOf<RecetaMatch>()
        val casi = mutableListOf<RecetaMatch>()
        val otras = mutableListOf<RecetaMatch>()
        for (receta in Semilla.recetas) {
            val obligatorios = obligatoriosDe(receta.id)
            if (obligatorios.none { it in propios }) continue
            val faltantes = obligatorios.filter { it !in despensa }
            val resultado = RecetaMatch(resumenDe(receta), cobertura(obligatorios.size - faltantes.size, obligatorios.size),
                faltantesDe(faltantes))
            when {
                faltantes.isEmpty() -> preparables.add(resultado)
                !body.incluirCasiPreparables -> {}
                faltantes.size <= maxFaltantes -> casi.add(resultado)
                else -> otras.add(resultado)
            }
        }
        val orden = compareByDescending<RecetaMatch> { it.cobertura }.thenBy { it.receta.titulo }
        return MatchResponse(
            preparables.sortedWith(orden),
            casi.sortedWith(orden),
            otras.sortedWith(compareBy<RecetaMatch> { it.faltantes.size }.thenBy { it.receta.titulo }).take(10),
            ignorados,
            false
        )
    }

    // despensa vacia (o solo con hielo): las 5 recetas con menos ingredientes por conseguir
    private fun sugerenciasDeInicio(despensa: Set<Int>, ignorados: List<Int>): MatchResponse {
        val sugeridas = Semilla.recetas
            .map { receta ->
                val faltantes = obligatoriosDe(receta.id).filter { it !in despensa }
                RecetaMatch(resumenDe(receta), 0.0, faltantesDe(faltantes))
            }
            .sortedWith(compareBy<RecetaMatch> { it.faltantes.size }.thenBy { it.receta.titulo })
            .take(5)
        return MatchResponse(sugeridas, listOf(), listOf(), ignorados, true)
    }

    private fun obligatoriosDe(recetaId: Int): List<Int> {
        return Semilla.recetaIngredientes.filter { it.recetaId == recetaId && !it.opcional }.map { it.ingredienteId }
    }

    private fun faltantesDe(ids: List<Int>): List<Faltante> {
        return ids.map { Faltante(it, nombreIngrediente(it), productoQueCubre(it)) }.sortedBy { it.nombre }
    }

    private fun resumenDe(receta: RecetaSemilla): RecetaResumen {
        return RecetaResumen(receta.id, receta.titulo, receta.descripcion, receta.conAlcohol, null)
    }

    // cubiertos / total, con dos decimales: 5 de 6 -> 0.83
    private fun cobertura(cubiertos: Int, total: Int): Double {
        if (total == 0) return 1.0
        return (cubiertos * 100.0 / total).roundToInt() / 100.0
    }

    private fun nombreIngrediente(id: Int): String = ingredientes.find { it.id == id }?.nombre ?: ""

    private fun categoriaIngrediente(id: Int): String = ingredientes.find { it.id == id }?.categoria ?: ""

    // primer producto activo que cubre el ingrediente; null para los genericos (hielo, menta...)
    private fun productoQueCubre(ingredienteId: Int): Producto? {
        return productos.find { it.ingredienteId == ingredienteId && it.activo }
    }

    // ---------- carrito ----------

    override suspend fun carrito(token: String): Pedido {
        return aPedido(carritoDe(usuarioDe(token)))
    }

    override suspend fun agregarAlCarrito(token: String, body: AgregarItemRequest): Pedido {
        val carrito = carritoDe(usuarioDe(token))
        validarCantidad(body.cantidad)
        val producto = productoVendible(body.productoId)
        val existente = carrito.items.find { it.productoId == producto.id }
        val total = body.cantidad + (existente?.cantidad ?: 0)
        validarStock(producto, total)
        if (existente != null) {
            existente.cantidad = total
        } else {
            // el precio y el nombre se copian al agregar: no cambian aunque cambie el catalogo
            carrito.items.add(ItemLocal(siguienteItemId++, producto.id, producto.nombre, body.cantidad, producto.precioUnitario))
        }
        carrito.actualizadoEn = ahora()
        return aPedido(carrito)
    }

    override suspend fun cambiarCantidad(token: String, itemId: Long, body: CantidadRequest): Pedido {
        val carrito = carritoDe(usuarioDe(token))
        validarCantidad(body.cantidad)
        val item = carrito.items.find { it.id == itemId } ?: throw ErrorApp("El producto no está en tu carrito.")
        validarStock(productoVendible(item.productoId), body.cantidad)
        item.cantidad = body.cantidad
        carrito.actualizadoEn = ahora()
        return aPedido(carrito)
    }

    override suspend fun quitarDelCarrito(token: String, itemId: Long): Pedido {
        val carrito = carritoDe(usuarioDe(token))
        carrito.items.removeAll { it.id == itemId }
        carrito.actualizadoEn = ahora()
        return aPedido(carrito)
    }

    override suspend fun confirmarCarrito(token: String): Pedido {
        val carrito = carritoDe(usuarioDe(token))
        if (carrito.items.isEmpty()) throw ErrorApp("Tu carrito está vacío.")
        for (item in carrito.items) {
            validarStock(productoVendible(item.productoId), item.cantidad)
        }
        carrito.estado = "SOLICITADO"
        carrito.actualizadoEn = ahora()
        return aPedido(carrito)
    }

    // el carrito es el pedido del usuario en estado ABIERTO; si no tiene, se crea vacio
    private fun carritoDe(usuario: UsuarioLocal): PedidoLocal {
        return pedidos.find { it.usuarioId == usuario.id && it.estado == "ABIERTO" }
            ?: PedidoLocal(siguientePedidoId++, usuario.id, usuario.email, "ABIERTO", ahora(), ahora(), mutableListOf())
                .also { pedidos.add(it) }
    }

    private fun productoVendible(id: Int): Producto {
        val producto = productos.find { it.id == id } ?: throw ErrorApp("El producto no existe.")
        if (!producto.activo) throw ErrorApp("${producto.nombre} ya no está disponible.")
        return producto
    }

    private fun validarCantidad(cantidad: Int) {
        if (cantidad < 1 || cantidad > 99) throw ErrorApp("La cantidad debe estar entre 1 y 99.")
    }

    private fun validarStock(producto: Producto, cantidad: Int) {
        if (cantidad > producto.stockSimulado) throw ErrorApp("No hay stock suficiente de ${producto.nombre}.")
    }

    // ---------- pedidos ----------

    override suspend fun pedidos(token: String, size: Int): Pagina<PedidoResumen> {
        val usuario = usuarioDe(token)
        return pagina(pedidos.filter { it.usuarioId == usuario.id && it.estado != "ABIERTO" }, false)
    }

    override suspend fun cancelarPedido(token: String, id: Long): Pedido {
        val usuario = usuarioDe(token)
        val pedido = pedidos.find { it.id == id && it.usuarioId == usuario.id } ?: throw ErrorApp("El pedido no existe.")
        if (pedido.estado != "SOLICITADO") throw ErrorApp("Solo se puede cancelar un pedido Solicitado.")
        pedido.estado = "CANCELADO"
        pedido.actualizadoEn = ahora()
        return aPedido(pedido)
    }

    // ---------- administrador ----------

    override suspend fun pedidosAdmin(token: String, size: Int): Pagina<PedidoResumen> {
        exigirAdmin(token)
        return pagina(pedidos.filter { it.estado != "ABIERTO" }, true)
    }

    // avanza segun las transiciones, o vuelve un paso atras para corregir un error
    override suspend fun cambiarEstado(token: String, id: Long, body: CambiarEstadoRequest): Pedido {
        exigirAdmin(token)
        val pedido = pedidos.find { it.id == id && it.estado != "ABIERTO" } ?: throw ErrorApp("El pedido no existe.")
        val avanzar = when (pedido.estado) {
            "SOLICITADO" -> listOf("EN_PREPARACION", "CANCELADO")
            "EN_PREPARACION" -> listOf("COMPLETADO")
            else -> listOf()
        }
        val volver = when (pedido.estado) {
            "EN_PREPARACION" -> "SOLICITADO"
            "COMPLETADO" -> "EN_PREPARACION"
            "CANCELADO" -> "SOLICITADO"
            else -> null
        }
        if (body.nuevoEstado !in avanzar && body.nuevoEstado != volver) {
            throw ErrorApp("No se puede pasar de ${pedido.estado} a ${body.nuevoEstado}.")
        }
        pedido.estado = body.nuevoEstado
        pedido.actualizadoEn = ahora()
        return aPedido(pedido)
    }

    override suspend fun productos(token: String, size: Int): Pagina<Producto> {
        usuarioDe(token)
        val activos = productos.filter { it.activo }.sortedBy { it.nombre }
        return Pagina(activos, 0, size, activos.size.toLong(), 1)
    }

    override suspend fun crearProducto(token: String, body: ProductoRequest): Producto {
        exigirAdmin(token)
        if (productos.any { it.sku.equals(body.sku, ignoreCase = true) }) {
            throw ErrorApp("Ya existe un producto con SKU ${body.sku}.")
        }
        val nuevo = Producto((productos.maxOfOrNull { it.id } ?: 0) + 1, body.sku, body.nombre, body.descripcion,
            body.precioUnitario, body.stockSimulado, body.ingredienteId, true)
        productos.add(nuevo)
        return nuevo
    }

    // baja logica: el producto queda inactivo, no se borra
    override suspend fun eliminarProducto(token: String, id: Int) {
        exigirAdmin(token)
        val indice = productos.indexOfFirst { it.id == id && it.activo }
        if (indice < 0) throw ErrorApp("El producto no existe.")
        productos[indice] = productos[indice].copy(activo = false)
    }

    override suspend fun crearIngrediente(token: String, body: IngredienteRequest): Ingrediente {
        exigirAdmin(token)
        if (ingredientes.any { it.nombre.equals(body.nombre, ignoreCase = true) }) {
            throw ErrorApp("Ya existe un ingrediente llamado ${body.nombre}.")
        }
        val nuevo = Ingrediente((ingredientes.maxOfOrNull { it.id } ?: 0) + 1, body.nombre, body.categoria, true)
        ingredientes.add(nuevo)
        return nuevo
    }

    override suspend fun eliminarIngrediente(token: String, id: Int) {
        exigirAdmin(token)
        val indice = ingredientes.indexOfFirst { it.id == id && it.activo }
        if (indice < 0) throw ErrorApp("El ingrediente no existe.")
        ingredientes[indice] = ingredientes[indice].copy(activo = false)
    }

    override suspend fun ingredientesTop(token: String): List<IngredienteTop> {
        exigirAdmin(token)
        return busquedasPorIngrediente.map { (id, veces) -> IngredienteTop(id, nombreIngrediente(id), veces) }
            .sortedWith(compareByDescending<IngredienteTop> { it.veces }.thenBy { it.nombre })
            .take(10)
    }

    override suspend fun recetasTop(token: String): List<RecetaTop> {
        exigirAdmin(token)
        return visitasPorReceta.map { (id, veces) ->
            RecetaTop(id, Semilla.recetas.find { it.id == id }?.titulo ?: "", veces)
        }.sortedWith(compareByDescending<RecetaTop> { it.veces }.thenBy { it.titulo }).take(10)
    }

    // ---------- conversiones ----------

    private fun aPedido(p: PedidoLocal): Pedido {
        val items = p.items.map { ItemPedido(it.id, it.productoId, it.nombre, it.cantidad, it.precio, it.precio * it.cantidad) }
        return Pedido(p.id, p.estado, items.sumOf { it.subtotal }, p.creadoEn, p.actualizadoEn, items)
    }

    // mas nuevo primero; el email del cliente solo lo ve el admin
    private fun pagina(lista: List<PedidoLocal>, conEmail: Boolean): Pagina<PedidoResumen> {
        val resumenes = lista.sortedByDescending { it.creadoEn }.map { p ->
            PedidoResumen(p.id, p.estado, p.items.sumOf { it.precio * it.cantidad }, p.items.size, p.creadoEn,
                if (conEmail) p.usuarioEmail else null)
        }
        return Pagina(resumenes, 0, resumenes.size, resumenes.size.toLong(), 1)
    }

    private fun ahora(): String = formatoFecha().format(Date())

    private fun haceDias(dias: Int): String =
        formatoFecha().format(Date(System.currentTimeMillis() - dias * 24L * 60 * 60 * 1000))

    private fun formatoFecha() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
}
