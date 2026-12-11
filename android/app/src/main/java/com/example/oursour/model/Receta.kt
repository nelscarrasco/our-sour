package com.example.oursour.model

data class RecetaResumen(
    val id: Int,
    val titulo: String,
    val descripcion: String?,
    val conAlcohol: Boolean,
    val imagenUrl: String?
)

data class RecetaDetalle(
    val id: Int,
    val titulo: String,
    val descripcion: String?,
    val preparacion: String,
    val conAlcohol: Boolean,
    val imagenUrl: String?,
    val productoDestacado: Producto?,
    val ingredientes: List<RecetaIngrediente>
)

data class RecetaIngrediente(
    val ingredienteId: Int,
    val nombre: String,
    val categoria: String,
    val cantidad: Double,
    val unidad: String,
    val opcional: Boolean,
    val producto: Producto?
)

// ---------- match: recetas segun la despensa ----------

data class MatchRequest(
    val ingredienteIds: List<Int>,
    val incluirCasiPreparables: Boolean,
    val maxFaltantes: Int
)

data class MatchResponse(
    val preparables: List<RecetaMatch>,
    val casiPreparables: List<RecetaMatch>,
    // usan alguno de tus ingredientes, pero les faltan mas
    val otrasConTusIngredientes: List<RecetaMatch>,
    val ingredientesIgnorados: List<Int>,
    val sugerenciasDeInicio: Boolean
)

data class RecetaMatch(
    val receta: RecetaResumen,
    val cobertura: Double,
    val faltantes: List<Faltante>
)

data class Faltante(
    val ingredienteId: Int,
    val nombre: String,
    val producto: Producto?
)

// Lo que se envia al backend para crear o editar una receta (admin)
data class RecetaRequest(
    val titulo: String,
    val descripcion: String?,
    val preparacion: String,
    val conAlcohol: Boolean,
    val imagenUrl: String?,
    val productoId: Int?,
    val ingredientes: List<RecetaIngredienteRequest>
)

data class RecetaIngredienteRequest(
    val ingredienteId: Int,
    val cantidad: Double,
    val unidad: String,
    val opcional: Boolean
)
