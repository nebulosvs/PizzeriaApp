package com.example.pizzeriaapp.receptor

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest

/**
 * Observa el evento del sistema "se conectó una red Wi-Fi".
 *
 * Desde Android 7 el sistema ya no entrega `CONNECTIVITY_CHANGE` a los
 * receptores declarados en el manifest. La forma recomendada es registrar
 * un [ConnectivityManager.NetworkCallback]; cuando el Wi-Fi se conecta,
 * esta clase envía el broadcast [ConectividadReceiver.ACCION_WIFI_CONECTADO]
 * solo a esta app, y el [ConectividadReceiver] del manifest sincroniza los
 * pedidos.
 */
class MonitorRedWifi(
    context: Context
) {

    private val contexto = context.applicationContext

    private val conectividad =
        contexto.getSystemService(ConnectivityManager::class.java)

    @Volatile
    private var primerAviso = true

    @Volatile
    var activo: Boolean = false
        private set

    private val callback = object : ConnectivityManager.NetworkCallback() {

        override fun onAvailable(network: Network) {

            // Al registrarse, Android avisa de inmediato si ya hay Wi-Fi:
            // ese primer aviso se marca como "inicial".
            val inicial = primerAviso
            primerAviso = false

            contexto.sendBroadcast(
                ConectividadReceiver.crearIntentWifiConectado(contexto, inicial)
            )
        }

        override fun onLost(network: Network) {
            primerAviso = false
        }
    }

    /** Empieza a observar el Wi-Fi. */
    fun iniciar() {

        if (activo || conectividad == null) return

        val solicitud = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        try {
            conectividad.registerNetworkCallback(solicitud, callback)
            activo = true
        } catch (e: SecurityException) {
            // Falta ACCESS_NETWORK_STATE: la app sigue funcionando sin sincronizar.
        } catch (e: RuntimeException) {
            // Demasiados callbacks registrados u otro error del sistema.
        }
    }

    /** Deja de observar el Wi-Fi. */
    fun detener() {

        if (!activo || conectividad == null) return

        runCatching { conectividad.unregisterNetworkCallback(callback) }

        activo = false
    }
}
