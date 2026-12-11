package com.example.oursour.network

import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Prueba como se convierte cada error de la red en el mensaje que ve el usuario
class RetrofitClientTest {

    // arma el error que lanza Retrofit cuando el backend responde 4xx o 5xx
    private fun errorHttp(codigo: Int, cuerpo: String): HttpException {
        val body = ResponseBody.create(MediaType.parse("application/json"), cuerpo)
        return HttpException(Response.error<Any>(codigo, body))
    }

    @Test
    fun errorDelBackendMuestraElMensajeDelApiError() {
        val json = """{"status":409,"codigo":"STOCK_INSUFICIENTE","mensaje":"No hay stock suficiente de Jugo de limón."}"""

        val mensaje = RetrofitClient.mensajeDeError(errorHttp(409, json))

        assertEquals("No hay stock suficiente de Jugo de limón.", mensaje)
    }

    @Test
    fun errorHttpSinCuerpoUsaElCodigo() {
        val mensaje = RetrofitClient.mensajeDeError(errorHttp(502, ""))

        assertEquals("Error del servidor (502)", mensaje)
    }

    @Test
    fun errorHttpConCuerpoQueNoEsJsonUsaElCodigo() {
        val mensaje = RetrofitClient.mensajeDeError(errorHttp(500, "<html>Bad gateway</html>"))

        assertEquals("Error del servidor (500)", mensaje)
    }

    @Test
    fun sinRedAvisaQueNoHayConexion() {
        val mensaje = RetrofitClient.mensajeDeError(IOException("Unable to resolve host"))

        assertEquals("No hay conexión con el servidor. Revisa tu internet.", mensaje)
    }

    @Test
    fun cualquierOtroErrorEsInesperado() {
        val mensaje = RetrofitClient.mensajeDeError(IllegalStateException("algo raro"))

        assertEquals("Ocurrió un error inesperado.", mensaje)
    }
}
