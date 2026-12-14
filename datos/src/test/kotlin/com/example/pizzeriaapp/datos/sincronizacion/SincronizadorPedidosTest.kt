package com.example.pizzeriaapp.datos.sincronizacion

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la sincronización que dispara el Broadcast Receiver al
 * conectarse a Wi-Fi.
 */
class SincronizadorPedidosTest {

    private val repositorio = PizzeriaRepository()
    private val sincronizador = SincronizadorPedidos(AlmacenSincronizacionEnMemoria())

    private val cliente = Cliente(
        nombre = "Luis Soto",
        contacto = "987654321",
        direccion = "Huérfanos 500",
        correo = "luis@correo.cl",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private fun registrarPedido(): Int {

        repositorio.registrarCliente(cliente)

        val borrador = repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(
                requireNotNull(repositorio.buscarProducto("Pepperoni"))
            ),
            cantidades = listOf(1)
        )

        return requireNotNull(repositorio.registrarPedido(borrador).idPedido)
    }

    @Test
    fun primeraSincronizacionEnviaTodosLosPedidos() {

        registrarPedido()
        registrarPedido()

        assertNull(sincronizador.ultimaSincronizacionMs())

        val resultado = sincronizador.sincronizar(repositorio.obtenerPedidos(), ahoraMs = 1_000L)

        assertEquals(ResultadoSincronizacion(2, 2, 1_000L), resultado)
        assertEquals(1_000L, sincronizador.ultimaSincronizacionMs())
        assertTrue(sincronizador.pendientes(repositorio.obtenerPedidos()).isEmpty())
    }

    @Test
    fun soloEnviaPedidosNuevosOConCambios() {

        val primero = registrarPedido()
        registrarPedido()

        sincronizador.sincronizar(repositorio.obtenerPedidos(), ahoraMs = 1_000L)

        repositorio.marcarPedidoListo(primero)
        registrarPedido()

        val pendientes = sincronizador.pendientes(repositorio.obtenerPedidos())

        assertEquals(listOf(1, 3), pendientes.map { it.idPedido })

        val resultado = sincronizador.sincronizar(repositorio.obtenerPedidos(), ahoraMs = 2_000L)

        assertEquals(2, resultado.sincronizados)
        assertEquals(3, resultado.totalPedidos)
    }

    @Test
    fun sinCambiosNoHayNadaQueEnviar() {

        registrarPedido()

        sincronizador.sincronizar(repositorio.obtenerPedidos(), ahoraMs = 1_000L)

        val resultado = sincronizador.sincronizar(repositorio.obtenerPedidos(), ahoraMs = 2_000L)

        assertEquals(0, resultado.sincronizados)
        assertEquals(2_000L, resultado.fechaMs)
    }

    @Test
    fun indicaSiUnPedidoEstaSincronizado() {

        val id = registrarPedido()
        val pedido = requireNotNull(repositorio.buscarPedidoPorId(id))

        assertFalse(sincronizador.estaSincronizado(pedido))

        sincronizador.sincronizar(repositorio.obtenerPedidos())

        assertTrue(sincronizador.estaSincronizado(pedido))

        repositorio.marcarPedidoListo(id)

        assertFalse(sincronizador.estaSincronizado(pedido))
    }
}
