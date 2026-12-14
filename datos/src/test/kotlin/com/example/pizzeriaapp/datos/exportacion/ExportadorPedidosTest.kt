package com.example.pizzeriaapp.datos.exportacion

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de los datos que se comparten con otras aplicaciones.
 */
class ExportadorPedidosTest {

    private val repositorio = PizzeriaRepository()

    private val cliente = Cliente(
        nombre = "Ana Pérez",
        contacto = "912345678",
        direccion = "Los Leones 100",
        correo = "ana@correo.cl",
        comuna = Comuna.PROVIDENCIA
    )

    private fun pedidoRegistrado(): Pedido {

        repositorio.registrarCliente(cliente)

        val borrador = repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(
                requireNotNull(repositorio.buscarProducto("Pepperoni")),
                requireNotNull(repositorio.buscarProducto("Cuatro Quesos"))
            ),
            cantidades = listOf(2, 1),
            fechaPedido = LocalDate.of(2026, 12, 12)
        )

        return repositorio.registrarPedido(borrador)
    }

    @Test
    fun exportaLosDatosDelPedido() {

        val pedido = pedidoRegistrado()

        val fila = ExportadorPedidos.exportar(pedido, repartidor = "María González")

        assertEquals(1, fila.idPedido)
        assertEquals("Ana Pérez", fila.cliente)
        assertEquals("ana@correo.cl", fila.correo)
        assertEquals("Providencia", fila.comuna)
        assertEquals("Pepperoni x2, Cuatro Quesos x1", fila.productos)
        assertEquals(3, fila.cantidadTotal)
        assertEquals(pedido.calcularTotal(), fila.total, 0.001)
        assertEquals("En preparación", fila.estado)
        assertEquals("2026-12-12", fila.fecha)
        assertEquals("María González", fila.repartidor)
    }

    @Test(expected = IllegalArgumentException::class)
    fun noExportaPedidosSinRegistrar() {

        repositorio.registrarCliente(cliente)

        val borrador = repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(
                requireNotNull(repositorio.buscarProducto("Pepperoni"))
            ),
            cantidades = listOf(1)
        )

        ExportadorPedidos.exportar(borrador)
    }

    @Test
    fun exportarTodosOrdenaYAgregaRepartidores() {

        pedidoRegistrado()
        pedidoRegistrado()

        val filas = ExportadorPedidos.exportarTodos(
            repositorio.obtenerPedidos().reversed(),
            asignaciones = mapOf(2 to "Juan Pérez")
        )

        assertEquals(listOf(1, 2), filas.map { it.idPedido })
        assertEquals(listOf(null, "Juan Pérez"), filas.map { it.repartidor })
    }

    @Test
    fun cadaEstadoTieneUnaDescripcion() {

        Pedido.ESTADOS_VALIDOS.forEach { estado ->
            assertFalse(
                ExportadorPedidos.descripcionEstado(estado) == "Estado desconocido."
            )
        }

        assertEquals("Estado desconocido.", ExportadorPedidos.descripcionEstado("Otro"))
    }

    @Test
    fun textoParaCompartirIncluyeDatosYEnlace() {

        val pedido = pedidoRegistrado()

        val texto = ExportadorPedidos.textoParaCompartir(
            pedido = pedido,
            repartidor = "María González",
            enlace = "pizzeriaapp://pedido/1"
        )

        assertTrue(texto.startsWith("Pedido #1 - PizzeriaApp"))
        assertTrue(texto.contains("Cliente: Ana Pérez"))
        assertTrue(texto.contains("Productos: Pepperoni x2, Cuatro Quesos x1"))
        assertTrue(texto.contains("Estado: En preparación"))
        assertTrue(texto.contains("Repartidor: María González"))
        assertTrue(texto.endsWith("pizzeriaapp://pedido/1"))
        assertEquals("Pedido #1 - PizzeriaApp", ExportadorPedidos.asuntoParaCompartir(pedido))
    }

    @Test
    fun textoSinRepartidorNiEnlace() {

        val texto = ExportadorPedidos.textoParaCompartir(pedidoRegistrado())

        assertFalse(texto.contains("Repartidor"))
        assertFalse(texto.contains("confirmación"))
    }

    @Test
    fun formateaMontosEnPesosChilenos() {

        val texto = ExportadorPedidos.formatearMoneda(10000.0)

        assertTrue(texto.contains("$"))
        assertTrue(texto.contains("10.000"))
    }
}
