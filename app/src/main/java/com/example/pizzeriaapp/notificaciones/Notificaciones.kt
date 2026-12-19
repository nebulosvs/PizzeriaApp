package com.example.pizzeriaapp.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.avisos.Aviso
import com.example.pizzeriaapp.datos.avisos.TipoAviso
import com.example.pizzeriaapp.datos.seguimiento.EstadoEntrega
import com.example.pizzeriaapp.datos.sincronizacion.ResultadoSincronizacion
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import com.example.pizzeriaapp.utilidades.EnlacesPedido

/**
 * Canales y notificaciones de la app.
 *
 * - Canal "pedidos" (importancia alta): pedido en camino y pedido entregado.
 * - Canal "seguimiento" (importancia baja): notificación fija del servicio
 *   en primer plano mientras sigue las entregas.
 * - Canal "sincronización": resultado de sincronizar al conectarse al Wi-Fi.
 * - Canal "avisos" (semana 9): promociones vigentes y stock bajo.
 * - Canal "cuenta" (semana 9): código para recuperar la contraseña. Simula
 *   el correo que enviaría un servidor real.
 *
 * Desde la semana 9 el canal "pedidos" también avisa cuando el pedido se
 * recibe, se rechaza, está listo, se cancela o está por llegar.
 *
 * Al tocar una notificación de pedido se abre su confirmación con el
 * enlace `pizzeriaapp://pedido/{id}`, el mismo que usa el intent filter.
 */
object Notificaciones {

    const val CANAL_PEDIDOS = "pedidos"
    const val CANAL_SEGUIMIENTO = "seguimiento"
    const val CANAL_SINCRONIZACION = "sincronizacion"
    const val CANAL_AVISOS = "avisos"
    const val CANAL_CUENTA = "cuenta"

    const val ID_SEGUIMIENTO = 1000
    const val ID_SINCRONIZACION = 1001
    const val ID_PROMOCION = 1002
    const val ID_STOCK_BAJO = 1003
    const val ID_CODIGO_RECUPERACION = 1004

    /** Base de los identificadores de notificación por pedido. */
    private const val BASE_ID_PEDIDO = 2000

    /** Crea los canales (desde Android 8, minSdk de la app). */
    fun crearCanales(context: Context) {

        val gestor = context.getSystemService(NotificationManager::class.java)
            ?: return

        val canales = listOf(
            NotificationChannel(
                CANAL_PEDIDOS,
                "Estado de pedidos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa cuando un pedido va en camino o llegó."
            },
            NotificationChannel(
                CANAL_SEGUIMIENTO,
                "Seguimiento de entregas",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Se muestra mientras la app sigue entregas en segundo plano."
            },
            NotificationChannel(
                CANAL_SINCRONIZACION,
                "Sincronización",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Resultado de sincronizar pedidos al conectarse a Wi-Fi."
            },
            NotificationChannel(
                CANAL_AVISOS,
                "Promociones y avisos",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Promociones vigentes y alertas de stock bajo."
            },
            NotificationChannel(
                CANAL_CUENTA,
                "Cuenta y seguridad",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Códigos para recuperar la contraseña."
            }
        )

        gestor.createNotificationChannels(canales)
    }

    /** Indica si la app puede mostrar notificaciones ahora. */
    fun puedeNotificar(context: Context): Boolean {

        val permisoConcedido =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

        return permisoConcedido &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Notificación fija del servicio en primer plano.
     *
     * @param entregasEnCurso cantidad de pedidos que van en camino.
     */
    fun notificacionSeguimiento(
        context: Context,
        entregasEnCurso: Int
    ): Notification {

        val texto = when (entregasEnCurso) {
            0 -> "Revisando entregas pendientes..."
            1 -> "1 pedido en camino."
            else -> "$entregasEnCurso pedidos en camino."
        }

        val detener = PendingIntent.getService(
            context,
            0,
            Intent(context, SeguimientoPedidosService::class.java)
                .setAction(SeguimientoPedidosService.ACCION_DETENER),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CANAL_SEGUIMIENTO)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Seguimiento de pedidos")
            .setContentText(texto)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(abrirListaPedidos(context))
            .addAction(0, "Detener seguimiento", detener)
            .build()
    }

    /** Avisa que el pedido salió a reparto. */
    fun mostrarEnCamino(context: Context, entrega: EstadoEntrega) {

        val repartidor = entrega.repartidor?.let { " con $it" } ?: ""

        mostrarPedido(
            context = context,
            idPedido = entrega.idPedido,
            titulo = "Pedido #${entrega.idPedido} en camino",
            texto = "El pedido de ${entrega.cliente} va en camino$repartidor."
        )
    }

    /** Avisa que el pedido llegó a su destino. */
    fun mostrarLlegada(context: Context, entrega: EstadoEntrega) {

        mostrarPedido(
            context = context,
            idPedido = entrega.idPedido,
            titulo = "Pedido #${entrega.idPedido} entregado",
            texto = "El pedido de ${entrega.cliente} llegó a su destino."
        )
    }

    /** Avisa que el repartidor está por llegar (semana 9). */
    fun mostrarEntregaProxima(context: Context, entrega: EstadoEntrega) {

        mostrarPedido(
            context = context,
            idPedido = entrega.idPedido,
            titulo = "Pedido #${entrega.idPedido} por llegar",
            texto = "El repartidor está cerca. ${entrega.cliente}, prepárate para recibirlo."
        )
    }

    /**
     * Muestra un aviso automático calculado por
     * [com.example.pizzeriaapp.datos.avisos.ReglasNotificacion].
     */
    fun mostrarAviso(context: Context, aviso: Aviso) {

        val idPedido = aviso.idPedido

        if (aviso.tipo == TipoAviso.ESTADO_PEDIDO && idPedido != null) {
            mostrarPedido(context, idPedido, aviso.titulo, aviso.texto)
            return
        }

        val id = if (aviso.tipo == TipoAviso.PROMOCION) ID_PROMOCION else ID_STOCK_BAJO

        val notificacion = NotificationCompat.Builder(context, CANAL_AVISOS)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
            .setCategory(
                if (aviso.tipo == TipoAviso.PROMOCION) NotificationCompat.CATEGORY_PROMO
                else NotificationCompat.CATEGORY_STATUS
            )
            .setAutoCancel(true)
            .build()

        publicar(context, id, notificacion)
    }

    /**
     * Envía el código de recuperación como notificación (en una app real
     * llegaría por correo).
     *
     * @return `false` si no se pudo mostrar (por ejemplo, sin permiso); la
     * pantalla entonces lo muestra en un diálogo.
     */
    fun mostrarCodigoRecuperacion(
        context: Context,
        codigo: String,
        minutosValidez: Long
    ): Boolean {

        val texto = "Tu código para PizzeriaApp es $codigo. Vence en $minutosValidez minutos. " +
                "No lo compartas con nadie."

        val notificacion = NotificationCompat.Builder(context, CANAL_CUENTA)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Código de recuperación")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setTimeoutAfter(minutosValidez * 60_000L)
            .setAutoCancel(true)
            .build()

        return publicar(context, ID_CODIGO_RECUPERACION, notificacion)
    }

    /** Informa cuántos pedidos se sincronizaron. */
    fun mostrarSincronizacion(
        context: Context,
        resultado: ResultadoSincronizacion
    ) {

        val texto = if (resultado.sincronizados == 0) {
            "Wi-Fi conectado. Los ${resultado.totalPedidos} pedidos ya estaban sincronizados."
        } else {
            "Wi-Fi conectado. Se sincronizaron ${resultado.sincronizados} " +
                    "de ${resultado.totalPedidos} pedidos."
        }

        val notificacion = NotificationCompat.Builder(context, CANAL_SINCRONIZACION)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Pedidos sincronizados")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setAutoCancel(true)
            .setContentIntent(abrirListaPedidos(context))
            .build()

        publicar(context, ID_SINCRONIZACION, notificacion)
    }

    /** Identificador de la notificación de un pedido. */
    fun idNotificacionPedido(idPedido: Int): Int = BASE_ID_PEDIDO + idPedido

    private fun mostrarPedido(
        context: Context,
        idPedido: Int,
        titulo: String,
        texto: String
    ) {

        // Intent implícito con el enlace del pedido, limitado a esta app:
        // lo atiende el intent filter de ConfirmacionPedidoActivity.
        val abrirPedido = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(EnlacesPedido.crearEnlace(idPedido))
        ).setPackage(context.packageName)

        val pendiente = PendingIntent.getActivity(
            context,
            idPedido,
            abrirPedido,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificacion = NotificationCompat.Builder(context, CANAL_PEDIDOS)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendiente)
            .build()

        publicar(context, idNotificacionPedido(idPedido), notificacion)
    }

    private fun abrirListaPedidos(context: Context): PendingIntent {

        val intent = Intent(
            context,
            com.example.pizzeriaapp.actividades.PedidosActivity::class.java
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    // El permiso se revisa en puedeNotificar() antes de publicar.
    @SuppressLint("MissingPermission")
    private fun publicar(
        context: Context,
        id: Int,
        notificacion: Notification
    ): Boolean {

        if (!puedeNotificar(context)) return false

        return try {
            NotificationManagerCompat.from(context).notify(id, notificacion)
            true
        } catch (e: SecurityException) {
            // El usuario quitó el permiso mientras la app trabajaba.
            false
        }
    }
}
