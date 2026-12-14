package com.example.pizzeriaapp.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas de los enlaces de confirmación usados por el intent filter
 * (deep link) de la aplicación.
 */
class EnlacesPedidoTest {

    @Test
    fun creaEnlaceConEsquemaPropio() {
        assertEquals(
            "pizzeriaapp://pedido/7",
            EnlacesPedido.crearEnlace(7)
        )
    }

    @Test
    fun creaEnlaceWeb() {
        assertEquals(
            "https://pizzeria.example.com/pedido/7",
            EnlacesPedido.crearEnlaceWeb(7)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaIdentificadorNoPositivo() {
        EnlacesPedido.crearEnlace(0)
    }

    @Test
    fun extraeIdDesdeEsquemaPropio() {
        assertEquals(
            12,
            EnlacesPedido.extraerIdPedido("pizzeriaapp://pedido/12")
        )
    }

    @Test
    fun extraeIdDesdeEnlaceWeb() {
        assertEquals(
            3,
            EnlacesPedido.extraerIdPedido("https://pizzeria.example.com/pedido/3")
        )
    }

    @Test
    fun ignoraMayusculasEnEsquemaYHost() {
        assertEquals(
            5,
            EnlacesPedido.extraerIdPedido("PizzeriaApp://PEDIDO/5")
        )
    }

    @Test
    fun enlaceCreadoSePuedeInterpretar() {
        val enlace = EnlacesPedido.crearEnlace(42)
        assertEquals(42, EnlacesPedido.extraerIdPedido(enlace))
        assertEquals(42, EnlacesPedido.extraerIdPedido(EnlacesPedido.crearEnlaceWeb(42)))
    }

    @Test
    fun rechazaEnlacesAjenosOIncompletos() {
        assertNull(EnlacesPedido.extraerIdPedido(null))
        assertNull(EnlacesPedido.extraerIdPedido(""))
        assertNull(EnlacesPedido.extraerIdPedido("pizzeriaapp://pedido/"))
        assertNull(EnlacesPedido.extraerIdPedido("pizzeriaapp://pedido/abc"))
        assertNull(EnlacesPedido.extraerIdPedido("pizzeriaapp://pedido/-4"))
        assertNull(EnlacesPedido.extraerIdPedido("pizzeriaapp://cliente/4"))
        assertNull(EnlacesPedido.extraerIdPedido("https://otro-sitio.com/pedido/4"))
        assertNull(EnlacesPedido.extraerIdPedido("https://pizzeria.example.com/carta/4"))
        assertNull(EnlacesPedido.extraerIdPedido("no es un enlace"))
    }

    @Test
    fun extraeIdDesdePartesDelUri() {
        assertEquals(
            9,
            EnlacesPedido.extraerIdPedido("pizzeriaapp", "pedido", listOf("9"))
        )
        assertEquals(
            9,
            EnlacesPedido.extraerIdPedido("https", "pizzeria.example.com", listOf("pedido", "9"))
        )
        assertNull(
            EnlacesPedido.extraerIdPedido("https", "pizzeria.example.com", listOf("9"))
        )
    }
}
