package com.example.oursour.datos

// Punto unico de acceso a los datos de la app.
// Hoy apunta a DatosLocales: la app funciona sin backend (lo pide la pauta de esta etapa).
object ClienteDatos {

    val api: ApiService = DatosLocales

    // Convierte cualquier error en un mensaje para mostrar en pantalla
    fun mensajeDeError(e: Exception): String {
        return if (e is ErrorApp) e.message ?: "Ocurrió un error." else "Ocurrió un error inesperado."
    }
}

// Error de una regla de negocio (clave incorrecta, sin stock, ...) con un mensaje para el usuario
class ErrorApp(mensaje: String) : Exception(mensaje)
