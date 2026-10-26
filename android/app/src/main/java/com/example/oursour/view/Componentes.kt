package com.example.oursour.view

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import java.text.NumberFormat
import java.util.Locale

// Barra superior simple con boton de volver, que usan varias pantallas
@Composable
fun Encabezado(titulo: String, navController: NavHostController) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { navController.popBackStack() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Text(
            text = titulo,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// Mensaje de error en rojo (no se muestra si esta vacio)
@Composable
fun TextoError(mensaje: String) {
    if (mensaje.isNotEmpty()) {
        Text(
            text = mensaje,
            color = MaterialTheme.colorScheme.error,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

// Precio en pesos chilenos sin decimales: 4990.0 -> "$4.990"
fun formatearPrecio(valor: Double): String {
    val formato = NumberFormat.getNumberInstance(Locale("es", "CL"))
    formato.maximumFractionDigits = 0
    return "$" + formato.format(valor)
}

// "1 producto", "3 productos"
fun textoProductos(cantidad: Int): String {
    return if (cantidad == 1) "1 producto" else "$cantidad productos"
}

// Estado del pedido legible: EN_PREPARACION -> "En preparación"
fun nombreEstado(estado: String): String {
    return when (estado) {
        "ABIERTO" -> "Carrito"
        "SOLICITADO" -> "Solicitado"
        "EN_PREPARACION" -> "En preparación"
        "COMPLETADO" -> "Completado"
        "CANCELADO" -> "Cancelado"
        else -> estado
    }
}

// Fecha del backend "2026-10-25T22:34:47.22" -> "25-10-2026 22:34"
fun formatearFecha(fecha: String): String {
    if (fecha.length < 16) return fecha
    val dia = fecha.substring(8, 10)
    val mes = fecha.substring(5, 7)
    val anio = fecha.substring(0, 4)
    val hora = fecha.substring(11, 16)
    return "$dia-$mes-$anio $hora"
}
