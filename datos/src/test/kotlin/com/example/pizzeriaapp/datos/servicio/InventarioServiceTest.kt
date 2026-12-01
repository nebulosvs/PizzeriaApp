package com.example.pizzeriaapp.datos.servicio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.Comuna
import org.junit.Assert.*
import org.junit.Test

class InventarioServiceTest {

    private val stockInicial = mapOf(
        "Masa" to 30,
        "Queso" to 60,
        "Pepperoni" to 40,
        "Jamón" to 30,
        "Champiñones" to 25
    )

    private val servicio = InventarioService(stockInicial)

    private val cliente = Cliente(
        nombre = "Pedro González",
        contacto = "912345678",
        direccion = "Santiago Centro",
        correo = "pedro@gmail.com",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private val pepperoni = Pizza(
        nombre = "Pepperoni",
        precio = 10000.0,
        ingredientes = mapOf(
            "Masa" to 1,
            "Queso" to 2,
            "Pepperoni" to 3
        )
    )

    private val cuatroQuesos = Pizza(
        nombre = "Cuatro Quesos",
        precio = 12000.0,
        ingredientes = mapOf(
            "Masa" to 1,
            "Queso" to 4
        )
    )

    private fun crearPedido(cantidad: Int = 2): Pedido {
        return Pedido(
            cliente = cliente,
            productos = listOf(pepperoni),
            cantidades = listOf(cantidad)
        )
    }

    @Test
    fun obtenerInventarioInicial() {
        assertEquals(
            stockInicial,
            servicio.obtenerInventario()
        )
    }

    @Test
    fun obtenerStockExistente() {
        assertEquals(30, servicio.obtenerStock("Masa"))
        assertEquals(60, servicio.obtenerStock("Queso"))
    }

    @Test
    fun obtenerStockInexistente() {
        assertEquals(0, servicio.obtenerStock("Tomate"))
    }

    @Test
    fun calcularIngredientesRequeridos() {
        val pedido = crearPedido(3)

        val requeridos =
            servicio.calcularIngredientesRequeridos(
                pedido.productos,
                pedido.cantidades
            )

        assertEquals(
            mapOf(
                "Masa" to 3,
                "Queso" to 6,
                "Pepperoni" to 9
            ),
            requeridos
        )
    }

    @Test
    fun acumularIngredientesDeDistintosProductos() {
        val pedido = Pedido(
            cliente = cliente,
            productos = listOf(pepperoni, cuatroQuesos),
            cantidades = listOf(2, 3)
        )

        val requeridos =
            servicio.calcularIngredientesRequeridos(
                pedido.productos,
                pedido.cantidades
            )

        assertEquals(5, requeridos["Masa"])
        assertEquals(16, requeridos["Queso"])
        assertEquals(6, requeridos["Pepperoni"])
    }

    @Test
    fun verificarStockSuficiente() {
        assertTrue(
            servicio.verificarStock(crearPedido(2))
        )
    }

    @Test
    fun verificarStockInsuficiente() {
        assertFalse(
            servicio.verificarStock(crearPedido(100))
        )
    }

    @Test
    fun identificarIngredientesFaltantes() {
        val pedido = crearPedido(15)

        val faltantes =
            servicio.obtenerIngredientesFaltantes(pedido)

        assertEquals(
            mapOf("Pepperoni" to 5),
            faltantes
        )
    }

    @Test
    fun descontarIngredientesCorrectamente() {
        val pedido = crearPedido(3)

        assertTrue(
            servicio.descontarIngredientes(pedido)
        )

        assertEquals(27, servicio.obtenerStock("Masa"))
        assertEquals(54, servicio.obtenerStock("Queso"))
        assertEquals(31, servicio.obtenerStock("Pepperoni"))
    }

    @Test
    fun rechazoNoModificaInventario() {
        val pedido = crearPedido(100)

        assertFalse(
            servicio.descontarIngredientes(pedido)
        )

        assertEquals(
            stockInicial,
            servicio.obtenerInventario()
        )
    }

    @Test
    fun devolverIngredientesDePedidoCancelado() {
        val pedido = crearPedido(3)

        assertTrue(
            servicio.descontarIngredientes(pedido)
        )

        pedido.cambiarEstado("Cancelado")

        servicio.devolverIngredientes(pedido)

        assertEquals(
            stockInicial,
            servicio.obtenerInventario()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarDevolucionDePedidoNoCancelado() {
        val pedido = crearPedido()

        servicio.devolverIngredientes(pedido)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarDescuentoDePedidoCancelado() {
        val pedido = crearPedido()

        pedido.cambiarEstado("Cancelado")

        servicio.descontarIngredientes(pedido)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarInventarioInicialNegativo() {
        InventarioService(
            mapOf("Masa" to -1)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCantidadSuperiorAlMaximo() {
        servicio.calcularIngredientesRequeridos(
            productos = listOf(pepperoni),
            cantidades = listOf(101)
        )
    }
}
