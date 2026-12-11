package com.example.oursour.view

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.oursour.navigation.Routes
import com.example.oursour.viewmodel.AdminViewModel

@Composable
fun AdminScreen(navController: NavHostController, viewModel: AdminViewModel = viewModel()) {
    val pestanas = listOf("Pedidos", "Catálogo", "Recetas", "Métricas")

    // dialogo de confirmacion antes de cualquier cambio
    val confirmacion = viewModel.confirmacion
    if (confirmacion != null) {
        AlertDialog(
            onDismissRequest = { viewModel.descartarConfirmacion() },
            title = { Text("Confirmar") },
            text = { Text(confirmacion) },
            confirmButton = {
                Button(onClick = { viewModel.confirmar() }, shape = RoundedCornerShape(10.dp)) {
                    Text("Sí, confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.descartarConfirmacion() }) {
                    Text("No")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Panel de administración",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.cargarTodo() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Recargar")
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

        TabRow(selectedTabIndex = viewModel.pestana) {
            pestanas.forEachIndexed { indice, titulo ->
                Tab(
                    selected = viewModel.pestana == indice,
                    onClick = { viewModel.cambiarPestana(indice) },
                    text = { Text(titulo) }
                )
            }
        }

        if (viewModel.mensaje.isNotEmpty()) {
            Text(
                text = viewModel.mensaje,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
        if (viewModel.cargando) {
            CircularProgressIndicator(modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(16.dp))
        }

        when (viewModel.pestana) {
            0 -> PestanaPedidos(viewModel)
            1 -> PestanaCatalogo(viewModel)
            2 -> PestanaRecetas()
            else -> PestanaMetricas(viewModel)
        }
    }
}

@Composable
fun PestanaPedidos(viewModel: AdminViewModel) {
    if (viewModel.pedidos.isEmpty() && !viewModel.cargando) {
        Text(text = "No hay pedidos.", modifier = Modifier.padding(16.dp))
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp)
    ) {
        items(viewModel.pedidos) { pedido ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Pedido #${pedido.id}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(text = nombreEstado(pedido.estado), color = MaterialTheme.colorScheme.primary)
                    }
                    Text(text = pedido.usuarioEmail ?: "", fontSize = 13.sp)
                    Text(
                        text = "${formatearFecha(pedido.creadoEn)} · ${textoProductos(pedido.cantidadItems)} · ${formatearPrecio(pedido.total)}",
                        fontSize = 13.sp
                    )
                    val siguiente = viewModel.siguienteEstado(pedido.estado)
                    val anterior = viewModel.estadoAnterior(pedido.estado)
                    Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (siguiente != null) {
                            Button(
                                onClick = { viewModel.avanzar(pedido, nombreEstado(siguiente)) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Pasar a ${nombreEstado(siguiente)}")
                            }
                        }
                        if (pedido.estado == "SOLICITADO") {
                            OutlinedButton(onClick = { viewModel.cancelar(pedido) }, shape = RoundedCornerShape(10.dp)) {
                                Text("Cancelar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    // correccion de errores: volver un paso atras
                    if (anterior != null) {
                        TextButton(onClick = { viewModel.revertir(pedido, nombreEstado(anterior)) }) {
                            Text("↩ Volver a ${nombreEstado(anterior)}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PestanaCatalogo(viewModel: AdminViewModel) {
    LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
        // ---------- nuevo ingrediente ----------
        item {
            Subtitulo(if (viewModel.ingredienteEditando == null) "Nuevo ingrediente" else "Editar ingrediente")
            OutlinedTextField(
                value = viewModel.nombreIngrediente,
                onValueChange = { viewModel.onNombreIngredienteChange(it) },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.categorias.forEach { categoria ->
                    FilterChip(
                        selected = viewModel.categoriaIngrediente == categoria,
                        onClick = { viewModel.onCategoriaIngredienteChange(categoria) },
                        label = { Text(nombreCategoria(categoria)) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.guardarIngrediente() }, shape = RoundedCornerShape(12.dp)) {
                    Text(if (viewModel.ingredienteEditando == null) "Crear ingrediente" else "Guardar cambios")
                }
                if (viewModel.ingredienteEditando != null) {
                    OutlinedButton(onClick = { viewModel.cancelarEdicionIngrediente() }, shape = RoundedCornerShape(12.dp)) {
                        Text("Cancelar")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ---------- nuevo producto ----------
        item {
            Subtitulo(if (viewModel.productoEditando == null) "Nuevo producto" else "Editar producto")
            OutlinedTextField(
                value = viewModel.skuProducto,
                onValueChange = { viewModel.onSkuProductoChange(it) },
                label = { Text("SKU (ej. OS-MIX-010)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = viewModel.nombreProducto,
                onValueChange = { viewModel.onNombreProductoChange(it) },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = viewModel.precioProducto,
                    onValueChange = { viewModel.onPrecioProductoChange(it) },
                    label = { Text("Precio") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = viewModel.stockProducto,
                    onValueChange = { viewModel.onStockProductoChange(it) },
                    label = { Text("Stock") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.guardarProducto() }, shape = RoundedCornerShape(12.dp)) {
                    Text(if (viewModel.productoEditando == null) "Crear producto" else "Guardar cambios")
                }
                if (viewModel.productoEditando != null) {
                    OutlinedButton(onClick = { viewModel.cancelarEdicionProducto() }, shape = RoundedCornerShape(12.dp)) {
                        Text("Cancelar")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Subtitulo("Productos (${viewModel.productos.size})")
        }

        items(viewModel.productos) { producto ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = producto.nombre, fontSize = 15.sp)
                    Text(
                        text = "${producto.sku} · ${formatearPrecio(producto.precioUnitario)} · stock ${producto.stockSimulado}",
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { viewModel.editarProducto(producto) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = { viewModel.eliminarProducto(producto) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Dar de baja", tint = MaterialTheme.colorScheme.error)
                }
            }
            HorizontalDivider()
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Subtitulo("Ingredientes (${viewModel.ingredientes.size})")
        }

        items(viewModel.ingredientes) { ingrediente ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = ingrediente.nombre, fontSize = 15.sp)
                    Text(text = nombreCategoria(ingrediente.categoria), fontSize = 12.sp)
                }
                IconButton(onClick = { viewModel.editarIngrediente(ingrediente) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = { viewModel.eliminarIngrediente(ingrediente) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Dar de baja", tint = MaterialTheme.colorScheme.error)
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun PestanaMetricas(viewModel: AdminViewModel) {
    LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
        item {
            Subtitulo("Ingredientes más buscados")
            Text(text = "Últimos 30 días", fontSize = 12.sp)
        }
        items(viewModel.ingredientesTop) { fila ->
            FilaMetrica(fila.nombre, fila.veces)
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Subtitulo("Recetas más vistas")
            Text(text = "Últimos 30 días", fontSize = 12.sp)
        }
        items(viewModel.recetasTop) { fila ->
            FilaMetrica(fila.titulo, fila.veces)
        }
    }
}

@Composable
fun FilaMetrica(nombre: String, veces: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = nombre, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(text = if (veces == 1L) "1 vez" else "$veces veces", fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider()
}
