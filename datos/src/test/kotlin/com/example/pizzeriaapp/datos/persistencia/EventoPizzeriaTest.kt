package com.example.pizzeriaapp.datos.persistencia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Pruebas del formato de texto en que se guardan los eventos.
 */
class EventoPizzeriaTest {

    private fun idaYVuelta(evento: EventoPizzeria): EventoPizzeria =
        EventoPizzeria.decodificar(evento.codificar())

    @Test
    fun codificaYDecodificaCliente() {
        val evento = EventoPizzeria.ClienteRegistrado(
            nombre = "Ana | Pérez, López",
            contacto = "+56 (912) 345-678",
            direccion = "Av. Siempre Viva 742, depto 3",
            correo = "ana@correo.cl",
            comuna = "PROVIDENCIA"
        )

        assertEquals(evento, idaYVuelta(evento))
    }

    @Test
    fun separadorNoApareceDentroDeLosCampos() {
        val evento = EventoPizzeria.ClienteRegistrado(
            nombre = "a|b|c",
            contacto = "1",
            direccion = "x",
            correo = "y",
            comuna = "z"
        )

        // Tipo + 5 campos = 6 partes, aunque el nombre contenga "|".
        assertEquals(6, evento.codificar().split("|").size)
    }

    @Test
    fun codificaYDecodificaPedidoConPromocion() {
        val evento = EventoPizzeria.PedidoRegistrado(
            correoCliente = "ana@correo.cl",
            productos = listOf("Pepperoni", "Jamón y Champiñones"),
            categorias = listOf("Pizza", "Pizza"),
            cantidades = listOf(2, 1),
            fechaPedido = "2026-12-12",
            inicioPromocion = "2026-11-29",
            finPromocion = "2026-12-31"
        )

        assertEquals(evento, idaYVuelta(evento))
    }

    @Test
    fun codificaYDecodificaPedidoSinPromocion() {
        val evento = EventoPizzeria.PedidoRegistrado(
            correoCliente = "ana@correo.cl",
            productos = listOf("Cuatro Quesos"),
            categorias = listOf("Pizza"),
            cantidades = listOf(3),
            fechaPedido = "2026-12-12",
            inicioPromocion = null,
            finPromocion = null
        )

        assertEquals(evento, idaYVuelta(evento))
    }

    @Test
    fun codificaYDecodificaCambiosDeEstado() {
        listOf(
            EventoPizzeria.PedidoListo(4),
            EventoPizzeria.PedidoCancelado(5),
            EventoPizzeria.RepartidorAsignado(6, "Santiago Centro"),
            EventoPizzeria.EntregaFinalizada(7)
        ).forEach { evento ->
            assertEquals(evento, idaYVuelta(evento))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaTipoDesconocido() {
        EventoPizzeria.decodificar("OTRO|1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaEventoIncompleto() {
        EventoPizzeria.decodificar("LISTO")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaNumeroInvalido() {
        EventoPizzeria.decodificar("LISTO|abc")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaListasDeDistintoTamano() {
        EventoPizzeria.PedidoRegistrado(
            correoCliente = "a@b.cl",
            productos = listOf("Pepperoni"),
            categorias = emptyList(),
            cantidades = listOf(1),
            fechaPedido = "2026-12-12",
            inicioPromocion = null,
            finPromocion = null
        )
    }

    @Test
    fun almacenEnMemoriaConservaOrdenYSePuedeLimpiar() {
        val almacen = AlmacenEventosEnMemoria()

        almacen.agregar(EventoPizzeria.PedidoListo(1))
        almacen.agregar(EventoPizzeria.EntregaFinalizada(1))

        assertEquals(
            listOf(EventoPizzeria.PedidoListo(1), EventoPizzeria.EntregaFinalizada(1)),
            almacen.leerTodos()
        )

        almacen.limpiar()

        assertFalse(almacen.leerTodos().isNotEmpty())
    }
}
