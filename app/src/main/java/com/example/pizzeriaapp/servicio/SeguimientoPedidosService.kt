package com.example.pizzeriaapp.servicio

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.datos.seguimiento.AccionEntrega
import com.example.pizzeriaapp.datos.seguimiento.EstadoEntrega
import com.example.pizzeriaapp.datos.seguimiento.SimuladorEntregas
import com.example.pizzeriaapp.notificaciones.Notificaciones
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano que sigue los pedidos "En camino".
 *
 * Funciona aunque la app esté en segundo plano: mientras haya entregas
 * pendientes muestra una notificación fija y, cada segundo, revisa los
 * pedidos con [SimuladorEntregas]:
 * - cuando un pedido sale a reparto, notifica "Pedido en camino";
 * - cuando se cumple el tiempo de entrega, finaliza la entrega en el
 *   repositorio (el repartidor queda libre);
 * - cuando el pedido pasa a "Entregado", notifica "Pedido entregado".
 *
 * Si no quedan entregas, se detiene solo. Se inicia automáticamente al
 * asignar un repartidor (ver [ContenedorPizzeria]) y también desde la
 * pantalla de repartidores.
 *
 * Tipo de servicio en primer plano: `dataSync` (permiso
 * FOREGROUND_SERVICE_DATA_SYNC en el manifest).
 */
class SeguimientoPedidosService : Service() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var trabajo: Job? = null

    private lateinit var simulador: SimuladorEntregas

    private val repositorio: RepositorioPizzeria
        get() = ContenedorPizzeria.repositorio

    override fun onCreate() {

        super.onCreate()

        Notificaciones.crearCanales(this)

        pasarAPrimerPlano(0)

        ContenedorPizzeria.inicializar(this)

        simulador = SimuladorEntregas(duracionEntregaMs)

        _activo.value = true
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        // Android exige llamar a startForeground en cada inicio.
        pasarAPrimerPlano(contarEnCamino())

        if (intent?.action == ACCION_DETENER) {
            detenerServicio()
            return START_NOT_STICKY
        }

        if (trabajo?.isActive != true) {
            trabajo = alcance.launch { seguirEntregas() }
        }

        return START_STICKY
    }

    /** Servicio iniciado, no enlazado. */
    override fun onBind(intent: Intent?): IBinder? = null

    /** Android 15+: se agotó el tiempo permitido para `dataSync`. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        detenerServicio()
    }

    override fun onDestroy() {

        alcance.cancel()

        _activo.value = false
        _progresoEntregas.value = emptyMap()

        super.onDestroy()
    }

    /** Bucle principal: revisa las entregas una vez por intervalo. */
    private suspend fun seguirEntregas() {

        while (alcance.isActive) {

            val ahora = SystemClock.elapsedRealtime()

            val acciones = simulador.evaluar(leerEntregas(), ahora)

            acciones.forEach { procesar(it) }

            val entregas = leerEntregas()

            _progresoEntregas.value = simulador.progresos(ahora)

            val enCamino = entregas.count {
                it.estado == SimuladorEntregas.ESTADO_EN_CAMINO
            }

            if (enCamino == 0 && simulador.entregasSeguidas() == 0) {
                detenerServicio()
                return
            }

            actualizarNotificacion(enCamino)

            delay(intervaloMs)
        }
    }

    private fun procesar(accion: AccionEntrega) {

        when (accion) {

            is AccionEntrega.NotificarEnCamino ->
                Notificaciones.mostrarEnCamino(this, accion.entrega)

            is AccionEntrega.CompletarEntrega ->
                // Puede fallar si el pedido cambió entre tanto; se ignora.
                runCatching {
                    repositorio.finalizarEntrega(accion.entrega.idPedido)
                }

            is AccionEntrega.NotificarLlegada ->
                Notificaciones.mostrarLlegada(this, accion.entrega)
        }
    }

    /** Estado de cada pedido registrado, con su repartidor si lo tiene. */
    private fun leerEntregas(): List<EstadoEntrega> {

        return repositorio.obtenerPedidos().mapNotNull { pedido ->

            val id = pedido.idPedido ?: return@mapNotNull null

            EstadoEntrega(
                idPedido = id,
                cliente = pedido.cliente.nombre,
                estado = pedido.estado,
                repartidor = repositorio.obtenerRepartidorAsignado(id)?.nombre
            )
        }
    }

    private fun contarEnCamino(): Int {

        return repositorio.obtenerPedidos().count {
            it.estado == SimuladorEntregas.ESTADO_EN_CAMINO
        }
    }

    private fun pasarAPrimerPlano(enCamino: Int) {

        val notificacion = Notificaciones.notificacionSeguimiento(this, enCamino)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                Notificaciones.ID_SEGUIMIENTO,
                notificacion,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(Notificaciones.ID_SEGUIMIENTO, notificacion)
        }
    }

    private fun actualizarNotificacion(enCamino: Int) {

        if (!Notificaciones.puedeNotificar(this)) return

        val gestor = getSystemService(android.app.NotificationManager::class.java)

        gestor?.notify(
            Notificaciones.ID_SEGUIMIENTO,
            Notificaciones.notificacionSeguimiento(this, enCamino)
        )
    }

    private fun detenerServicio() {

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        @Volatile
        internal var inicioHabilitado: Boolean = true

        /** Acción para detener el servicio desde su notificación. */
        const val ACCION_DETENER =
            "com.example.pizzeriaapp.action.DETENER_SEGUIMIENTO"

        private val _activo = MutableStateFlow(false)

        /** `true` mientras el servicio está en ejecución (observable desde la UI). */
        val activo: StateFlow<Boolean> = _activo.asStateFlow()

        /** Indica si el servicio está en ejecución. */
        val enEjecucion: Boolean
            get() = _activo.value

        /**
         * Tiempo que tarda una entrega simulada. Las pruebas lo acortan
         * antes de iniciar el servicio.
         */
        @Volatile
        var duracionEntregaMs: Long = SimuladorEntregas.DURACION_POR_DEFECTO_MS

        /** Cada cuánto se revisan las entregas. */
        @Volatile
        var intervaloMs: Long = 1_000L

        private val _progresoEntregas = MutableStateFlow<Map<Int, Float>>(emptyMap())

        /** Avance (0 a 1) de cada entrega que sigue el servicio. */
        val progresoEntregas: StateFlow<Map<Int, Float>> =
            _progresoEntregas.asStateFlow()

        /**
         * Inicia el servicio en primer plano.
         *
         * @return `false` si Android no permitió iniciarlo (por ejemplo,
         * desde segundo plano en Android 12 o superior).
         */
        fun iniciar(context: Context): Boolean {
            if (!inicioHabilitado) return false

            return try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, SeguimientoPedidosService::class.java)
                )
                true
            } catch (e: IllegalStateException) {
                false
            } catch (e: SecurityException) {
                false
            }
        }

        /** Inicia el servicio solo si hay pedidos en camino y no está activo. */
        fun iniciarSiHayEntregas(context: Context): Boolean {

            if (enEjecucion) return false

            val hayEnCamino = ContenedorPizzeria.repositorio
                .obtenerPedidos()
                .any { it.estado == SimuladorEntregas.ESTADO_EN_CAMINO }

            return hayEnCamino && iniciar(context)
        }

        /** Detiene el servicio si está activo. */
        fun detener(context: Context) {
            context.stopService(
                Intent(context, SeguimientoPedidosService::class.java)
            )
        }
    }
}
