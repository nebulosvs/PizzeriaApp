package com.example.pizzeriaapp.datos.avisos

import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.utils.ConfiguracionInventario
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import java.time.LocalDate

/** Tipo de aviso automático; cada uno usa su propio canal en Android. */
enum class TipoAviso {
    ESTADO_PEDIDO,
    PROMOCION,
    STOCK_BAJO
}

/** Aviso automático listo para mostrar como notificación. */
data class Aviso(
    val tipo: TipoAviso,
    val titulo: String,
    val texto: String,
    val idPedido: Int? = null
)

/**
 * Reglas de las notificaciones automáticas (semana 9), separadas de
 * Android para probarlas con JUnit:
 *
 * - Cambios de estado del pedido: recibido, rechazado, listo, cancelado.
 *   "En camino", "por llegar" y "entregado" los avisa el servicio de
 *   seguimiento, por eso aquí no se repiten.
 * - Ingredientes con stock bajo después de registrar un pedido.
 * - Una vez al día, la promoción vigente.
 */
object ReglasNotificacion {

    /**
     * Aviso para el cliente según el [evento] que acaba de ocurrir, o
     * `null` si ese evento no se avisa.
     *
     * @param pedido el pedido después del cambio (si el evento es de uno).
     */
    fun avisoDeEvento(evento: EventoPizzeria, pedido: Pedido?): Aviso? {

        val id = pedido?.idPedido

        val nombre = pedido?.cliente?.nombre?.substringBefore(" ")

        return when (evento) {

            is EventoPizzeria.PedidoRegistrado -> when (pedido?.estado) {

                null -> null

                "Rechazado" -> Aviso(
                    TipoAviso.ESTADO_PEDIDO,
                    "No pudimos aceptar el pedido #$id",
                    "$nombre, nos faltan ingredientes para tu pedido. Puedes elegir otra pizza.",
                    id
                )

                else -> Aviso(
                    TipoAviso.ESTADO_PEDIDO,
                    "Recibimos el pedido #$id",
                    "$nombre, tu pedido (tamaño ${pedido.tamano.nombre.lowercase()}) ya está en preparación.",
                    id
                )
            }

            is EventoPizzeria.PedidoListo -> pedido?.let {
                Aviso(
                    TipoAviso.ESTADO_PEDIDO,
                    "El pedido #$id está listo",
                    "$nombre, tu pedido salió del horno y pronto saldrá a reparto.",
                    id
                )
            }

            is EventoPizzeria.PedidoCancelado -> pedido?.let {
                Aviso(
                    TipoAviso.ESTADO_PEDIDO,
                    "El pedido #$id fue cancelado",
                    "Si no lo pediste tú, comunícate con la pizzería.",
                    id
                )
            }

            else -> null
        }
    }

    /**
     * Ingredientes que quedaron en o bajo [umbral] unidades.
     * Devuelve `null` si no hay ninguno.
     */
    fun avisoStockBajo(
        inventario: Map<String, Int>,
        umbral: Int = ConfiguracionInventario.UMBRAL_STOCK_BAJO
    ): Aviso? {

        val bajos = inventario.filterValues { it <= umbral }.toSortedMap()

        if (bajos.isEmpty()) return null

        val detalle = bajos.entries.joinToString(", ") { "${it.key} (${it.value})" }

        return Aviso(
            TipoAviso.STOCK_BAJO,
            "Queda poco stock",
            "Revisa el inventario: $detalle."
        )
    }

    /**
     * Aviso de la promoción vigente, solo si está activa [hoy] y todavía no
     * se mostró en ese día ([ultimoAviso] es la fecha del último aviso).
     */
    fun avisoPromocion(hoy: LocalDate, ultimoAviso: LocalDate?): Aviso? {

        if (!ConfiguracionPromocional.estaActiva(hoy)) return null

        if (ultimoAviso == hoy) return null

        val fin = ConfiguracionPromocional.fechaFin

        return Aviso(
            TipoAviso.PROMOCION,
            "Promoción vigente",
            "Las pizzas en promoción tienen descuento hasta el ${fin.dayOfMonth}/${fin.monthValue}. " +
                    "Además, 10% de descuento llevando más de 3 pizzas."
        )
    }
}
