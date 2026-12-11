package com.example.oursour.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.oursour.navigation.Routes
import com.example.oursour.viewmodel.DespensaViewModel

@Composable
fun DespensaScreen(navController: NavHostController, viewModel: DespensaViewModel = viewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // encabezado: saludo y accesos a carrito, pedidos y cerrar sesion
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mi despensa",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(text = "Hola, ${viewModel.nombreUsuario}", fontSize = 14.sp)
            }
            IconButton(onClick = { navController.navigate(Routes.carrito) }) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = "Carrito")
            }
            IconButton(onClick = { navController.navigate(Routes.escaner) }) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear QR")
            }
            IconButton(onClick = { navController.navigate(Routes.pedidos) }) {
                Icon(Icons.Filled.Receipt, contentDescription = "Mis pedidos")
            }
            IconButton(onClick = {
                viewModel.cerrarSesion {
                    navController.navigate(Routes.login) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
            }
        }

        Text(
            text = "Marca los ingredientes que tienes en casa",
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        OutlinedTextField(
            value = viewModel.busqueda,
            onValueChange = { viewModel.onBusquedaChange(it) },
            label = { Text("Buscar ingrediente") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // pestañas de categoria
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            viewModel.categorias.forEach { categoria ->
                FilterChip(
                    selected = viewModel.categoria == categoria,
                    onClick = { viewModel.onCategoriaChange(categoria) },
                    label = { Text(if (categoria == "") "Todas" else nombreCategoria(categoria)) }
                )
            }
        }

        // RNF-03: sin conexion se avisa, se sigue usando lo guardado en el telefono y el match queda deshabilitado
        if (viewModel.sinConexion) {
            Text(
                text = "Sin conexión con el servidor. Puedes usar tu despensa, pero no buscar recetas.",
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            TextoError(viewModel.mensajeError)
        }
        if (viewModel.mensajeError.isNotEmpty() || viewModel.sinConexion) {
            TextButton(onClick = { viewModel.cargar() }) {
                Text("Reintentar")
            }
        }

        // RF-05: los ingredientes frecuentes se sugieren para agregarlos de un toque
        val sugeridos = viewModel.frecuentesSugeridos()
        if (sugeridos.isNotEmpty()) {
            Text(text = "Tus frecuentes", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sugeridos.forEach { ingrediente ->
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.alternar(ingrediente) },
                        label = { Text(ingrediente.nombre) }
                    )
                }
            }
        }

        if (viewModel.cargando && viewModel.ingredientes.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(viewModel.ingredientesFiltrados()) { ingrediente ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.alternar(ingrediente) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = viewModel.tieneIngrediente(ingrediente),
                        onCheckedChange = { viewModel.alternar(ingrediente) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = ingrediente.nombre, fontSize = 16.sp)
                        Text(
                            text = nombreCategoria(ingrediente.categoria),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = { viewModel.alternarFrecuente(ingrediente) }) {
                        Icon(
                            imageVector = if (viewModel.esFrecuente(ingrediente)) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = if (viewModel.esFrecuente(ingrediente)) "Quitar de frecuentes" else "Marcar como frecuente",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                HorizontalDivider()
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (viewModel.seleccionados.size == 1) "1 ingrediente en tu despensa"
                    else "${viewModel.seleccionados.size} ingredientes en tu despensa",
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            if (viewModel.seleccionados.isNotEmpty()) {
                TextButton(onClick = { viewModel.vaciar() }) {
                    Text("Vaciar")
                }
            }
        }
        Button(
            onClick = { navController.navigate(Routes.resultados) },
            enabled = !viewModel.sinConexion,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("¿Qué puedo preparar?", fontSize = 16.sp)
        }
    }
}

fun nombreCategoria(categoria: String): String {
    return when (categoria) {
        "DESTILADO" -> "Destilados"
        "LICOR" -> "Licores"
        "JUGO" -> "Jugos"
        "FRUTA" -> "Frutas"
        "OTRO" -> "Otros"
        else -> categoria
    }
}
