package com.example.oursour.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.oursour.viewmodel.LineaReceta
import com.example.oursour.viewmodel.RecetasAdminViewModel

// Pestaña "Recetas" del panel de administrador (RF-15)
@Composable
fun PestanaRecetas(viewModel: RecetasAdminViewModel = viewModel()) {
    // al abrir la pestaña se recarga, para ver los ingredientes y productos recien creados
    LaunchedEffect(Unit) {
        viewModel.cargar()
    }

    val recetaPorEliminar = viewModel.recetaPorEliminar
    if (recetaPorEliminar != null) {
        AlertDialog(
            onDismissRequest = { viewModel.descartarBaja() },
            title = { Text("Confirmar") },
            text = { Text("¿Dar de baja la receta ${recetaPorEliminar.titulo}?") },
            confirmButton = {
                Button(onClick = { viewModel.confirmarBaja() }, shape = RoundedCornerShape(10.dp)) {
                    Text("Sí, confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.descartarBaja() }) {
                    Text("No")
                }
            }
        )
    }

    if (viewModel.mensaje.isNotEmpty()) {
        Text(
            text = viewModel.mensaje,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }

    if (viewModel.formularioAbierto) {
        FormularioReceta(viewModel)
    } else {
        ListaRecetas(viewModel)
    }
}

@Composable
private fun ListaRecetas(viewModel: RecetasAdminViewModel) {
    LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
        item {
            Button(onClick = { viewModel.nuevaReceta() }, shape = RoundedCornerShape(12.dp)) {
                Text("Nueva receta")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Subtitulo("Recetas (${viewModel.recetas.size})")
        }
        items(viewModel.recetas) { receta ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = receta.titulo, fontSize = 15.sp)
                    Text(text = if (receta.conAlcohol) "Con alcohol" else "Sin alcohol", fontSize = 12.sp)
                }
                IconButton(onClick = { viewModel.editarReceta(receta) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = { viewModel.pedirBaja(receta) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Dar de baja", tint = MaterialTheme.colorScheme.error)
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun FormularioReceta(viewModel: RecetasAdminViewModel) {
    LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
        item {
            Subtitulo(if (viewModel.recetaEditandoId == null) "Nueva receta" else "Editar receta")
            OutlinedTextField(
                value = viewModel.titulo,
                onValueChange = { viewModel.onTituloChange(it) },
                label = { Text("Título") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = viewModel.descripcion,
                onValueChange = { viewModel.onDescripcionChange(it) },
                label = { Text("Descripción (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = viewModel.preparacion,
                onValueChange = { viewModel.onPreparacionChange(it) },
                label = { Text("Preparación") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = viewModel.conAlcohol,
                    onCheckedChange = { viewModel.onConAlcoholChange(it) }
                )
                Text("Lleva alcohol")
            }
            SelectorProducto(viewModel)
            Spacer(modifier = Modifier.height(8.dp))
            Subtitulo("Ingredientes (${viewModel.lineas.size})")
        }

        items(viewModel.lineas) { linea ->
            FilaIngredienteReceta(linea, viewModel)
        }

        item {
            SelectorIngrediente(viewModel)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.guardar() }, shape = RoundedCornerShape(12.dp)) {
                    Text(if (viewModel.recetaEditandoId == null) "Crear receta" else "Guardar cambios")
                }
                OutlinedButton(onClick = { viewModel.cerrarFormulario() }, shape = RoundedCornerShape(12.dp)) {
                    Text("Cancelar")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// Producto Our Sour que protagoniza la receta (puede no tener)
@Composable
private fun SelectorProducto(viewModel: RecetasAdminViewModel) {
    var abierto by remember { mutableStateOf(false) }
    val elegido = viewModel.productos.find { it.id == viewModel.productoId }

    Column {
        Text(text = "Producto destacado", fontSize = 12.sp)
        OutlinedButton(onClick = { abierto = true }, shape = RoundedCornerShape(10.dp)) {
            Text(elegido?.nombre ?: "Ninguno")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Ninguno") },
                onClick = {
                    viewModel.onProductoChange(null)
                    abierto = false
                }
            )
            viewModel.productos.forEach { producto ->
                DropdownMenuItem(
                    text = { Text(producto.nombre) },
                    onClick = {
                        viewModel.onProductoChange(producto.id)
                        abierto = false
                    }
                )
            }
        }
    }
}

// Agrega un ingrediente a la receta, de entre los que todavia no estan
@Composable
private fun SelectorIngrediente(viewModel: RecetasAdminViewModel) {
    var abierto by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(top = 8.dp)) {
        OutlinedButton(onClick = { abierto = true }, shape = RoundedCornerShape(10.dp)) {
            Text("Agregar ingrediente")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            viewModel.ingredientesDisponibles().forEach { ingrediente ->
                DropdownMenuItem(
                    text = { Text("${ingrediente.nombre} · ${nombreCategoria(ingrediente.categoria)}") },
                    onClick = {
                        viewModel.agregarIngrediente(ingrediente)
                        abierto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun FilaIngredienteReceta(linea: LineaReceta, viewModel: RecetasAdminViewModel) {
    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = linea.nombre,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.quitarIngrediente(linea.ingredienteId) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Quitar", tint = MaterialTheme.colorScheme.error)
                }
            }
            // "al gusto" no lleva cantidad
            if (linea.unidad != "AL_GUSTO") {
                OutlinedTextField(
                    value = linea.cantidad,
                    onValueChange = { viewModel.onCantidadChange(linea.ingredienteId, it) },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.unidades.forEach { unidad ->
                    FilterChip(
                        selected = linea.unidad == unidad,
                        onClick = { viewModel.onUnidadChange(linea.ingredienteId, unidad) },
                        label = { Text(nombreUnidad(unidad)) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = linea.opcional,
                    onCheckedChange = { viewModel.onOpcionalChange(linea.ingredienteId, it) }
                )
                Text("Opcional")
            }
        }
    }
}

// Unidad de medida legible: CUCHARADITA -> "cucharadita"
private fun nombreUnidad(unidad: String): String {
    return when (unidad) {
        "AL_GUSTO" -> "al gusto"
        else -> unidad.lowercase()
    }
}
