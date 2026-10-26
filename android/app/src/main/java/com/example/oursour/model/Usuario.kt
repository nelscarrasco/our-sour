package com.example.oursour.model

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegistroRequest(
    val email: String,
    val password: String,
    val nombre: String
)

// Respuesta de /auth/login y /auth/registro
data class AuthResponse(
    val token: String,
    val email: String,
    val nombre: String,
    val roles: List<String>
)
