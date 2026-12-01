package com.example.pizzeriaapp.datos.servicio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.Comuna
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PedidoServiceTest {

    private val servicio = PedidoService()

    private val cliente = Cliente(
        nombre = "Pedro González",
        contacto = "912345678",
        direccion = "Santiago Centro",
        correo = "pedro@gmail.com",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private val pizza = Pizza(
        nombre = "Pepperoni",
        precio = 10000.0,
        ingredientes = mapOf(
            "Masa" to 1,
            "Queso" to 2,
            "Pepperoni" to 3
        )
    )

    private val fecha = LocalDate.of(2026, 11, 15)

    private fun crearPedido(
        cantidad: Int = 2,
        estado: String = "En preparación",
        fechaPedido: LocalDate = fecha,
        id: Int? = null
    ): Pedido {
        return Pedido(
            idPedido = id,
            cliente = cliente,
            productos = listOf(pizza),
            cantidades = listOf(cantidad),
            estado = estado,
            fechaPedido = fechaPedido
        )
    }

    @Test
    fun registrarPedidoConIdentificador() {
        val pedido = crearPedido()

        val registrado = servicio.registrarPedido(pedido)

        assertEquals(1, registrado.idPedido)
        assertNull(pedido.idPedido)
        assertEquals(1, servicio.obtenerPedidos().size)
    }

    @Test
    fun generarIdentificadoresConsecutivos() {
        val pedidoA = servicio.registrarPedido(crearPedido())
        val pedidoB = servicio.registrarPedido(crearPedido())
        val pedidoC = servicio.registrarPedido(crearPedido())

        assertEquals(1, pedidoA.idPedido)
        assertEquals(2, pedidoB.idPedido)
        assertEquals(3, pedidoC.idPedido)
    }

    @Test
    fun asignarIdentificadorUnicoAPedidoCombinado() {
        val pedidoA = servicio.registrarPedido(
            crearPedido(cantidad = 2)
        )

        val pedidoB = servicio.registrarPedido(
            crearPedido(cantidad = 3)
        )

        val combinado = pedidoA + pedidoB

        assertNull(combinado.idPedido)

        val registrado =
            servicio.registrarPedido(combinado)

        assertEquals(3, registrado.idPedido)
        assertEquals(listOf(5), registrado.cantidades)
        assertEquals(53550.0, registrado.calcularTotal(), 0.01)

        assertEquals(1, pedidoA.idPedido)
        assertEquals(2, pedidoB.idPedido)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarPedidoConIdentificadorAsignado() {
        servicio.registrarPedido(
            crearPedido(id = 10)
        )
    }

    @Test
    fun buscarPedidoExistente() {
        val registrado =
            servicio.registrarPedido(crearPedido())

        val encontrado =
            servicio.buscarPedidoPorId(1)

        assertSame(registrado, encontrado)
    }

    @Test
    fun buscarPedidoInexistente() {
        assertNull(
            servicio.buscarPedidoPorId(999)
        )
    }

    @Test
    fun obtenerHistorialCompleto() {
        servicio.registrarPedido(crearPedido())
        servicio.registrarPedido(crearPedido())

        assertEquals(
            2,
            servicio.obtenerPedidos().size
        )
    }

    @Test
    fun filtrarPedidosPorFecha() {
        servicio.registrarPedido(
            crearPedido(fechaPedido = fecha)
        )

        servicio.registrarPedido(
            crearPedido(fechaPedido = fecha.plusDays(1))
        )

        assertEquals(
            1,
            servicio.obtenerPedidosDelDia(fecha).size
        )
    }

    @Test
    fun obtenerPedidosPendientes() {
        servicio.registrarPedido(
            crearPedido(estado = "En preparación")
        )

        servicio.registrarPedido(
            crearPedido(estado = "Listo")
        )

        servicio.registrarPedido(
            crearPedido(estado = "En camino")
        )

        servicio.registrarPedido(
            crearPedido(estado = "Entregado")
        )

        assertEquals(
            3,
            servicio.obtenerPedidosPendientes().size
        )
    }

    @Test
    fun obtenerPedidosCompletados() {
        servicio.registrarPedido(
            crearPedido(estado = "Entregado")
        )

        servicio.registrarPedido(crearPedido())

        assertEquals(
            1,
            servicio.obtenerPedidosCompletados().size
        )
    }

    @Test
    fun obtenerPedidosCancelados() {
        servicio.registrarPedido(
            crearPedido(estado = "Cancelado")
        )

        assertEquals(
            1,
            servicio.obtenerPedidosCancelados().size
        )
    }

    @Test
    fun obtenerPedidosRechazados() {
        servicio.registrarPedido(
            crearPedido(estado = "Rechazado")
        )

        assertEquals(
            1,
            servicio.obtenerPedidosRechazados().size
        )
    }

    @Test
    fun generarResumenDeEstados() {
        servicio.registrarPedido(crearPedido())

        servicio.registrarPedido(
            crearPedido(estado = "Entregado")
        )

        servicio.registrarPedido(
            crearPedido(estado = "Cancelado")
        )

        servicio.registrarPedido(
            crearPedido(estado = "Rechazado")
        )

        val resumen = servicio.obtenerResumenEstados()

        assertEquals(1, resumen["Pendientes"])
        assertEquals(1, resumen["Completados"])
        assertEquals(1, resumen["Cancelados"])
        assertEquals(1, resumen["Rechazados"])
    }

    @Test
    fun calcularVentasSoloDePedidosEntregados() {
        servicio.registrarPedido(
            crearPedido(
                cantidad = 2,
                estado = "Entregado"
            )
        )

        servicio.registrarPedido(
            crearPedido(
                cantidad = 1,
                estado = "Entregado"
            )
        )

        servicio.registrarPedido(
            crearPedido(estado = "Cancelado")
        )

        servicio.registrarPedido(
            crearPedido(estado = "Rechazado")
        )

        servicio.registrarPedido(crearPedido())

        assertEquals(
            35700.0,
            servicio.calcularTotalVentas(),
            0.01
        )
    }

    @Test
    fun actualizarEstadoEnHistorial() {
        val pedido =
            servicio.registrarPedido(crearPedido())

        pedido.cambiarEstado("Listo")
        pedido.cambiarEstado("En camino")
        pedido.cambiarEstado("Entregado")

        assertEquals(
            0,
            servicio.obtenerPedidosPendientes().size
        )

        assertEquals(
            1,
            servicio.obtenerPedidosCompletados().size
        )
    }
}
