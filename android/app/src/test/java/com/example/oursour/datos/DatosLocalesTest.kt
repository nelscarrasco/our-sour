package com.example.oursour.datos

import com.example.oursour.model.AgregarItemRequest
import com.example.oursour.model.CambiarEstadoRequest
import com.example.oursour.model.LoginRequest
import com.example.oursour.model.MatchRequest
import com.example.oursour.model.RegistroRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

// Prueba los datos locales sin emulador: corre en el PC con ./gradlew testDebugUnitTest
class DatosLocalesTest {

    private val api = DatosLocales

    private fun token(email: String, password: String): String = runBlocking {
        "Bearer " + api.login(LoginRequest(email, password)).token
    }

    @Test
    fun loginCorrectoEIncorrecto() = runBlocking {
        val sesion = api.login(LoginRequest("valentina@demo.cl", "Demo123!"))
        assertEquals("Valentina Rojas", sesion.nombre)
        assertTrue(sesion.roles.contains("ROLE_USER"))
        try {
            api.login(LoginRequest("valentina@demo.cl", "mala"))
            fail("debia rechazar la clave")
        } catch (e: ErrorApp) {
            assertEquals("Correo o contraseña incorrectos.", e.message)
        }
    }

    @Test
    fun registroCreaConsumidorYNoRepiteCorreo() = runBlocking {
        val nuevo = api.registro(RegistroRequest("nueva@demo.cl", "Clave1234", "Nueva"))
        assertTrue(nuevo.roles.contains("ROLE_USER"))
        try {
            api.registro(RegistroRequest("nueva@demo.cl", "Clave1234", "Otra"))
            fail("debia rechazar el correo repetido")
        } catch (e: ErrorApp) {
            assertTrue(e.message!!.contains("Ya existe"))
        }
    }

    @Test
    fun matchConDespensaDeMojito() = runBlocking {
        val t = token("valentina@demo.cl", "Demo123!")
        // jugo de lima, menta, azucar, agua con gas, hielo
        val r = api.match(t, MatchRequest(listOf(14, 30, 25, 27, 29), true, 2))
        assertTrue(r.preparables.any { it.receta.titulo == "Mojito sin Alcohol" })
        val tradicional = r.casiPreparables.first { it.receta.titulo == "Mojito Tradicional" }
        assertEquals(listOf("Ron blanco"), tradicional.faltantes.map { it.nombre })
        assertEquals(0.83, tradicional.cobertura, 0.001)
    }

    @Test
    fun elHieloSoloNoHaceCoincidirRecetas() = runBlocking {
        val t = token("valentina@demo.cl", "Demo123!")
        val soloHielo = api.match(t, MatchRequest(listOf(29), true, 2))
        assertTrue(soloHielo.sugerenciasDeInicio)
        val vodka = api.match(t, MatchRequest(listOf(4), true, 2))
        assertEquals(listOf("Cosmopolitan"), vodka.otrasConTusIngredientes.map { it.receta.titulo })
        val whisky = api.match(t, MatchRequest(listOf(7), true, 2))
        assertTrue(whisky.preparables.isEmpty() && whisky.casiPreparables.isEmpty() && whisky.otrasConTusIngredientes.isEmpty())
    }

    @Test
    fun detalleMarcaProductoQueCubreElFaltante() = runBlocking {
        val t = token("valentina@demo.cl", "Demo123!")
        val receta = api.receta(t, 2)
        assertEquals("Mojito Tradicional", receta.titulo)
        assertEquals("Mix Mojito 500 ml", receta.productoDestacado?.nombre)
        assertEquals(6, receta.ingredientes.size)
    }

    @Test
    fun carritoConfirmarYCancelar() = runBlocking {
        val t = token("matias@demo.cl", "Demo123!")
        api.agregarAlCarrito(t, AgregarItemRequest(4, 1))
        val carrito = api.agregarAlCarrito(t, AgregarItemRequest(4, 1))
        assertEquals(1, carrito.items.size)
        assertEquals(2, carrito.items[0].cantidad)
        assertEquals(9980.0, carrito.total, 0.01)
        try {
            api.agregarAlCarrito(t, AgregarItemRequest(12, 1))
            fail("el producto 12 no tiene stock")
        } catch (e: ErrorApp) {
            assertTrue(e.message!!.contains("stock"))
        }
        val confirmado = api.confirmarCarrito(t)
        assertEquals("SOLICITADO", confirmado.estado)
        assertTrue(api.carrito(t).items.isEmpty())
        assertTrue(api.pedidos(t).contenido.any { it.id == confirmado.id })
        assertEquals("CANCELADO", api.cancelarPedido(t, confirmado.id).estado)
    }

    @Test
    fun adminAvanzaYRevierteEstados() = runBlocking {
        val admin = token("admin@oursour.cl", "Admin123!")
        val pedido = api.pedidosAdmin(admin).contenido.first { it.estado == "SOLICITADO" }
        assertEquals("EN_PREPARACION", api.cambiarEstado(admin, pedido.id, CambiarEstadoRequest("EN_PREPARACION")).estado)
        assertEquals("SOLICITADO", api.cambiarEstado(admin, pedido.id, CambiarEstadoRequest("SOLICITADO")).estado)
        try {
            api.cambiarEstado(admin, pedido.id, CambiarEstadoRequest("COMPLETADO"))
            fail("no se puede saltar de SOLICITADO a COMPLETADO")
        } catch (e: ErrorApp) {
            assertTrue(e.message!!.contains("No se puede"))
        }
        assertFalse(api.ingredientesTop(admin).isEmpty())
    }

    @Test
    fun consumidorNoUsaFuncionesDeAdmin() = runBlocking {
        val t = token("valentina@demo.cl", "Demo123!")
        try {
            api.pedidosAdmin(t)
            fail("un consumidor no ve los pedidos de todos")
        } catch (e: ErrorApp) {
            assertTrue(e.message!!.contains("permisos"))
        }
    }
}
