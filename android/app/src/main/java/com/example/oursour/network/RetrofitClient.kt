package com.example.oursour.network

import com.example.oursour.model.ApiError
import com.google.gson.Gson
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

object RetrofitClient {

    // La app solo habla con el api-gateway (puerto 8080), que corre en el PC.
    // - Telefono fisico: la IP del PC en la red wifi (en Windows: ipconfig, adaptador Wi-Fi).
    //   Si cambias de red, cambia esta IP y la de res/xml/network_security_config.xml.
    // - Emulador de Android Studio: usar "10.0.2.2", que es el localhost del PC.
    const val IP_SERVIDOR = "192.168.0.137"
    const val BASE_URL = "http://$IP_SERVIDOR:8080/"

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    // Convierte cualquier error de una llamada en un mensaje para mostrar en pantalla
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
