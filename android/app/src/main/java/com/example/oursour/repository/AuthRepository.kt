package com.example.oursour.repository

import com.example.oursour.dao.DespensaDao
import com.example.oursour.dao.SesionDao
import com.example.oursour.model.AuthResponse
import com.example.oursour.model.LoginRequest
import com.example.oursour.model.RegistroRequest
import com.example.oursour.model.Sesion
import com.example.oursour.network.ApiService

class AuthRepository(
    private val api: ApiService,
    private val sesionDao: SesionDao,
    private val despensaDao: DespensaDao
) {

    suspend fun login(email: String, password: String): Sesion {
        val respuesta = api.login(LoginRequest(email, password))
        return guardarSesion(respuesta)
    }

    suspend fun registrar(nombre: String, email: String, password: String): Sesion {
        val respuesta = api.registro(RegistroRequest(email, password, nombre))
        return guardarSesion(respuesta)
    }

    suspend fun obtenerSesion(): Sesion? {
        return sesionDao.obtener()
    }

    // al cerrar sesion se borra tambien la despensa: es de ese usuario
    suspend fun cerrarSesion() {
        sesionDao.borrar()
        despensaDao.vaciar()
    }

    private suspend fun guardarSesion(respuesta: AuthResponse): Sesion {
        val sesion = Sesion(
            token = respuesta.token,
            email = respuesta.email,
            nombre = respuesta.nombre,
            esAdmin = respuesta.roles.contains("ROLE_ADMIN")
        )
        sesionDao.guardar(sesion)
        return sesion
    }
}
