package com.example.oursour.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.oursour.model.Producto
import com.example.oursour.model.RecetaIngrediente
import com.example.oursour.navigation.Routes
import com.example.oursour.viewmodel.RecetaDetalleViewModel

@Composable
fun RecetaDetalleScreen(
    navController: NavHostController,
    recetaId: Int,
    viewModel: RecetaDetalleViewModel = viewModel()
) {
    LaunchedEffect(recetaId) {
        viewModel.cargar(recetaId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Encabezado("Receta", navController)
            }
            IconButton(onClick = { navController.navigate(Routes.carrito) }) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = "Carrito")
            }
        }

        if (viewModel.cargando) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        TextoError(viewModel.mensajeError)

        val receta = viewModel.receta
        if (receta != null) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(text = receta.titulo, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (receta.conAlcohol) "Con alcohol" else "Sin alcohol (mocktail)",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                receta.descripcion?.let {
                    Text(text = it, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                }

                if (viewModel.mensaje.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = viewModel.mensaje, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { viewModel.limpiarMensaje() }) {
                                Text("OK")
                            }
                        }
                    }
                }

                Subtitulo("Ingredientes")
                receta.ingredientes.forEach { ingrediente ->
                    FilaIngrediente(
                        ingrediente = ingrediente,
                        esFaltante = viewModel.esFaltante(ingrediente.ingredienteId, ingrediente.opcional),
                        onAgregar = { producto -> viewModel.agregarAlCarro(producto.id, producto.nombre) }
                    )
                    HorizontalDivider()
                }

                Subtitulo("Preparación")
                Text(text = receta.preparacion, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))

                receta.productoDestacado?.let { producto ->
                    Subtitulo("Producto Our Sour de esta receta")
                    FilaProducto(producto) { viewModel.agregarAlCarro(producto.id, producto.nombre) }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// Un ingrediente de la receta. Si falta en la despensa y hay un producto Our Sour que lo cubre,
// se ofrece agregarlo al carro (CU-07). Los genericos como el hielo no tienen producto.
@Composable
fun FilaIngrediente(ingrediente: RecetaIngrediente, esFaltante: Boolean, onAgregar: (Producto) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = (if (esFaltante) "✗ " else "✓ ") + ingrediente.nombre,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (esFaltante) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Text(text = cantidadTexto(ingrediente), fontSize = 14.sp)
        }
        if (ingrediente.opcional) {
            Text(text = "Opcional", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
        }
        val producto = ingrediente.producto
        if (esFaltante && producto != null) {
            FilaProducto(producto) { onAgregar(producto) }
        }
    }
}

// Producto con precio y boton de agregar al carro
@Composable
fun FilaProducto(producto: Producto, onAgregar: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = producto.nombre, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = formatearPrecio(producto.precioUnitario), fontSize = 14.sp)
                if (producto.stockSimulado == 0) {
                    Text(text = "Sin stock", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
            Button(
                onClick = onAgregar,
                enabled = producto.stockSimulado > 0,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Agregar")
            }
        }
    }
}

fun cantidadTexto(ingrediente: RecetaIngrediente): String {
    if (ingrediente.unidad == "AL_GUSTO") return "Al gusto"
    val cantidad = if (ingrediente.cantidad % 1.0 == 0.0) {
        ingrediente.cantidad.toInt().toString()
    } else {
        ingrediente.cantidad.toString()
    }
    val unidad = when (ingrediente.unidad) {
        "ML" -> "ml"
        "OZ" -> "oz"
        "GR" -> "g"
        "UNIDAD" -> "unid."
        "CUCHARADA" -> "cda."
        "CUCHARADITA" -> "cdta."
        "HOJA" -> "hojas"
        "GOTA" -> "gotas"
        else -> ingrediente.unidad
    }
    return "$cantidad $unidad"
}
