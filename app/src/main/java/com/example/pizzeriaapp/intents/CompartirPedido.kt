package com.example.pizzeriaapp.intents

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.utilidades.EnlacesPedido

/**
 * Intents implícitos para compartir un pedido.
 *
 * Un intent implícito no nombra una Activity: describe una acción
 * (enviar texto, escribir un correo) y Android ofrece las apps que pueden
 * hacerla. El texto incluye el enlace del pedido; al abrirlo en un
 * teléfono con PizzeriaApp instalada, el intent filter de
 * [com.example.pizzeriaapp.actividades.ConfirmacionPedidoActivity] abre la app.
 */
object CompartirPedido {

    /** `ACTION_SEND` con texto plano: WhatsApp, Mensajes, Gmail, etc. */
    fun intentTexto(pedido: Pedido, repartidor: String? = null): Intent {

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, ExportadorPedidos.asuntoParaCompartir(pedido))
            putExtra(Intent.EXTRA_TEXT, texto(pedido, repartidor))
        }
    }

    /** `ACTION_SENDTO` con `mailto:`: solo aparecen apps de correo. */
    fun intentCorreo(pedido: Pedido, repartidor: String? = null): Intent {

        val destinatario = pedido.cliente.correo

        return Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(destinatario))
            putExtra(Intent.EXTRA_SUBJECT, ExportadorPedidos.asuntoParaCompartir(pedido))
            putExtra(Intent.EXTRA_TEXT, texto(pedido, repartidor))
        }
    }

    /**
     * Abre el selector de Android para compartir el pedido.
     * @return `false` si ninguna app puede recibirlo.
     */
    fun compartir(context: Context, pedido: Pedido, repartidor: String? = null): Boolean {

        val selector = Intent.createChooser(
            intentTexto(pedido, repartidor),
            "Compartir pedido #${pedido.idPedido}"
        )

        return iniciar(context, selector)
    }

    /**
     * Abre la app de correo con el pedido listo para enviar al cliente.
     * @return `false` si no hay app de correo.
     */
    fun enviarCorreo(context: Context, pedido: Pedido, repartidor: String? = null): Boolean {
        return iniciar(context, intentCorreo(pedido, repartidor))
    }

    private fun texto(pedido: Pedido, repartidor: String?): String {

        val enlace = pedido.idPedido?.let { EnlacesPedido.crearEnlaceWeb(it) }

        return ExportadorPedidos.textoParaCompartir(pedido, repartidor, enlace)
    }

    private fun iniciar(context: Context, intent: Intent): Boolean {

        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
