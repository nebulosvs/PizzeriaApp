package com.example.pizzeriaapp

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas del servicio en primer plano que sigue las entregas: arranca
 * solo al asignar un repartidor, completa la entrega y se detiene.
 */
@RunWith(AndroidJUnit4::class)
class SeguimientoPedidosServiceTest {

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios(
            duracionEntregaMs = 3_000L,
            habilitarServicio = true
        )
    )

    @Test
    fun asignarRepartidorIniciaElServicioYCompletaLaEntrega() {

        // La app debe estar en primer plano para iniciar un servicio
        // en primer plano (Android 12+).
        ActivityScenario.launch(MainActivity::class.java).use {

            assertFalse(SeguimientoPedidosService.enEjecucion)

            val id = DatosPrueba.pedidoEnCamino()

            esperarHasta(5_000, "El servicio no se inició.") {
                SeguimientoPedidosService.enEjecucion
            }

            esperarHasta(20_000, "El pedido no llegó a Entregado.") {
                repositorio.buscarPedidoPorId(id)?.estado == "Entregado"
            }

            esperarHasta(10_000, "El servicio no se detuvo al terminar.") {
                !SeguimientoPedidosService.enEjecucion
            }

            assertEquals("Entregado", repositorio.buscarPedidoPorId(id)?.estado)
        }
    }

    @Test
    fun elServicioSePuedeDetenerManualmente() {

        SeguimientoPedidosService.duracionEntregaMs = 600_000L

        ActivityScenario.launch(MainActivity::class.java).use {

            val id = DatosPrueba.pedidoEnCamino()

            esperarHasta(5_000, "El servicio no se inició.") {
                SeguimientoPedidosService.enEjecucion
            }

            SeguimientoPedidosService.detener(contextoApp)

            esperarHasta(5_000, "El servicio siguió activo.") {
                !SeguimientoPedidosService.enEjecucion
            }

            // Detenerlo no cambia el pedido: sigue en camino.
            assertEquals("En camino", repositorio.buscarPedidoPorId(id)?.estado)
        }
    }

    @Test
    fun sinEntregasPendientesNoSeInicia() {

        DatosPrueba.registrarPedido()

        assertFalse(SeguimientoPedidosService.iniciarSiHayEntregas(contextoApp))
        assertFalse(SeguimientoPedidosService.enEjecucion)
    }
}
