package com.example.pizzeriaapp.datos.exportacion

import org.junit.Assert.assertEquals
import org.junit.Test

class NombreAbreviadoTest {

    @Test
    fun dejaElNombreYLaInicialDelApellido() {

        assertEquals("Ana P.", ExportadorPedidos.nombreAbreviado("Ana Pérez"))
        assertEquals("Ana M.", ExportadorPedidos.nombreAbreviado("  Ana   maría Pérez "))
        assertEquals("Luis", ExportadorPedidos.nombreAbreviado("Luis"))
        assertEquals("", ExportadorPedidos.nombreAbreviado("   "))
    }
}
