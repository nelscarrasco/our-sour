package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.Ingrediente
import com.example.oursour.model.IngredienteTop
import com.example.oursour.model.PedidoResumen
import com.example.oursour.model.Producto
import com.example.oursour.model.ProductoRequest
import com.example.oursour.model.RecetaTop
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.AdminRepository
import com.example.oursour.repository.AuthRepository
import kotlinx.coroutines.launch

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AdminRepository(RetrofitClient.api, db.sesionDao())
    private val authRepository = AuthRepository(RetrofitClient.api, db.sesionDao(), db.despensaDao())

    val categorias = listOf("DESTILADO", "LICOR", "JUGO", "FRUTA", "OTRO")

    // 0 = Pedidos, 1 = Catalogo, 2 = Recetas, 3 = Metricas
    var pestana by mutableStateOf(0)
        private set
    var mensaje by mutableStateOf("")
        private set
    var cargando by mutableStateOf(false)
        private set

    // confirmacion pendiente: si no es null, la pantalla muestra el dialogo con este texto
    var confirmacion by mutableStateOf<String?>(null)
        private set
    private var accionPendiente: (() -> Unit)? = null

    var pedidos by mutableStateOf(listOf<PedidoResumen>())
        private set
    var ingredientes by mutableStateOf(listOf<Ingrediente>())
        private set
    var productos by mutableStateOf(listOf<Producto>())
        private set
    var ingredientesTop by mutableStateOf(listOf<IngredienteTop>())
        private set
    var recetasTop by mutableStateOf(listOf<RecetaTop>())
        private set

    // formulario de ingrediente (sirve para crear y para editar)
    var nombreIngrediente by mutableStateOf("")
        private set
    var categoriaIngrediente by mutableStateOf("FRUTA")
        private set
    // si no es null, el formulario esta editando este ingrediente
    var ingredienteEditando by mutableStateOf<Ingrediente?>(null)
        private set

    // formulario de producto (sirve para crear y para editar)
    // si no es null, el formulario esta editando este producto
    var productoEditando by mutableStateOf<Producto?>(null)
        private set
    var skuProducto by mutableStateOf("")
        private set
    var nombreProducto by mutableStateOf("")
        private set
    var precioProducto by mutableStateOf("")
        private set
    var stockProducto by mutableStateOf("")
        private set

    init {
        cargarTodo()
    }

    fun cambiarPestana(indice: Int) {
        pestana = indice
        mensaje = ""
    }

    fun cargarTodo() {
        cargando = true
        viewModelScope.launch {
            try {
                pedidos = repository.obtenerPedidos()
                ingredientes = repository.obtenerIngredientes()
                productos = repository.obtenerProductos()
                ingredientesTop = repository.ingredientesTop()
                recetasTop = repository.recetasTop()
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }

    // ---------- confirmacion ----------

    // toda accion del admin pasa primero por un dialogo, para evitar errores por un toque
    private fun pedirConfirmacion(texto: String, accion: () -> Unit) {
        confirmacion = texto
        accionPendiente = accion
    }

    fun confirmar() {
        accionPendiente?.invoke()
        descartarConfirmacion()
    }

    fun descartarConfirmacion() {
        confirmacion = null
        accionPendiente = null
    }

    // ---------- pedidos ----------

    // siguiente estado segun las transiciones del contrato; null si ya es un estado final
    fun siguienteEstado(estado: String): String? {
        return when (estado) {
            "SOLICITADO" -> "EN_PREPARACION"
            "EN_PREPARACION" -> "COMPLETADO"
            else -> null
        }
    }

    // estado al que se puede volver para corregir un error; null si no se puede volver
    fun estadoAnterior(estado: String): String? {
        return when (estado) {
            "EN_PREPARACION" -> "SOLICITADO"
            "COMPLETADO" -> "EN_PREPARACION"
            "CANCELADO" -> "SOLICITADO"
            else -> null
        }
    }

    fun avanzar(pedido: PedidoResumen, nombreEstado: String) {
        val siguiente = siguienteEstado(pedido.estado) ?: return
        pedirConfirmacion("¿Pasar el pedido #${pedido.id} a $nombreEstado?") { cambiarEstado(pedido, siguiente) }
    }

    fun revertir(pedido: PedidoResumen, nombreEstado: String) {
        val anterior = estadoAnterior(pedido.estado) ?: return
        pedirConfirmacion("¿Devolver el pedido #${pedido.id} a $nombreEstado?") { cambiarEstado(pedido, anterior) }
    }

    fun cancelar(pedido: PedidoResumen) {
        pedirConfirmacion("¿Cancelar el pedido #${pedido.id}?") { cambiarEstado(pedido, "CANCELADO") }
    }

    private fun cambiarEstado(pedido: PedidoResumen, nuevoEstado: String) {
        viewModelScope.launch {
            try {
                repository.cambiarEstado(pedido.id, nuevoEstado)
                pedidos = repository.obtenerPedidos()
                mensaje = "Pedido #${pedido.id} actualizado."
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    // ---------- ingredientes ----------

    fun onNombreIngredienteChange(valor: String) {
        nombreIngrediente = valor
    }

    fun onCategoriaIngredienteChange(valor: String) {
        categoriaIngrediente = valor
    }

    fun editarIngrediente(ingrediente: Ingrediente) {
        ingredienteEditando = ingrediente
        nombreIngrediente = ingrediente.nombre
        categoriaIngrediente = ingrediente.categoria
        mensaje = ""
    }

    fun cancelarEdicionIngrediente() {
        ingredienteEditando = null
        nombreIngrediente = ""
        categoriaIngrediente = "FRUTA"
    }

    fun guardarIngrediente() {
        if (nombreIngrediente.isBlank()) {
            mensaje = "Escribe el nombre del ingrediente."
            return
        }
        val editando = ingredienteEditando
        viewModelScope.launch {
            try {
                if (editando == null) {
                    val creado = repository.crearIngrediente(nombreIngrediente.trim(), categoriaIngrediente)
                    mensaje = "Ingrediente ${creado.nombre} creado."
                } else {
                    val editado = repository.editarIngrediente(editando.id, nombreIngrediente.trim(), categoriaIngrediente)
                    mensaje = "Ingrediente ${editado.nombre} actualizado."
                }
                ingredientes = repository.obtenerIngredientes()
                cancelarEdicionIngrediente()
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    fun eliminarIngrediente(ingrediente: Ingrediente) {
        pedirConfirmacion("¿Dar de baja el ingrediente ${ingrediente.nombre}?") { bajaIngrediente(ingrediente) }
    }

    private fun bajaIngrediente(ingrediente: Ingrediente) {
        viewModelScope.launch {
            try {
                repository.eliminarIngrediente(ingrediente.id)
                ingredientes = repository.obtenerIngredientes()
                mensaje = "Ingrediente ${ingrediente.nombre} dado de baja."
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    // ---------- productos ----------

    fun onSkuProductoChange(valor: String) {
        skuProducto = valor
    }

    fun onNombreProductoChange(valor: String) {
        nombreProducto = valor
    }

    fun onPrecioProductoChange(valor: String) {
        precioProducto = valor
    }

    fun onStockProductoChange(valor: String) {
        stockProducto = valor
    }

    fun validarProducto(): Boolean {
        if (skuProducto.isBlank() || nombreProducto.isBlank() || precioProducto.isBlank() || stockProducto.isBlank()) {
            mensaje = "Completa SKU, nombre, precio y stock."
            return false
        }
        val precio = precioProducto.toDoubleOrNull()
        val stock = stockProducto.toIntOrNull()
        if (precio == null || precio < 0) {
            mensaje = "El precio debe ser un número mayor o igual a 0."
            return false
        }
        if (stock == null || stock < 0) {
            mensaje = "El stock debe ser un número entero mayor o igual a 0."
            return false
        }
        return true
    }

    fun editarProducto(producto: Producto) {
        productoEditando = producto
        skuProducto = producto.sku
        nombreProducto = producto.nombre
        // 4990.0 se muestra como 4990
        precioProducto = producto.precioUnitario.toLong().toString()
        stockProducto = producto.stockSimulado.toString()
        mensaje = ""
    }

    fun cancelarEdicionProducto() {
        productoEditando = null
        skuProducto = ""
        nombreProducto = ""
        precioProducto = ""
        stockProducto = ""
    }

    fun guardarProducto() {
        if (!validarProducto()) return
        val editando = productoEditando
        // el PUT del backend reemplaza todo: al editar se reenvian la descripcion y el ingrediente que ya tenia
        val datos = ProductoRequest(
            sku = skuProducto.trim(),
            nombre = nombreProducto.trim(),
            descripcion = editando?.descripcion,
            precioUnitario = precioProducto.toDouble(),
            stockSimulado = stockProducto.toInt(),
            ingredienteId = editando?.ingredienteId
        )
        viewModelScope.launch {
            try {
                if (editando == null) {
                    val creado = repository.crearProducto(datos)
                    mensaje = "Producto ${creado.nombre} creado."
                } else {
                    val editado = repository.editarProducto(editando.id, datos)
                    mensaje = "Producto ${editado.nombre} actualizado."
                }
                productos = repository.obtenerProductos()
                cancelarEdicionProducto()
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    fun eliminarProducto(producto: Producto) {
        pedirConfirmacion("¿Dar de baja el producto ${producto.nombre}?") { bajaProducto(producto) }
    }

    private fun bajaProducto(producto: Producto) {
        viewModelScope.launch {
            try {
                repository.eliminarProducto(producto.id)
                productos = repository.obtenerProductos()
                mensaje = "Producto ${producto.nombre} dado de baja."
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    fun cerrarSesion(onListo: () -> Unit) {
        viewModelScope.launch {
            authRepository.cerrarSesion()
            onListo()
        }
    }
}
