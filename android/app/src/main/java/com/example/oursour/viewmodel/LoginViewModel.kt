package com.example.oursour.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.oursour.database.AppDatabase
import com.example.oursour.network.RetrofitClient
import com.example.oursour.repository.AuthRepository
import kotlinx.coroutines.launch

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AuthRepository(RetrofitClient.api, db.sesionDao(), db.despensaDao())

    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var mensajeError by mutableStateOf("")
        private set
    var cargando by mutableStateOf(false)
        private set

    fun onEmailChange(valor: String) {
        email = valor
        mensajeError = ""
    }

    fun onPasswordChange(valor: String) {
        password = valor
        mensajeError = ""
    }

    // Si ya habia una sesion guardada en Room, se entra directo sin pedir la clave
    fun revisarSesion(onSesionActiva: (esAdmin: Boolean) -> Unit) {
        viewModelScope.launch {
            val sesion = repository.obtenerSesion()
            if (sesion != null) {
                onSesionActiva(sesion.esAdmin)
            }
        }
    }

    fun validar(): Boolean {
        if (email.isBlank() || password.isBlank()) {
            mensajeError = "Completa el correo y la contraseña."
            return false
        }
        if (!email.contains("@")) {
            mensajeError = "El correo no es válido."
            return false
        }
        return true
    }

    fun login(onExito: (esAdmin: Boolean) -> Unit) {
        if (!validar()) return
        cargando = true
        viewModelScope.launch {
            try {
                val sesion = repository.login(email.trim(), password)
                password = ""
                onExito(sesion.esAdmin)
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }
}
