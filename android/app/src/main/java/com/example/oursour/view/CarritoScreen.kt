package com.example.oursour.view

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.oursour.model.ItemPedido
import com.example.oursour.navigation.Routes
import com.example.oursour.viewmodel.CarritoViewModel

@Composable
fun CarritoScreen(navController: NavHostController, viewModel: CarritoViewModel = viewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Encabezado("Mi carrito", navController)

        // confirmacion de compra: se muestra como un estado de la misma pantalla
        val confirmado = viewModel.pedidoConfirmado
        if (confirmado != null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = "¡Pedido confirmado!", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                Text(text = "Pedido #${confirmado.id}", fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
                Text(text = "Total: ${formatearPrecio(confirmado.total)}", fontSize = 16.sp)
                Text(text = "Estado: ${nombreEstado(confirmado.estado)}", fontSize = 16.sp)
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        viewModel.cerrarConfirmacion()
                        navController.navigate(Routes.pedidos)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Ver mis pedidos")
                }
            }
            return@Column
        }

        TextoError(viewModel.mensajeError)
        val carrito = viewModel.carrito

        if (carrito == null) {
            if (viewModel.cargando) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        } else if (carrito.items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = "Tu carrito está vacío", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Agrega productos desde el detalle de una receta.",
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(carrito.items) { item ->
                    FilaCarrito(
                        item = item,
                        onSumar = { viewModel.sumar(item) },
                        onRestar = { viewModel.restar(item) },
                        onQuitar = { viewModel.quitar(item) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Total", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(text = formatearPrecio(carrito.total), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { viewModel.confirmar() },
                enabled = !viewModel.cargando,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Confirmar pedido", fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun FilaCarrito(item: ItemPedido, onSumar: () -> Unit, onRestar: () -> Unit, onQuitar: () -> Unit) {
    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.nombreProducto, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(text = formatearPrecio(item.precioUnitario) + " c/u", fontSize = 13.sp)
                Text(text = "Subtotal: " + formatearPrecio(item.subtotal), fontSize = 13.sp)
            }
            IconButton(onClick = onRestar) {
                Icon(Icons.Filled.Remove, contentDescription = "Restar")
            }
            Text(text = item.cantidad.toString(), fontSize = 16.sp)
            IconButton(onClick = onSumar) {
                Icon(Icons.Filled.Add, contentDescription = "Sumar")
            }
            IconButton(onClick = onQuitar) {
                Icon(Icons.Filled.Delete, contentDescription = "Quitar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
