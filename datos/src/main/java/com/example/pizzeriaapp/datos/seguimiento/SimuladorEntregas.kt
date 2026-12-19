package com.example.pizzeriaapp.datos.seguimiento

/**
 * Datos mínimos de un pedido que necesita el seguimiento de entregas.
 *
 * @property idPedido identificador del pedido.
 * @property cliente nombre del cliente que recibe el pedido.
 * @property estado estado actual del pedido ("En camino", "Entregado", etc.).
 * @property repartidor nombre del repartidor asignado, si existe.
 */
data class EstadoEntrega(
    val idPedido: Int,
    val cliente: String,
    val estado: String,
    val repartidor: String? = null
)

/**
 * Acción que el servicio de seguimiento debe ejecutar después de evaluar
 * los pedidos.
 */
sealed interface AccionEntrega {

    /** Pedido al que se refiere la acción. */
    val entrega: EstadoEntrega

    /** Avisar al cliente que su pedido va en camino. */
    data class NotificarEnCamino(override val entrega: EstadoEntrega) : AccionEntrega

    /** Falta poco para la llegada: avisar al cliente que se prepare (semana 9). */
    data class NotificarProximo(override val entrega: EstadoEntrega) : AccionEntrega

    /** El tiempo simulado terminó: marcar el pedido como entregado. */
    data class CompletarEntrega(override val entrega: EstadoEntrega) : AccionEntrega

    /** Avisar al cliente que su pedido llegó. */
    data class NotificarLlegada(override val entrega: EstadoEntrega) : AccionEntrega
}

/**
 * Lógica del servicio en segundo plano `SeguimientoPedidosService`.
 *
 * El servicio llama a [evaluar] una vez por segundo con el estado de los
 * pedidos. El simulador recuerda cuándo empezó cada entrega y decide qué
 * notificar:
 *
 * 1. Un pedido que aparece "En camino" genera [AccionEntrega.NotificarEnCamino].
 * 2. Cuando pasa [duracionEntregaMs], genera [AccionEntrega.CompletarEntrega]
 *    (el servicio marca el pedido como entregado).
 * 3. Cuando un pedido seguido pasa a "Entregado" (por el servicio o porque
 *    alguien finalizó la entrega a mano), genera
 *    [AccionEntrega.NotificarLlegada].
 *
 * 4. Si se indicó [avisoProximo], cuando el avance llega a esa fracción
 *    genera una sola vez [AccionEntrega.NotificarProximo] ("tu pedido está
 *    por llegar").
 *
 * No depende de Android, así que se prueba con JUnit controlando el reloj.
 *
 * @param duracionEntregaMs tiempo simulado de viaje del repartidor.
 * @param avisoProximo fracción del viaje (entre 0 y 1, sin incluir los
 * extremos) en que se avisa que la entrega está próxima; `null` para no
 * avisar.
 */
class SimuladorEntregas(
    val duracionEntregaMs: Long = DURACION_POR_DEFECTO_MS,
    val avisoProximo: Float? = null
) {

    init {
        require(duracionEntregaMs > 0) {
            "La duración de la entrega debe ser positiva."
        }

        require(avisoProximo == null || (avisoProximo > 0f && avisoProximo < 1f)) {
            "El aviso de entrega próxima debe estar entre 0 y 1."
        }
    }

    /** Entregas que ya recibieron el aviso de llegada próxima. */
    private val avisadas = mutableSetOf<Int>()

    /** Momento (en milisegundos) en que comenzó cada entrega seguida. */
    private val inicios = linkedMapOf<Int, Long>()

    /**
     * Evalúa los [pedidos] en el instante [ahoraMs] y devuelve las acciones
     * que corresponden, en orden.
     */
    @Synchronized
    fun evaluar(
        pedidos: List<EstadoEntrega>,
        ahoraMs: Long
    ): List<AccionEntrega> {

        val acciones = mutableListOf<AccionEntrega>()

        val porId = pedidos.associateBy { it.idPedido }

        // Pedidos seguidos que dejaron de estar en camino.
        val terminados = inicios.keys.filter { id ->
            porId[id]?.estado != ESTADO_EN_CAMINO
        }

        terminados.forEach { id ->

            val pedido = porId[id]

            if (pedido?.estado == ESTADO_ENTREGADO) {
                acciones.add(AccionEntrega.NotificarLlegada(pedido))
            }

            inicios.remove(id)
            avisadas.remove(id)
        }

        // Pedidos en camino: nuevos o con el tiempo cumplido.
        pedidos
            .filter { it.estado == ESTADO_EN_CAMINO }
            .forEach { pedido ->

                val inicio = inicios[pedido.idPedido]

                if (inicio == null) {

                    inicios[pedido.idPedido] = ahoraMs
                    acciones.add(AccionEntrega.NotificarEnCamino(pedido))

                } else if (ahoraMs - inicio >= duracionEntregaMs) {

                    acciones.add(AccionEntrega.CompletarEntrega(pedido))

                } else if (debeAvisarProximo(pedido.idPedido, ahoraMs - inicio)) {

                    avisadas.add(pedido.idPedido)
                    acciones.add(AccionEntrega.NotificarProximo(pedido))
                }
            }

        return acciones
    }

    private fun debeAvisarProximo(idPedido: Int, transcurridoMs: Long): Boolean {

        val umbral = avisoProximo ?: return false

        if (idPedido in avisadas) return false

        return transcurridoMs >= (duracionEntregaMs * umbral).toLong()
    }

    /**
     * Avance de la entrega [idPedido] entre 0 y 1, o `null` si no se está
     * siguiendo.
     */
    @Synchronized
    fun progreso(idPedido: Int, ahoraMs: Long): Float? {

        val inicio = inicios[idPedido] ?: return null

        val transcurrido = (ahoraMs - inicio).coerceAtLeast(0L)

        return (transcurrido.toFloat() / duracionEntregaMs).coerceIn(0f, 1f)
    }

    /** Avance de todas las entregas seguidas, por identificador de pedido. */
    @Synchronized
    fun progresos(ahoraMs: Long): Map<Int, Float> {

        return inicios.keys.associateWith { id ->
            progreso(id, ahoraMs) ?: 0f
        }
    }

    /** Segundos que faltan para completar la entrega [idPedido]. */
    @Synchronized
    fun segundosRestantes(idPedido: Int, ahoraMs: Long): Long? {

        val inicio = inicios[idPedido] ?: return null

        val restante = duracionEntregaMs - (ahoraMs - inicio)

        return (restante.coerceAtLeast(0L) + 999L) / 1000L
    }

    /** Indica si hay al menos un pedido en camino en [pedidos]. */
    fun hayEntregasPendientes(pedidos: List<EstadoEntrega>): Boolean {
        return pedidos.any { it.estado == ESTADO_EN_CAMINO }
    }

    /** Cantidad de entregas que se están siguiendo. */
    @Synchronized
    fun entregasSeguidas(): Int = inicios.size

    companion object {

        /** Duración simulada por defecto: 30 segundos. */
        const val DURACION_POR_DEFECTO_MS = 30_000L

        /** Fracción del viaje en que la app avisa "tu pedido está por llegar". */
        const val AVISO_PROXIMO_POR_DEFECTO = 0.75f

        const val ESTADO_EN_CAMINO = "En camino"
        const val ESTADO_ENTREGADO = "Entregado"
    }
}
