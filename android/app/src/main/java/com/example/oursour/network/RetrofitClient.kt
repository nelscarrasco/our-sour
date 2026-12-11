package com.example.oursour.network

import com.example.oursour.model.ApiError
import com.google.gson.Gson
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

object RetrofitClient {

    // La app solo habla con el api-gateway (puerto 8080).
    // 10.0.2.2 es la IP con la que el emulador accede al localhost del PC.
    // En un telefono fisico: "adb reverse tcp:8080 tcp:8080" y usar "localhost",
    // o poner la IP del PC (y agregarla en res/xml/network_security_config.xml).
    private const val BASE_URL = "http://10.0.2.2:8080/"

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    // Convierte el error de una llamada en un mensaje para mostrar en pantalla
    fun mensajeDeError(e: Exception): String {
        return when (e) {
            is HttpException -> {
                val cuerpo = e.response()?.errorBody()?.string()
                val error = try {
                    Gson().fromJson(cuerpo, ApiError::class.java)
                } catch (ex: Exception) {
                    null
                }
                error?.mensaje ?: "Error del servidor (${e.code()})"
            }
            is IOException -> "No hay conexión con el servidor. Revisa tu internet."
            else -> "Ocurrió un error inesperado."
        }
    }
}
