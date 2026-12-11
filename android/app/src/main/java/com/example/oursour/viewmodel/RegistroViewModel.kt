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

class RegistroViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AuthRepository(RetrofitClient.api, db.sesionDao(), db.despensaDao())

    var nombre by mutableStateOf("")
        private set
    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var confirmarPassword by mutableStateOf("")
        private set
    var mensajeError by mutableStateOf("")
        private set
    var cargando by mutableStateOf(false)
        private set

    fun onNombreChange(valor: String) {
        nombre = valor
        mensajeError = ""
    }

    fun onEmailChange(valor: String) {
        email = valor
        mensajeError = ""
    }

    fun onPasswordChange(valor: String) {
        password = valor
        mensajeError = ""
    }

    fun onConfirmarPasswordChange(valor: String) {
        confirmarPassword = valor
        mensajeError = ""
    }

    // mismas reglas que valida el backend (docs/api-contract.md, POST /auth/registro)
    fun validar(): Boolean {
        if (nombre.isBlank() || email.isBlank() || password.isBlank() || confirmarPassword.isBlank()) {
            mensajeError = "Completa todos los campos."
            return false
        }
        if (nombre.length > 80) {
            mensajeError = "El nombre puede tener hasta 80 caracteres."
            return false
        }
        if (!email.contains("@") || !email.contains(".")) {
            mensajeError = "El correo no es válido."
            return false
        }
        if (password.length < 8) {
            mensajeError = "La contraseña debe tener al menos 8 caracteres."
            return false
        }
        if (password != confirmarPassword) {
            mensajeError = "Las contraseñas no coinciden."
            return false
        }
        return true
    }

    fun registrar(onExito: () -> Unit) {
        if (!validar()) return
        cargando = true
        viewModelScope.launch {
            try {
                repository.registrar(nombre.trim(), email.trim(), password)
                onExito()
            } catch (e: Exception) {
                mensajeError = RetrofitClient.mensajeDeError(e)
            }
            cargando = false
        }
    }
}
