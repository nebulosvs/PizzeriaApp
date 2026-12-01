package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.datos.anotaciones.Promocionable
import org.junit.Assert.*
import org.junit.Test

class ProductoTest {

    private fun crearProducto(
        nombre: String = "Pepperoni",
        precio: Double = 10000.0,
        categoria: String = "Pizza",
        ingredientes: Map<String, Int> = mapOf(
            "Masa" to 1,
            "Queso" to 2,
            "Pepperoni" to 3
        )
    ): Producto {
        return Producto(
            nombre = nombre,
            precio = precio,
            categoria = categoria,
            ingredientes = ingredientes
        )
    }

    @Test
    fun normalizacionNombreYCategoria() {
        val producto = crearProducto(
            nombre = " Cuatro   Quesos ",
            categoria = " Pizza "
        )

        assertEquals("Cuatro Quesos", producto.nombre)
        assertEquals("Pizza", producto.categoria)
    }

    @Test
    fun igualdadSinDistinguirMayusculas() {
        val producto1 = crearProducto()
        val producto2 = crearProducto(
            nombre = "pepperoni"
        )

        assertEquals(producto1, producto2)
    }

    @Test
    fun igualdadIgnorandoEspacios() {
        val producto1 = crearProducto(
            nombre = "Cuatro Quesos"
        )

        val producto2 = crearProducto(
            nombre = " cuatro   quesos "
        )

        assertEquals(producto1, producto2)
    }

    @Test
    fun igualdadConCategoriasNormalizadas() {
        val producto1 = crearProducto()
        val producto2 = crearProducto(
            categoria = " PIZZA "
        )

        assertEquals(producto1, producto2)
    }

    @Test
    fun productosConNombresDiferentes() {
        val producto1 = crearProducto()
        val producto2 = crearProducto(
            nombre = "Margarita"
        )

        assertNotEquals(producto1, producto2)
    }

    @Test
    fun productosConCategoriasDiferentes() {
        val producto1 = crearProducto()
        val producto2 = crearProducto(
            categoria = "Combo"
        )

        assertNotEquals(producto1, producto2)
    }

    @Test
    fun igualdadIndependienteDelPrecio() {
        val producto1 = crearProducto(precio = 10000.0)
        val producto2 = crearProducto(precio = 12000.0)

        assertEquals(producto1, producto2)
    }

    @Test
    fun hashCodeCoherenteConIgualdad() {
        val producto1 = crearProducto()

        val producto2 = crearProducto(
            nombre = " PEPPERONI ",
            categoria = " pizza "
        )

        assertEquals(producto1, producto2)
        assertEquals(producto1.hashCode(), producto2.hashCode())
    }

    @Test
    fun prevenirProductosDuplicados() {
        val productos = setOf(
            crearProducto(),
            crearProducto(nombre = "pepperoni"),
            crearProducto(nombre = " PEPPERONI "),
            crearProducto(categoria = " PIZZA ")
        )

        assertEquals(1, productos.size)
    }

    @Test
    fun pizzaTieneAnotacionPromocionable() {
        val pizza = Pizza(
            nombre = "Pepperoni",
            precio = 10000.0,
            ingredientes = mapOf("Masa" to 1)
        )

        val anotacion = pizza.javaClass.getAnnotation(
            Promocionable::class.java
        )

        assertNotNull(anotacion)
        assertEquals(15, anotacion.porcentaje)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarPrecioNegativo() {
        crearProducto(precio = -1000.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarPrecioNoFinito() {
        crearProducto(precio = Double.NaN)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarNombreVacio() {
        crearProducto(nombre = "   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCategoriaVacia() {
        crearProducto(categoria = "   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarIngredientesInvalidos() {
        crearProducto(
            ingredientes = mapOf("Masa" to 0)
        )
    }
}
