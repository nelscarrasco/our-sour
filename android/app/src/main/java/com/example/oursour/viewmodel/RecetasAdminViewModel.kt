package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.model.Ingrediente
import com.example.oursour.model.Producto
import com.example.oursour.model.RecetaIngredienteRequest
import com.example.oursour.model.RecetaRequest
import com.example.oursour.model.RecetaResumen
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.AdminRepository
import kotlinx.coroutines.launch

// Un ingrediente dentro del formulario de la receta (la cantidad es texto porque se escribe en un campo)
data class LineaReceta(
    val ingredienteId: Int,
    val nombre: String,
    val cantidad: String,
    val unidad: String,
    val opcional: Boolean
)

// Mantenedor de recetas del administrador (RF-15)
class RecetasAdminViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AdminRepository(RetrofitClient.api, db.sesionDao())

    val unidades = listOf("ML", "OZ", "GR", "UNIDAD", "CUCHARADA", "CUCHARADITA", "HOJA", "GOTA", "AL_GUSTO")

    var recetas by mutableStateOf(listOf<RecetaResumen>())
        private set
    var ingredientes by mutableStateOf(listOf<Ingrediente>())
        private set
    var productos by mutableStateOf(listOf<Producto>())
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensaje by mutableStateOf("")
        private set

    // confirmacion para dar de baja una receta
    var recetaPorEliminar by mutableStateOf<RecetaResumen?>(null)
        private set

    // formulario: si formularioAbierto es false se muestra la lista de recetas
    var formularioAbierto by mutableStateOf(false)
        private set
    // null = receta nueva, con valor = editando esa receta
    var recetaEditandoId by mutableStateOf<Int?>(null)
        private set
    var titulo by mutableStateOf("")
        private set
    var descripcion by mutableStateOf("")
        private set
    var preparacion by mutableStateOf("")
        private set
    var conAlcohol by mutableStateOf(true)
        private set
    var productoId by mutableStateOf<Int?>(null)
        private set
    var lineas by mutableStateOf(listOf<LineaReceta>())
        private set

    fun cargar() {
        cargando = true
        viewModelScope.launch {
            try {
                recetas = repository.obtenerRecetas()
                ingredientes = repository.obtenerIngredientes()
                productos = repository.obtenerProductos()
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }

    // ---------- abrir y cerrar el formulario ----------

    fun nuevaReceta() {
        limpiarFormulario()
        formularioAbierto = true
    }

    // el detalle trae la preparacion y los ingredientes, que la lista no tiene
    fun editarReceta(receta: RecetaResumen) {
        viewModelScope.launch {
            try {
                val detalle = repository.obtenerReceta(receta.id)
                recetaEditandoId = detalle.id
                titulo = detalle.titulo
                descripcion = detalle.descripcion ?: ""
                preparacion = detalle.preparacion
                conAlcohol = detalle.conAlcohol
                productoId = detalle.productoDestacado?.id
                lineas = detalle.ingredientes.map {
                    LineaReceta(it.ingredienteId, it.nombre, textoCantidad(it.cantidad), it.unidad, it.opcional)
                }
                mensaje = ""
                formularioAbierto = true
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    fun cerrarFormulario() {
        formularioAbierto = false
        limpiarFormulario()
    }

    private fun limpiarFormulario() {
        recetaEditandoId = null
        titulo = ""
        descripcion = ""
        preparacion = ""
        conAlcohol = true
        productoId = null
        lineas = listOf()
    }

    // 60.0 -> "60", 2.5 -> "2.5"
    private fun textoCantidad(cantidad: Double): String {
        return if (cantidad % 1.0 == 0.0) cantidad.toLong().toString() else cantidad.toString()
    }

    // ---------- campos del formulario ----------

    fun onTituloChange(valor: String) {
        titulo = valor
    }

    fun onDescripcionChange(valor: String) {
        descripcion = valor
    }

    fun onPreparacionChange(valor: String) {
        preparacion = valor
    }

    fun onConAlcoholChange(valor: Boolean) {
        conAlcohol = valor
    }

    fun onProductoChange(id: Int?) {
        productoId = id
    }

    // ---------- ingredientes de la receta ----------

    // los que todavia no estan en la receta (un ingrediente no se puede repetir)
    fun ingredientesDisponibles(): List<Ingrediente> {
        return ingredientes.filter { ingrediente -> lineas.none { it.ingredienteId == ingrediente.id } }
    }

    fun agregarIngrediente(ingrediente: Ingrediente) {
        lineas = lineas + LineaReceta(ingrediente.id, ingrediente.nombre, "1", "ML", false)
    }

    fun quitarIngrediente(ingredienteId: Int) {
        lineas = lineas.filter { it.ingredienteId != ingredienteId }
    }

    fun onCantidadChange(ingredienteId: Int, valor: String) {
        lineas = lineas.map { if (it.ingredienteId == ingredienteId) it.copy(cantidad = valor) else it }
    }

    fun onUnidadChange(ingredienteId: Int, unidad: String) {
        lineas = lineas.map { if (it.ingredienteId == ingredienteId) it.copy(unidad = unidad) else it }
    }

    fun onOpcionalChange(ingredienteId: Int, opcional: Boolean) {
        lineas = lineas.map { if (it.ingredienteId == ingredienteId) it.copy(opcional = opcional) else it }
    }

    // ---------- guardar ----------

    // devuelve el mensaje de error, o null si el formulario esta bien
    private fun validar(): String? {
        if (titulo.isBlank()) return "Escribe el título de la receta."
        if (titulo.trim().length > 120) return "El título puede tener hasta 120 caracteres."
        if (descripcion.trim().length > 500) return "La descripción puede tener hasta 500 caracteres."
        if (preparacion.isBlank()) return "Escribe la preparación."
        if (lineas.isEmpty()) return "Agrega al menos un ingrediente."
        if (lineas.all { it.opcional }) return "Al menos un ingrediente debe ser obligatorio."
        for (linea in lineas) {
            if (linea.unidad == "AL_GUSTO") continue
            val cantidad = linea.cantidad.replace(",", ".").toDoubleOrNull()
            if (cantidad == null || cantidad <= 0 || cantidad >= 10000) {
                return "La cantidad de ${linea.nombre} debe ser mayor que 0 y menor que 10000."
            }
        }
        return null
    }

    fun guardar() {
        val error = validar()
        if (error != null) {
            mensaje = error
            return
        }
        val receta = RecetaRequest(
            titulo = titulo.trim(),
            descripcion = descripcion.trim().ifEmpty { null },
            preparacion = preparacion.trim(),
            conAlcohol = conAlcohol,
            imagenUrl = null,
            productoId = productoId,
            ingredientes = lineas.map {
                // "al gusto" no lleva cantidad: se envia 1 como en los datos de prueba
                val cantidad = if (it.unidad == "AL_GUSTO") 1.0 else it.cantidad.replace(",", ".").toDouble()
                RecetaIngredienteRequest(it.ingredienteId, cantidad, it.unidad, it.opcional)
            }
        )
        val editandoId = recetaEditandoId
        viewModelScope.launch {
            try {
                if (editandoId == null) {
                    val creada = repository.crearReceta(receta)
                    mensaje = "Receta ${creada.titulo} creada."
                } else {
                    val editada = repository.editarReceta(editandoId, receta)
                    mensaje = "Receta ${editada.titulo} actualizada."
                }
                recetas = repository.obtenerRecetas()
                cerrarFormulario()
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }

    // ---------- dar de baja ----------

    fun pedirBaja(receta: RecetaResumen) {
        recetaPorEliminar = receta
    }

    fun descartarBaja() {
        recetaPorEliminar = null
    }

    fun confirmarBaja() {
        val receta = recetaPorEliminar ?: return
        recetaPorEliminar = null
        viewModelScope.launch {
            try {
                repository.eliminarReceta(receta.id)
                recetas = repository.obtenerRecetas()
                mensaje = "Receta ${receta.titulo} dada de baja."
            } catch (e: Exception) {
                mensaje = RetrofitClient.mensajeDeError(e)
            }
        }
    }
}
