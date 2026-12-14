package com.example.pizzeriaapp.datos.persistencia

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Operación que modificó el estado de la pizzería.
 *
 * El repositorio guarda cada operación exitosa como un evento en un
 * [AlmacenEventos]. Al abrir la aplicación, los eventos se vuelven a aplicar
 * en orden y así se reconstruyen clientes, pedidos, inventario y
 * repartidores exactamente como estaban (técnica de *event sourcing*).
 *
 * Cada evento se guarda como una línea de texto mediante [codificar] y se
 * recupera con [decodificar].
 */
sealed class EventoPizzeria {

    /** Nombre corto del tipo de evento, usado al codificar. */
    abstract val tipo: String

    /** Campos del evento, en el orden en que se codifican. */
    protected abstract fun campos(): List<String>

    /**
     * Convierte el evento en una línea de texto. Cada campo se codifica en
     * formato URL, por lo que el separador `|` nunca aparece dentro de un campo.
     */
    fun codificar(): String {

        return (listOf(tipo) + campos()).joinToString(SEPARADOR) {
            codificarCampo(it)
        }
    }

    /** Se registró un cliente nuevo. */
    data class ClienteRegistrado(
        val nombre: String,
        val contacto: String,
        val direccion: String,
        val correo: String,
        val comuna: String
    ) : EventoPizzeria() {

        override val tipo = TIPO_CLIENTE

        override fun campos() = listOf(nombre, contacto, direccion, correo, comuna)
    }

    /**
     * Se registró un pedido (aceptado o rechazado por stock). Se guardan los
     * datos de entrada para repetir exactamente la misma operación.
     */
    data class PedidoRegistrado(
        val correoCliente: String,
        val productos: List<String>,
        val categorias: List<String>,
        val cantidades: List<Int>,
        val fechaPedido: String,
        val inicioPromocion: String?,
        val finPromocion: String?
    ) : EventoPizzeria() {

        init {
            require(productos.size == categorias.size && productos.size == cantidades.size) {
                "Los productos, categorías y cantidades deben coincidir."
            }
        }

        override val tipo = TIPO_PEDIDO

        override fun campos() = listOf(
            correoCliente,
            codificarLista(productos),
            codificarLista(categorias),
            codificarLista(cantidades.map { it.toString() }),
            fechaPedido,
            inicioPromocion ?: "",
            finPromocion ?: ""
        )
    }

    /** El pedido [idPedido] pasó a "Listo". */
    data class PedidoListo(val idPedido: Int) : EventoPizzeria() {

        override val tipo = TIPO_LISTO

        override fun campos() = listOf(idPedido.toString())
    }

    /** El pedido [idPedido] fue cancelado y su stock devuelto. */
    data class PedidoCancelado(val idPedido: Int) : EventoPizzeria() {

        override val tipo = TIPO_CANCELADO

        override fun campos() = listOf(idPedido.toString())
    }

    /** Se asignó un repartidor de [zona] al pedido [idPedido]. */
    data class RepartidorAsignado(
        val idPedido: Int,
        val zona: String
    ) : EventoPizzeria() {

        override val tipo = TIPO_ASIGNADO

        override fun campos() = listOf(idPedido.toString(), zona)
    }

    /** El pedido [idPedido] fue entregado al cliente. */
    data class EntregaFinalizada(val idPedido: Int) : EventoPizzeria() {

        override val tipo = TIPO_ENTREGADO

        override fun campos() = listOf(idPedido.toString())
    }

    companion object {

        private const val SEPARADOR = "|"
        private const val SEPARADOR_LISTA = ","
        private const val CODIFICACION = "UTF-8"

        const val TIPO_CLIENTE = "CLIENTE"
        const val TIPO_PEDIDO = "PEDIDO"
        const val TIPO_LISTO = "LISTO"
        const val TIPO_CANCELADO = "CANCELADO"
        const val TIPO_ASIGNADO = "ASIGNADO"
        const val TIPO_ENTREGADO = "ENTREGADO"

        /**
         * Reconstruye un evento a partir de la línea creada por [codificar].
         *
         * @throws IllegalArgumentException si la línea no tiene un formato válido.
         */
        fun decodificar(texto: String): EventoPizzeria {

            require(texto.isNotBlank()) {
                "El evento está vacío."
            }

            val partes = texto.split(SEPARADOR).map { decodificarCampo(it) }

            val tipo = partes.first()
            val campos = partes.drop(1)

            fun entero(indice: Int): Int {
                return requireNotNull(campos.getOrNull(indice)?.toIntOrNull()) {
                    "El evento $tipo tiene un número inválido."
                }
            }

            fun texto(indice: Int): String {
                return requireNotNull(campos.getOrNull(indice)) {
                    "Al evento $tipo le faltan datos."
                }
            }

            return when (tipo) {

                TIPO_CLIENTE -> ClienteRegistrado(
                    nombre = texto(0),
                    contacto = texto(1),
                    direccion = texto(2),
                    correo = texto(3),
                    comuna = texto(4)
                )

                TIPO_PEDIDO -> PedidoRegistrado(
                    correoCliente = texto(0),
                    productos = decodificarLista(texto(1)),
                    categorias = decodificarLista(texto(2)),
                    cantidades = decodificarLista(texto(3)).map {
                        requireNotNull(it.toIntOrNull()) {
                            "La cantidad del pedido no es válida."
                        }
                    },
                    fechaPedido = texto(4),
                    inicioPromocion = texto(5).ifEmpty { null },
                    finPromocion = texto(6).ifEmpty { null }
                )

                TIPO_LISTO -> PedidoListo(entero(0))

                TIPO_CANCELADO -> PedidoCancelado(entero(0))

                TIPO_ASIGNADO -> RepartidorAsignado(entero(0), texto(1))

                TIPO_ENTREGADO -> EntregaFinalizada(entero(0))

                else -> throw IllegalArgumentException(
                    "Tipo de evento desconocido: $tipo"
                )
            }
        }

        private fun codificarCampo(valor: String): String =
            URLEncoder.encode(valor, CODIFICACION)

        private fun decodificarCampo(valor: String): String =
            URLDecoder.decode(valor, CODIFICACION)

        private fun codificarLista(valores: List<String>): String =
            valores.joinToString(SEPARADOR_LISTA) { codificarCampo(it) }

        private fun decodificarLista(valor: String): List<String> {

            if (valor.isEmpty()) return emptyList()

            return valor.split(SEPARADOR_LISTA).map { decodificarCampo(it) }
        }
    }
}
