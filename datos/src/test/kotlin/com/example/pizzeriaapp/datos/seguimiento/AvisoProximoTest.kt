package com.example.pizzeriaapp.datos.seguimiento

import com.example.pizzeriaapp.datos.seguimiento.AccionEntrega.CompletarEntrega
import com.example.pizzeriaapp.datos.seguimiento.AccionEntrega.NotificarProximo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AvisoProximoTest {

    private fun enCamino(id: Int) = EstadoEntrega(id, "Ana", SimuladorEntregas.ESTADO_EN_CAMINO)

    @Test
    fun avisaUnaSolaVezCuandoFaltaPoco() {

        val simulador = SimuladorEntregas(10_000L, avisoProximo = 0.75f)

        simulador.evaluar(listOf(enCamino(1)), 0L)

        assertTrue(simulador.evaluar(listOf(enCamino(1)), 7_000L).isEmpty())
        assertEquals(listOf(NotificarProximo(enCamino(1))), simulador.evaluar(listOf(enCamino(1)), 7_500L))
        assertTrue(simulador.evaluar(listOf(enCamino(1)), 8_000L).isEmpty())
        assertEquals(listOf(CompletarEntrega(enCamino(1))), simulador.evaluar(listOf(enCamino(1)), 10_000L))
    }

    @Test
    fun sinUmbralNoAvisa() {

        val simulador = SimuladorEntregas(10_000L)

        simulador.evaluar(listOf(enCamino(1)), 0L)

        assertTrue(simulador.evaluar(listOf(enCamino(1)), 9_000L).isEmpty())
    }

    @Test
    fun umbralFueraDeRangoFalla() {

        assertThrows(IllegalArgumentException::class.java) { SimuladorEntregas(10_000L, 1f) }
        assertThrows(IllegalArgumentException::class.java) { SimuladorEntregas(10_000L, 0f) }
    }
}
