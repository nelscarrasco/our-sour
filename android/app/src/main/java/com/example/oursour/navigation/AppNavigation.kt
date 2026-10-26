package com.example.oursour.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.oursour.view.AdminScreen
import com.example.oursour.view.CarritoScreen
import com.example.oursour.view.DespensaScreen
import com.example.oursour.view.EscanerQrScreen
import com.example.oursour.view.LoginScreen
import com.example.oursour.view.PedidosScreen
import com.example.oursour.view.RecetaDetalleScreen
import com.example.oursour.view.RegistroScreen
import com.example.oursour.view.ResultadosScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.login) {
        composable(Routes.login) {
            LoginScreen(navController)
        }
        composable(Routes.registro) {
            RegistroScreen(navController)
        }
        composable(Routes.despensa) {
            DespensaScreen(navController)
        }
        composable(Routes.resultados) {
            ResultadosScreen(navController)
        }
        composable(Routes.detalle + "/{recetaId}") { backStackEntry ->
            val recetaId = backStackEntry.arguments?.getString("recetaId")?.toIntOrNull() ?: 0
            RecetaDetalleScreen(navController, recetaId)
        }
        composable(Routes.carrito) {
            CarritoScreen(navController)
        }
        composable(Routes.pedidos) {
            PedidosScreen(navController)
        }
        composable(Routes.admin) {
            AdminScreen(navController)
        }
        composable(Routes.escaner) {
            EscanerQrScreen(navController)
        }
    }
}
