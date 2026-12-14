package com.example.pizzeriaapp

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.receptor.ConectividadReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas del Broadcast Receiver que sincroniza los pedidos cuando vuelve
 * el Wi-Fi (o cuando se pide desde la pantalla de repartidores).
 */
@RunWith(AndroidJUnit4::class)
class ConectividadReceiverTest {

    @get:Rule
    val datos = ReglaDatosLimpios {
        DatosPrueba.registrarPedido(DatosPrueba.ana)
        DatosPrueba.registrarPedido(DatosPrueba.luis)
    }

    @Test
    fun alRecibirWifiConectadoSincronizaLosPedidos() {

        assertNull(ContenedorPizzeria.ultimaSincronizacion.value)

        ConectividadReceiver().onReceive(
            contextoApp,
            ConectividadReceiver.crearIntentWifiConectado(contextoApp, inicial = false)
        )

        val resultado = ContenedorPizzeria.ultimaSincronizacion.value

        assertNotNull(resultado)
        assertEquals(2, resultado!!.sincronizados)
        assertEquals(2, resultado.totalPedidos)
    }

    @Test
    fun unaSegundaSincronizacionSinCambiosNoEnviaNada() {

        ConectividadReceiver.sincronizar(contextoApp)

        val segunda = ConectividadReceiver.sincronizar(contextoApp)

        assertEquals(0, segunda.sincronizados)
    }

    @Test
    fun soloSincronizaLosPedidosQueCambiaron() {

        ConectividadReceiver.sincronizar(contextoApp)

        val id = repositorio.obtenerPedidos().first().idPedido!!
        repositorio.marcarPedidoListo(id)

        assertEquals(1, ConectividadReceiver.sincronizar(contextoApp).sincronizados)
    }

    @Test
    fun ignoraAccionesDesconocidas() {

        ConectividadReceiver().onReceive(
            contextoApp,
            Intent("com.example.otra.ACCION").setPackage(contextoApp.packageName)
        )

        assertNull(ContenedorPizzeria.ultimaSincronizacion.value)
    }

    @Test
    fun elBroadcastLlegaAlReceptorDeclaradoEnElManifest() {

        contextoApp.sendBroadcast(ConectividadReceiver.crearIntentSincronizar(contextoApp))

        esperarHasta(mensaje = "El receptor no sincronizó los pedidos.") {
            ContenedorPizzeria.ultimaSincronizacion.value != null
        }
    }

    @Test
    fun elIntentFilterResuelveAlReceptor() {

        val receptores = contextoApp.packageManager.queryBroadcastReceivers(
            ConectividadReceiver.crearIntentWifiConectado(contextoApp, inicial = true),
            0
        )

        assertTrue(
            receptores.any {
                it.activityInfo.name == ConectividadReceiver::class.java.name
            }
        )
    }
}
