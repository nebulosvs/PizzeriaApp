package com.example.pizzeriaapp.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de los puntos de corte que usa la interfaz adaptable.
 */
class ClaseAnchoPantallaTest {

    @Test
    fun telefonoVerticalEsCompacto() {
        assertEquals(ClaseAnchoPantalla.COMPACTA, ClaseAnchoPantalla.desde(360f))
        assertEquals(ClaseAnchoPantalla.COMPACTA, ClaseAnchoPantalla.desde(599.9f))
    }

    @Test
    fun telefonoHorizontalEsMediano() {
        assertEquals(ClaseAnchoPantalla.MEDIANA, ClaseAnchoPantalla.desde(600f))
        assertEquals(ClaseAnchoPantalla.MEDIANA, ClaseAnchoPantalla.desde(839f))
    }

    @Test
    fun tabletEsExpandida() {
        assertEquals(ClaseAnchoPantalla.EXPANDIDA, ClaseAnchoPantalla.desde(840f))
        assertEquals(ClaseAnchoPantalla.EXPANDIDA, ClaseAnchoPantalla.desde(1280f))
    }

    @Test
    fun columnasAumentanConElAncho() {
        assertEquals(1, ClaseAnchoPantalla.COMPACTA.columnasMenu)
        assertEquals(2, ClaseAnchoPantalla.MEDIANA.columnasMenu)
        assertEquals(3, ClaseAnchoPantalla.EXPANDIDA.columnasMenu)
    }

    @Test
    fun soloPantallasAnchasUsanDosPaneles() {
        assertFalse(ClaseAnchoPantalla.COMPACTA.usaDosPaneles)
        assertTrue(ClaseAnchoPantalla.MEDIANA.usaDosPaneles)
        assertTrue(ClaseAnchoPantalla.EXPANDIDA.usaDosPaneles)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaAnchoNegativo() {
        ClaseAnchoPantalla.desde(-1f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaAnchoInfinito() {
        ClaseAnchoPantalla.desde(Float.POSITIVE_INFINITY)
    }
}
