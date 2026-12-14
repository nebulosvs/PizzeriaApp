package com.example.pizzeriaapp.datos.seguimiento

import com.example.pizzeriaapp.datos.seguimiento.AccionEntrega.CompletarEntrega
import com.example.pizzeriaapp.datos.seguimiento.AccionEntrega.NotificarEnCamino
import com.example.pizzeriaapp.datos.seguimiento.AccionEntrega.NotificarLlegada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la lógica del servicio de seguimiento, con un reloj controlado.
 */
class SimuladorEntregasTest {

    private val simulador = SimuladorEntregas(duracionEntregaMs = 10_000L)

    private fun enCamino(id: Int) =
        EstadoEntrega(id, "Cliente $id", "En camino", "Repartidor $id")

    private fun entregado(id: Int) =
        EstadoEntrega(id, "Cliente $id", "Entregado", "Repartidor $id")

    @Test
    fun avisaUnaSolaVezCuandoUnPedidoSaleEnCamino() {

        val primera = simulador.evaluar(listOf(enCamino(1)), ahoraMs = 0L)
        val segunda = simulador.evaluar(listOf(enCamino(1)), ahoraMs = 1_000L)

        assertEquals(listOf(NotificarEnCamino(enCamino(1))), primera)
        assertTrue(segunda.isEmpty())
    }

    @Test
    fun completaLaEntregaAlCumplirseElTiempo() {

        simulador.evaluar(listOf(enCamino(1)), ahoraMs = 0L)

        assertTrue(simulador.evaluar(listOf(enCamino(1)), ahoraMs = 9_999L).isEmpty())

        assertEquals(
            listOf(CompletarEntrega(enCamino(1))),
            simulador.evaluar(listOf(enCamino(1)), ahoraMs = 10_000L)
        )
    }

    @Test
    fun avisaLaLlegadaCuandoElPedidoQuedaEntregado() {

        simulador.evaluar(listOf(enCamino(1)), ahoraMs = 0L)

        val acciones = simulador.evaluar(listOf(entregado(1)), ahoraMs = 4_000L)

        assertEquals(listOf(NotificarLlegada(entregado(1))), acciones)
        assertEquals(0, simulador.entregasSeguidas())
    }

    @Test
    fun noAvisaLlegadaDePedidosQueNoSeSeguian() {

        assertTrue(simulador.evaluar(listOf(entregado(3)), ahoraMs = 0L).isEmpty())
    }

    @Test
    fun olvidaPedidosQueDesaparecenSinEntregarse() {

        simulador.evaluar(listOf(enCamino(1)), ahoraMs = 0L)

        val acciones = simulador.evaluar(emptyList(), ahoraMs = 1_000L)

        assertTrue(acciones.isEmpty())
        assertEquals(0, simulador.entregasSeguidas())
    }

    @Test
    fun sigueVariosPedidosALaVez() {

        simulador.evaluar(listOf(enCamino(1)), ahoraMs = 0L)

        val acciones = simulador.evaluar(
            listOf(enCamino(1), enCamino(2)),
            ahoraMs = 10_000L
        )

        assertEquals(
            listOf(CompletarEntrega(enCamino(1)), NotificarEnCamino(enCamino(2))),
            acciones
        )
        assertEquals(2, simulador.entregasSeguidas())
    }

    @Test
    fun calculaProgresoYTiempoRestante() {

        simulador.evaluar(listOf(enCamino(1)), ahoraMs = 1_000L)

        assertEquals(0.5f, simulador.progreso(1, ahoraMs = 6_000L)!!, 0.001f)
        assertEquals(1f, simulador.progreso(1, ahoraMs = 60_000L)!!, 0.001f)
        assertEquals(5L, simulador.segundosRestantes(1, ahoraMs = 6_000L))
        assertEquals(0L, simulador.segundosRestantes(1, ahoraMs = 60_000L))
        assertEquals(mapOf(1 to 0.5f), simulador.progresos(ahoraMs = 6_000L))
        assertNull(simulador.progreso(2, ahoraMs = 6_000L))
        assertNull(simulador.segundosRestantes(2, ahoraMs = 6_000L))
    }

    @Test
    fun detectaSiHayEntregasPendientes() {

        assertTrue(simulador.hayEntregasPendientes(listOf(entregado(1), enCamino(2))))
        assertFalse(simulador.hayEntregasPendientes(listOf(entregado(1))))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaDuracionNoPositiva() {
        SimuladorEntregas(duracionEntregaMs = 0L)
    }
}
