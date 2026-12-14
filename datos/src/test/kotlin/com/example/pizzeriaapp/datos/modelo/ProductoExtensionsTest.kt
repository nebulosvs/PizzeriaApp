package com.example.pizzeriaapp.datos.modelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de las funciones de disponibilidad de [ProductoExtensions]. */
class ProductoExtensionsTest {

    private val pepperoni = Pizza(
        nombre = "Pepperoni",
        precio = 10000.0,
        ingredientes = mapOf("Masa" to 1, "Queso" to 2, "Pepperoni" to 3)
    )

    private val cuatroQuesos = Pizza(
        nombre = "Cuatro Quesos",
        precio = 12000.0,
        ingredientes = mapOf("Masa" to 1, "Queso" to 4)
    )

    // calcularCapacidad: inventario suficiente

    @Test
    fun capacidadConInventarioSuficiente() {

        val inventario = mapOf("Masa" to 10, "Queso" to 20, "Pepperoni" to 30)

        assertEquals(10, pepperoni.calcularCapacidad(inventario))
        assertTrue(pepperoni.estaDisponible(inventario))
    }

    @Test
    fun elIngredienteMasEscasoLimitaLaCapacidad() {

        val inventario = mapOf("Masa" to 10, "Queso" to 20, "Pepperoni" to 7)

        assertEquals(2, pepperoni.calcularCapacidad(inventario))
    }

    @Test
    fun laDivisionRedondeaHaciaAbajo() {

        val inventario = mapOf("Masa" to 5, "Queso" to 11)

        assertEquals(2, cuatroQuesos.calcularCapacidad(inventario))
    }

    @Test
    fun stockJustoParaUnaUnidad() {

        val inventario = mapOf("Masa" to 1, "Queso" to 2, "Pepperoni" to 3)

        assertEquals(1, pepperoni.calcularCapacidad(inventario))
        assertTrue(pepperoni.estaDisponible(inventario))
    }

    // calcularCapacidad: inventario insuficiente

    @Test
    fun stockInsuficienteDaCapacidadCero() {

        val inventario = mapOf("Masa" to 10, "Queso" to 20, "Pepperoni" to 2)

        assertEquals(0, pepperoni.calcularCapacidad(inventario))
        assertFalse(pepperoni.estaDisponible(inventario))
    }

    @Test
    fun ingredienteAgotadoDaCapacidadCero() {

        val inventario = mapOf("Masa" to 0, "Queso" to 20, "Pepperoni" to 30)

        assertEquals(0, pepperoni.calcularCapacidad(inventario))
    }

    @Test
    fun ingredienteAusenteDelInventarioCuentaComoCero() {

        val inventario = mapOf("Masa" to 10, "Queso" to 20)

        assertEquals(0, pepperoni.calcularCapacidad(inventario))
    }

    // calcularCapacidad: inventario vacío y casos límite

    @Test
    fun inventarioVacioDaCapacidadCero() {

        assertEquals(0, pepperoni.calcularCapacidad(emptyMap()))
        assertFalse(pepperoni.estaDisponible(emptyMap()))
    }

    @Test
    fun productoSinIngredientesDaCapacidadCero() {

        val producto = Producto(nombre = "Bebida", precio = 1500.0, categoria = "Bebida")

        assertEquals(0, producto.calcularCapacidad(mapOf("Masa" to 10)))
    }

    @Test
    fun stockNegativoSeTrataComoCero() {

        val inventario = mapOf("Masa" to -5, "Queso" to 20, "Pepperoni" to 30)

        assertEquals(0, pepperoni.calcularCapacidad(inventario))
    }

    @Test
    fun ingredientesExtraNoAfectanLaCapacidad() {

        val inventario = mapOf("Masa" to 3, "Queso" to 20, "Pepperoni" to 30, "Jamón" to 0)

        assertEquals(3, pepperoni.calcularCapacidad(inventario))
    }

    @Test
    fun stockMuyGrandeNoDesborda() {

        val inventario = mapOf("Masa" to Int.MAX_VALUE, "Queso" to Int.MAX_VALUE)

        assertEquals(Int.MAX_VALUE / 4, cuatroQuesos.calcularCapacidad(inventario))
    }

    @Test
    fun laCapacidadCoincideConLaVerificacionDeStock() {

        val inventario = mapOf("Masa" to 4, "Queso" to 9, "Pepperoni" to 12)
        val capacidad = pepperoni.calcularCapacidad(inventario)

        val alcanzaParaCapacidad = calcularIngredientesFaltantes(
            calcularIngredientesRequeridos(listOf(pepperoni), listOf(capacidad)),
            inventario
        ).isEmpty()

        val alcanzaParaUnaMas = calcularIngredientesFaltantes(
            calcularIngredientesRequeridos(listOf(pepperoni), listOf(capacidad + 1)),
            inventario
        ).isEmpty()

        assertTrue(alcanzaParaCapacidad)
        assertFalse(alcanzaParaUnaMas)
    }

    // Ingredientes requeridos y faltantes

    @Test
    fun sumaLosIngredientesDeVariosProductos() {

        val requeridos = calcularIngredientesRequeridos(
            listOf(pepperoni, cuatroQuesos),
            listOf(2, 1)
        )

        assertEquals(mapOf("Masa" to 3, "Queso" to 8, "Pepperoni" to 6), requeridos)
    }

    @Test
    fun listasDeDistintoTamanoSonInvalidas() {

        assertThrows(IllegalArgumentException::class.java) {
            calcularIngredientesRequeridos(listOf(pepperoni), listOf(1, 2))
        }
    }

    @Test
    fun totalQueDesbordaLanzaError() {

        assertThrows(ArithmeticException::class.java) {
            calcularIngredientesRequeridos(listOf(cuatroQuesos), listOf(Int.MAX_VALUE))
        }
    }

    @Test
    fun calculaLoQueFaltaDeCadaIngrediente() {

        val faltantes = calcularIngredientesFaltantes(
            requeridos = mapOf("Masa" to 3, "Queso" to 8, "Pepperoni" to 6),
            inventario = mapOf("Masa" to 5, "Queso" to 2)
        )

        assertEquals(mapOf("Queso" to 6, "Pepperoni" to 6), faltantes)
    }

    @Test
    fun sinFaltantesCuandoElStockAlcanza() {

        val faltantes = calcularIngredientesFaltantes(
            requeridos = mapOf("Masa" to 3),
            inventario = mapOf("Masa" to 3)
        )

        assertTrue(faltantes.isEmpty())
    }
}
