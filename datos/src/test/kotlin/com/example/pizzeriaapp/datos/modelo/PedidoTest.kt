package com.example.pizzeriaapp.datos.modelo

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PedidoTest {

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

    private val fecha = LocalDate.of(2026, 11, 15)

    private fun crearPedido(
        cantidad: Int = 2,
        id: Int? = null,
        clientePedido: Cliente = cliente,
        producto: Producto = pepperoni,
        estado: String = "En preparación"
    ): Pedido {
        return Pedido(
            idPedido = id,
            cliente = clientePedido,
            productos = listOf(producto),
            cantidades = listOf(cantidad),
            estado = estado,
            fechaPedido = fecha
        )
    }

    @Test
    fun aceptarCantidadMinima() {
        val pedido = crearPedido(cantidad = 1)

        assertEquals(listOf(1), pedido.cantidades)
    }

    @Test
    fun aceptarCantidadMaxima() {
        val pedido = crearPedido(cantidad = 100)

        assertEquals(listOf(100), pedido.cantidades)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCantidadCero() {
        crearPedido(cantidad = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCantidadNegativa() {
        crearPedido(cantidad = -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCantidadSuperiorAlMaximo() {
        crearPedido(cantidad = 101)
    }

    @Test
    fun agruparProductosRepetidosAlCrearPedido() {
        val pedido = Pedido(
            cliente = cliente,
            productos = listOf(pepperoni, pepperoni),
            cantidades = listOf(2, 3)
        )

        assertEquals(1, pedido.productos.size)
        assertEquals(listOf(5), pedido.cantidades)
        assertEquals(50000.0, pedido.calcularSubtotal(), 0.01)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCantidadAcumuladaSuperiorAlMaximo() {
        Pedido(
            cliente = cliente,
            productos = listOf(pepperoni, pepperoni),
            cantidades = listOf(60, 50)
        )
    }

    @Test
    fun combinarProductosDiferentes() {
        val pedidoA = crearPedido(cantidad = 2)

        val pedidoB = crearPedido(
            cantidad = 1,
            producto = cuatroQuesos
        )

        val combinado = pedidoA + pedidoB

        assertEquals(2, combinado.productos.size)
        assertEquals(listOf(2, 1), combinado.cantidades)
        assertEquals(32000.0, combinado.calcularSubtotal(), 0.01)
        assertEquals(38080.0, combinado.calcularTotal(), 0.01)
    }

    @Test
    fun combinarProductosRepetidos() {
        val pedidoA = crearPedido(cantidad = 2)
        val pedidoB = crearPedido(cantidad = 3)

        val combinado = pedidoA + pedidoB

        assertEquals(1, combinado.productos.size)
        assertEquals(listOf(5), combinado.cantidades)
        assertEquals(50000.0, combinado.calcularSubtotal(), 0.01)
        assertEquals(53550.0, combinado.calcularTotal(), 0.01)
    }

    @Test
    fun combinarProductosConNombresEquivalentes() {
        val productoEquivalente = Pizza(
            nombre = " PEPPERONI ",
            precio = 10000.0,
            ingredientes = pepperoni.ingredientes
        )

        val pedidoA = crearPedido(cantidad = 2)

        val pedidoB = crearPedido(
            cantidad = 3,
            producto = productoEquivalente
        )

        val combinado = pedidoA + pedidoB

        assertEquals(1, combinado.productos.size)
        assertEquals(listOf(5), combinado.cantidades)
    }

    @Test
    fun combinarHastaCantidadMaxima() {
        val pedidoA = crearPedido(cantidad = 60)
        val pedidoB = crearPedido(cantidad = 40)

        val combinado = pedidoA + pedidoB

        assertEquals(listOf(100), combinado.cantidades)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionSuperiorAlMaximo() {
        val pedidoA = crearPedido(cantidad = 60)
        val pedidoB = crearPedido(cantidad = 50)

        pedidoA + pedidoB
    }

    @Test
    fun limiteAplicadoPorProducto() {
        val pedidoA = crearPedido(cantidad = 100)

        val pedidoB = crearPedido(
            cantidad = 100,
            producto = cuatroQuesos
        )

        val combinado = pedidoA + pedidoB

        assertEquals(listOf(100, 100), combinado.cantidades)
    }

    @Test
    fun pedidoCombinadoSinIdentificador() {
        val pedidoA = crearPedido(id = 1)
        val pedidoB = crearPedido(id = 2)

        val combinado = pedidoA + pedidoB

        assertNull(combinado.idPedido)
        assertEquals(1, pedidoA.idPedido)
        assertEquals(2, pedidoB.idPedido)
    }

    @Test
    fun asignarIdentificadorAlPedidoCombinado() {
        val pedidoA = crearPedido(id = 1)
        val pedidoB = crearPedido(id = 2)

        val combinado = pedidoA + pedidoB
        val registrado = combinado.asignarIdentificador(3)

        assertEquals(3, registrado.idPedido)
        assertNull(combinado.idPedido)

        assertEquals(
            combinado.calcularTotal(),
            registrado.calcularTotal(),
            0.01
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarReasignacionDeIdentificador() {
        val pedido = crearPedido(id = 1)

        pedido.asignarIdentificador(2)
    }

    @Test
    fun combinacionNoModificaPedidosOriginales() {
        val pedidoA = crearPedido(cantidad = 2)
        val pedidoB = crearPedido(cantidad = 3)

        val combinado = pedidoA + pedidoB

        assertEquals(listOf(2), pedidoA.cantidades)
        assertEquals(listOf(3), pedidoB.cantidades)
        assertEquals(listOf(5), combinado.cantidades)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionDeClientesDiferentes() {
        val otroCliente = Cliente(
            nombre = "Juan Pérez",
            contacto = "987654321",
            direccion = "Providencia",
            correo = "juan@gmail.com",
            comuna = Comuna.PROVIDENCIA
        )

        val pedidoA = crearPedido()

        val pedidoB = crearPedido(
            clientePedido = otroCliente
        )

        pedidoA + pedidoB
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionConConflictoDeCliente() {
        val clienteConflictivo = Cliente(
            nombre = "Juan Pérez",
            contacto = cliente.contacto,
            direccion = cliente.direccion,
            correo = cliente.correo,
            comuna = cliente.comuna
        )

        val pedidoA = crearPedido()

        val pedidoB = crearPedido(
            clientePedido = clienteConflictivo
        )

        pedidoA + pedidoB
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarProductosEquivalentesConPreciosDistintos() {
        val productoConflictivo = Pizza(
            nombre = "pepperoni",
            precio = 15000.0,
            ingredientes = pepperoni.ingredientes
        )

        val pedidoA = crearPedido()

        val pedidoB = crearPedido(
            producto = productoConflictivo
        )

        pedidoA + pedidoB
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionDePedidosEntregados() {
        val pedidoA = crearPedido()

        val pedidoB = crearPedido(
            estado = "Entregado"
        )

        pedidoA + pedidoB
    }

    @Test
    fun calcularDescuentoPorCantidad() {
        val pedido = crearPedido(cantidad = 5)

        assertEquals(5000.0, pedido.calcularDescuento(), 0.01)
        assertEquals(8550.0, pedido.calcularImpuesto(), 0.01)
        assertEquals(53550.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun cancelarPedido() {
        val pedido = crearPedido()

        pedido.cambiarEstado("Cancelado")

        assertEquals("Cancelado", pedido.estado)
        assertEquals(0.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun rechazarPedido() {
        val pedido = crearPedido()

        pedido.cambiarEstado("Rechazado")

        assertEquals("Rechazado", pedido.estado)
        assertEquals(0.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun completarCicloDeEntrega() {
        val pedido = crearPedido()

        pedido.cambiarEstado("Listo")
        pedido.cambiarEstado("En camino")
        pedido.cambiarEstado("Entregado")

        assertEquals("Entregado", pedido.estado)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarTransicionDeEstadoInvalida() {
        val pedido = crearPedido()

        pedido.cambiarEstado("Entregado")
    }

    @Test
    fun desestructuracionPedido() {
        val pedido = crearPedido(id = 1)

        val (
            id,
            clientePedido,
            productos,
            cantidades,
            estado,
            total
        ) = pedido

        assertEquals(1, id)
        assertEquals(cliente, clientePedido)
        assertEquals(listOf(pepperoni), productos)
        assertEquals(listOf(2), cantidades)
        assertEquals("En preparación", estado)
        assertEquals(23800.0, total, 0.01)
    }
}
