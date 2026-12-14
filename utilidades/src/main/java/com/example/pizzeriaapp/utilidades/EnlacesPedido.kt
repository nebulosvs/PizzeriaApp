package com.example.pizzeriaapp.utilidades

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/**
 * Construye e interpreta los enlaces de confirmación de pedido.
 *
 * La aplicación declara un *intent filter* en `ConfirmacionPedidoActivity`
 * para dos formatos de enlace equivalentes:
 *
 * - Esquema propio: `pizzeriaapp://pedido/{id}`
 * - Enlace web: `https://pizzeria.example.com/pedido/{id}`
 *
 * Esta clase no depende de Android, por lo que su lógica se verifica con
 * pruebas unitarias de JUnit en el módulo `utilidades`.
 */
object EnlacesPedido {

    /** Esquema propio de la aplicación. */
    const val ESQUEMA_APP = "pizzeriaapp"

    /** Host usado con el esquema propio (`pizzeriaapp://pedido/...`). */
    const val HOST_APP = "pedido"

    /** Esquema de los enlaces web de confirmación. */
    const val ESQUEMA_WEB = "https"

    /** Dominio de ejemplo para los enlaces web de confirmación. */
    const val HOST_WEB = "pizzeria.example.com"

    /** Primer segmento de la ruta en los enlaces web. */
    const val RUTA_WEB = "pedido"

    /**
     * Crea el enlace con esquema propio para el pedido [idPedido].
     *
     * @throws IllegalArgumentException si el identificador no es positivo.
     */
    fun crearEnlace(idPedido: Int): String {

        require(Validaciones.validarId(idPedido)) {
            "El identificador del pedido debe ser positivo."
        }

        return "$ESQUEMA_APP://$HOST_APP/$idPedido"
    }

    /**
     * Crea el enlace web equivalente para el pedido [idPedido].
     *
     * @throws IllegalArgumentException si el identificador no es positivo.
     */
    fun crearEnlaceWeb(idPedido: Int): String {

        require(Validaciones.validarId(idPedido)) {
            "El identificador del pedido debe ser positivo."
        }

        return "$ESQUEMA_WEB://$HOST_WEB/$RUTA_WEB/$idPedido"
    }

    /**
     * Obtiene el identificador del pedido desde un enlace de confirmación.
     *
     * Acepta ambos formatos (esquema propio y web), sin distinguir
     * mayúsculas en el esquema ni en el host. Devuelve `null` cuando el
     * enlace no corresponde a la aplicación o el identificador no es válido.
     */
    fun extraerIdPedido(enlace: String?): Int? {

        if (enlace.isNullOrBlank()) return null

        val uri = try {
            URI(enlace.trim())
        } catch (e: URISyntaxException) {
            return null
        }

        val esquema = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null

        val segmentos = (uri.path ?: "")
            .split("/")
            .filter { it.isNotBlank() }

        return extraerIdPedido(esquema, host, segmentos)
    }

    /**
     * Variante que recibe el enlace ya separado en partes. La usa la
     * Activity con los datos de `android.net.Uri`.
     */
    fun extraerIdPedido(
        esquema: String?,
        host: String?,
        segmentosRuta: List<String>
    ): Int? {

        val esquemaNormalizado = esquema?.lowercase(Locale.ROOT)
        val hostNormalizado = host?.lowercase(Locale.ROOT)

        val textoId = when {

            esquemaNormalizado == ESQUEMA_APP &&
                    hostNormalizado == HOST_APP &&
                    segmentosRuta.size == 1 -> segmentosRuta[0]

            (esquemaNormalizado == ESQUEMA_WEB || esquemaNormalizado == "http") &&
                    hostNormalizado == HOST_WEB &&
                    segmentosRuta.size == 2 &&
                    segmentosRuta[0].lowercase(Locale.ROOT) == RUTA_WEB -> segmentosRuta[1]

            else -> null
        }

        val id = textoId?.trim()?.toIntOrNull() ?: return null

        return id.takeIf { Validaciones.validarId(it) }
    }
}
