package com.example.pizzeriaapp.datos.bitacora

import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BitacoraTest {

    private val clientes = mapOf(1 to ("Ana Pérez" to "ana@correo.cl"))

    private fun describir(
        evento: EventoPizzeria,
        instante: Long = 1_000L,
        id: Int? = null,
        estado: String? = null
    ) = Bitacora.describir(evento, instante, "cocina@pizzeria.example", id, estado) { clientes[it] }

    private val registrado = EventoPizzeria.PedidoRegistrado(
        "ana@correo.cl", listOf("Pepperoni"), listOf("Pizza"), listOf(1), "2026-11-15", null, null
    )

    @Test
    fun describeUnPedidoRegistradoYUnoRechazado() {

        val aceptado = describir(registrado, id = 1, estado = "En preparación")
        val rechazado = describir(registrado, id = 2, estado = "Rechazado")

        assertEquals(CategoriaActividad.PEDIDO, aceptado.categoria)
        assertEquals("Pedido #1 registrado (1 producto(s))", aceptado.descripcion)
        assertEquals(1, aceptado.idPedido)
        assertEquals("ana@correo.cl", aceptado.correoCliente)
        assertEquals("Pedido #2 rechazado por falta de ingredientes", rechazado.descripcion)
    }

    @Test
    fun usaElNombreDelClienteYLoVinculaASuHistorial() {

        val listo = describir(EventoPizzeria.PedidoListo(1))
        val entrega = describir(EventoPizzeria.RepartidorAsignado(1, "Providencia"))

        assertEquals("El pedido #1 de Ana Pérez está listo", listo.descripcion)
        assertEquals("ana@correo.cl", listo.correoCliente)
        assertEquals(CategoriaActividad.ENTREGA, entrega.categoria)
        assertTrue(entrega.descripcion.contains("salió a reparto"))
    }

    @Test
    fun describeLosEventosDeClientes() {

        val nuevo = describir(EventoPizzeria.ClienteRegistrado("Luis", "1", "x", "luis@correo.cl", "PROVIDENCIA"))
        val eliminado = describir(EventoPizzeria.ClienteEliminado("luis@correo.cl"))

        assertEquals(CategoriaActividad.CLIENTE, nuevo.categoria)
        assertEquals("luis@correo.cl", eliminado.correoCliente)
        assertEquals("cocina@pizzeria.example", nuevo.usuario)
    }

    @Test
    fun filtraPorCategoriaTextoPedidoYFechas() {

        val almacen = AlmacenActividadesEnMemoria()

        almacen.agregar(describir(registrado, 1_000L, 1, "En preparación"))
        almacen.agregar(describir(EventoPizzeria.PedidoListo(1), 2_000L))
        almacen.agregar(describir(EventoPizzeria.RepartidorAsignado(1, "Providencia"), 3_000L))
        almacen.agregar(
            RegistroActividad(instanteMs = 4_000L, categoria = CategoriaActividad.SESION, descripcion = "Inicio de sesión")
        )

        val todos = almacen.todos()

        assertEquals(4_000L, todos.first().instanteMs)

        assertEquals(1, Bitacora.filtrar(todos, FiltroActividades(categorias = setOf(CategoriaActividad.ENTREGA))).size)
        assertEquals(1, Bitacora.filtrar(todos, FiltroActividades(texto = "LISTO")).size)
        assertEquals(3, Bitacora.filtrar(todos, FiltroActividades(idPedido = 1)).size)
        assertEquals(2, Bitacora.filtrar(todos, FiltroActividades(desdeMs = 2_000L, hastaMs = 3_000L)).size)
        assertEquals(3, Bitacora.filtrar(todos, FiltroActividades(correoCliente = "ana@correo.cl")).size)
    }

    @Test
    fun historialDelPedidoVaDelMasAntiguoAlMasNuevo() {

        val almacen = AlmacenActividadesEnMemoria()

        almacen.agregar(describir(EventoPizzeria.PedidoListo(1), 2_000L))
        almacen.agregar(describir(registrado, 1_000L, 1, "En preparación"))
        almacen.agregar(describir(EventoPizzeria.EntregaFinalizada(1), 3_000L))

        val historial = Bitacora.historialDePedido(almacen.todos(), 1)

        assertEquals(listOf(1_000L, 2_000L, 3_000L), historial.map { it.instanteMs })
    }
}
