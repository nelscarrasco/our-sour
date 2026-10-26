package com.example.oursour.view

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.oursour.model.RecetaMatch
import com.example.oursour.navigation.Routes
import com.example.oursour.viewmodel.ResultadosViewModel

@Composable
fun ResultadosScreen(navController: NavHostController, viewModel: ResultadosViewModel = viewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Encabezado("Recetas para ti", navController)

        // la pantalla cambia segun uno de los cuatro estados del ViewModel
        when (viewModel.estado) {
            "CARGANDO" -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Text("Buscando recetas...", modifier = Modifier.padding(top = 12.dp))
                }
            }
            "ERROR" -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TextoError(viewModel.mensajeError)
                    Button(onClick = { viewModel.buscar() }, shape = RoundedCornerShape(12.dp)) {
                        Text("Reintentar")
                    }
                }
            }
            "VACIO" -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Aún no tenemos recetas con tus ingredientes",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Prueba agregando otros ingredientes a tu despensa.",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                    Button(onClick = { navController.popBackStack() }, shape = RoundedCornerShape(12.dp)) {
                        Text("Volver a la despensa")
                    }
                }
            }
            else -> {
                val resultado = viewModel.resultado
                if (resultado != null) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (resultado.sugerenciasDeInicio) {
                            item {
                                Text(
                                    text = "Tu despensa está vacía. Estas recetas son fáciles para empezar:",
                                    fontSize = 14.sp
                                )
                            }
                        }
                        if (resultado.preparables.isNotEmpty()) {
                            item { Subtitulo(if (resultado.sugerenciasDeInicio) "Para empezar" else "Puedes prepararlas ya") }
                            items(resultado.preparables) { receta ->
                                TarjetaReceta(receta) { navController.navigate(Routes.detalle + "/" + receta.receta.id) }
                            }
                        }
                        if (resultado.casiPreparables.isNotEmpty()) {
                            item { Subtitulo("Te falta poco") }
                            items(resultado.casiPreparables) { receta ->
                                TarjetaReceta(receta) { navController.navigate(Routes.detalle + "/" + receta.receta.id) }
                            }
                        }
                        if (resultado.otrasConTusIngredientes.isNotEmpty()) {
                            item {
                                Subtitulo("Otras recetas con tus ingredientes")
                                Text(text = "Te faltan más cosas, pero usan lo que tienes.", fontSize = 13.sp)
                            }
                            items(resultado.otrasConTusIngredientes) { receta ->
                                TarjetaReceta(receta) { navController.navigate(Routes.detalle + "/" + receta.receta.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Subtitulo(texto: String) {
    Text(
        text = texto,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

// Tarjeta de receta del resultado del match
@Composable
fun TarjetaReceta(receta: RecetaMatch, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = receta.receta.titulo,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (receta.receta.conAlcohol) "Con alcohol" else "Sin alcohol",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            receta.receta.descripcion?.let {
                Text(text = it, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { receta.cobertura.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Tienes el ${(receta.cobertura * 100).toInt()}% de los ingredientes",
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (receta.faltantes.isNotEmpty()) {
                Text(
                    text = "Te falta: " + receta.faltantes.joinToString(", ") { it.nombre },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
