package com.example.pizzeriaapp.receptor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.pizzeriaapp.datos.sincronizacion.ResultadoSincronizacion
import com.example.pizzeriaapp.notificaciones.Notificaciones
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Broadcast Receiver que sincroniza los pedidos.
 *
 * Está declarado en el manifest con un intent filter para dos acciones:
 * - [ACCION_WIFI_CONECTADO]: la envía [MonitorRedWifi] cuando el sistema
 *   informa que se conectó una red Wi-Fi.
 * - [ACCION_SINCRONIZAR]: la envía el botón "Sincronizar ahora".
 *
 * Al recibirlas, marca como sincronizados los pedidos cuyo estado cambió
 * desde la última vez (la columna `sincronizado` del Content Provider pasa
 * a 1) y muestra una notificación con el resultado.
 *
 * Es `exported=false`: solo esta app puede enviarle broadcasts.
 *
 * La sincronización lee la base de datos, así que no se hace en el hilo
 * principal: se usa [goAsync] para que el sistema mantenga vivo el receiver
 * mientras una corrutina en [Dispatchers.IO] hace el trabajo, y siempre se
 * llama a `finish()` en el bloque `finally` (retroalimentación semana 8).
 * Si `onReceive` se llama fuera de un broadcast real, `goAsync()` devuelve
 * `null` y la sincronización se hace en el mismo hilo.
 */
class ConectividadReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action !in ACCIONES) return

        val inicial = intent.getBooleanExtra(EXTRA_INICIAL, false)

        val contextoApp = context.applicationContext

        // goAsync() solo devuelve un PendingResult cuando el sistema entrega
        // un broadcast real. Si onReceive se llama directamente (por ejemplo,
        // desde una prueba), devuelve null: en ese caso se sincroniza en el
        // mismo hilo y no hay nada que terminar.
        val pendiente: BroadcastReceiver.PendingResult? = goAsync()

        if (pendiente == null) {
            sincronizarSinFallar(contextoApp, inicial)
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                sincronizarSinFallar(contextoApp, inicial)
            } finally {
                pendiente.finish()
            }
        }
    }

    /** Sincroniza y registra cualquier error sin dejar que tumbe la app. */
    private fun sincronizarSinFallar(contextoApp: Context, inicial: Boolean) {

        try {
            sincronizar(contextoApp, mostrarSiNoHayCambios = !inicial)
        } catch (error: Exception) {
            Log.e(TAG, "No se pudo sincronizar los pedidos", error)
            try {
                ContenedorPizzeria.registrarError(contextoApp, "No se pudo sincronizar los pedidos")
            } catch (errorBitacora: Exception) {
                Log.e(TAG, "No se pudo registrar el error en la bitácora", errorBitacora)
            }
        }
    }

    companion object {

        private const val TAG = "ConectividadReceiver"

        /** El sistema informó que se conectó una red Wi-Fi. */
        const val ACCION_WIFI_CONECTADO =
            "com.example.pizzeriaapp.action.WIFI_CONECTADO"

        /** El usuario pidió sincronizar desde la app. */
        const val ACCION_SINCRONIZAR =
            "com.example.pizzeriaapp.action.SINCRONIZAR_PEDIDOS"

        /** `true` si es el aviso que llega al abrir la app con Wi-Fi ya conectado. */
        const val EXTRA_INICIAL = "inicial"

        private val ACCIONES = setOf(ACCION_WIFI_CONECTADO, ACCION_SINCRONIZAR)

        /** Intent explícito al paquete con la acción "Wi-Fi conectado". */
        fun crearIntentWifiConectado(context: Context, inicial: Boolean): Intent {

            return Intent(ACCION_WIFI_CONECTADO)
                .setPackage(context.packageName)
                .putExtra(EXTRA_INICIAL, inicial)
        }

        /** Intent explícito al paquete con la acción "Sincronizar ahora". */
        fun crearIntentSincronizar(context: Context): Intent {

            return Intent(ACCION_SINCRONIZAR).setPackage(context.packageName)
        }

        /**
         * Sincroniza los pedidos y avisa del resultado.
         *
         * @param mostrarSiNoHayCambios si es `false`, la notificación solo
         * se muestra cuando se sincronizó al menos un pedido.
         */
        fun sincronizar(
            context: Context,
            mostrarSiNoHayCambios: Boolean = true
        ): ResultadoSincronizacion {

            ContenedorPizzeria.inicializar(context)

            val pedidos = ContenedorPizzeria.repositorio.obtenerPedidos()

            val resultado = ContenedorPizzeria.sincronizador.sincronizar(pedidos)

            ContenedorPizzeria.registrarSincronizacion(context, resultado)

            if (resultado.sincronizados > 0 || mostrarSiNoHayCambios) {
                Notificaciones.mostrarSincronizacion(context, resultado)
            }

            return resultado
        }
    }
}
