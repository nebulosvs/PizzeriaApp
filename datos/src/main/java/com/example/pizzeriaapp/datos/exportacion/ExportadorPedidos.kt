package com.example.pizzeriaapp.datos.exportacion

import com.example.pizzeriaapp.datos.modelo.Pedido
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Fila de un pedido preparada para compartirse fuera de la aplicación.
 *
 * El Content Provider (`PedidosProvider`) entrega estas filas a otras
 * aplicaciones y el botón "Compartir" arma su mensaje con ellas.
 */
data class PedidoExportado(
    val idPedido: Int,
    val cliente: String,
    val correo: String,
    val telefono: String,
    val direccion: String,
    val comuna: String,
    val productos: String,
    val cantidadTotal: Int,
    val total: Double,
    val estado: String,
    val descripcionEstado: String,
    val fecha: String,
    val repartidor: String?
)

/**
 * Convierte pedidos del dominio en datos listos para exportar o compartir.
 */
object ExportadorPedidos {

    /**
     * Nombre e inicial del primer apellido ("Ana Pérez Soto" → "Ana P.").
     * Lo usa el Content Provider para no compartir el nombre completo con
     * otras apps (semana 9).
     */
    fun nombreAbreviado(nombreCompleto: String): String {

        val partes = nombreCompleto.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

        return when (partes.size) {
            0 -> ""
            1 -> partes[0]
            else -> "${partes[0]} ${partes[1].first().uppercaseChar()}."
        }
    }

    private val formatoFecha: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /**
     * Exporta un pedido registrado.
     *
     * @throws IllegalArgumentException si el pedido no tiene identificador.
     */
    fun exportar(
        pedido: Pedido,
        repartidor: String? = null
    ): PedidoExportado {

        val id = requireNotNull(pedido.idPedido) {
            "Solo se pueden exportar pedidos registrados."
        }

        return PedidoExportado(
            idPedido = id,
            cliente = pedido.cliente.nombre,
            correo = pedido.cliente.correo,
            telefono = pedido.cliente.contacto,
            direccion = pedido.cliente.direccion,
            comuna = pedido.cliente.comuna.nombre,
            productos = describirProductos(pedido),
            cantidadTotal = pedido.cantidades.sum(),
            total = pedido.calcularTotal(),
            estado = pedido.estado,
            descripcionEstado = descripcionEstado(pedido.estado),
            fecha = pedido.fechaPedido.toString(),
            repartidor = repartidor
        )
    }

    /**
     * Exporta todos los pedidos registrados, ordenados por identificador.
     *
     * @param asignaciones nombre del repartidor de cada pedido, por id.
     */
    fun exportarTodos(
        pedidos: List<Pedido>,
        asignaciones: Map<Int, String> = emptyMap()
    ): List<PedidoExportado> {

        return pedidos
            .filter { it.idPedido != null }
            .sortedBy { it.idPedido }
            .map { exportar(it, asignaciones[it.idPedido]) }
    }

    /** Lista de productos en texto: "Pepperoni x2, Cuatro Quesos x1". */
    fun describirProductos(pedido: Pedido): String {

        return pedido.productos.mapIndexed { indice, producto ->
            "${producto.nombre} x${pedido.cantidades[indice]}"
        }.joinToString(", ")
    }

    /** Descripción breve del estado, pensada para el cliente. */
    fun descripcionEstado(estado: String): String {

        return when (estado) {
            "En preparación" -> "Tu pedido se está preparando en la cocina."
            "Listo" -> "Tu pedido está listo y espera a un repartidor."
            "En camino" -> "Un repartidor va en camino a tu dirección."
            "Entregado" -> "Tu pedido fue entregado. ¡Buen provecho!"
            "Cancelado" -> "El pedido fue cancelado."
            "Rechazado" -> "El pedido fue rechazado por falta de ingredientes."
            else -> "Estado desconocido."
        }
    }

    /** Formatea un monto en pesos chilenos. */
    fun formatearMoneda(valor: Double): String {

        return NumberFormat
            .getCurrencyInstance(Locale.forLanguageTag("es-CL"))
            .format(valor)
    }

    /** Asunto del correo o mensaje al compartir un pedido. */
    fun asuntoParaCompartir(pedido: Pedido): String {
        return "Pedido #${pedido.idPedido ?: "-"} - PizzeriaApp"
    }

    /**
     * Texto que se envía al compartir un pedido con otra aplicación
     * (correo, mensajería, etc.).
     *
     * @param enlace enlace de confirmación que abre el pedido en la app.
     */
    fun textoParaCompartir(
        pedido: Pedido,
        repartidor: String? = null,
        enlace: String? = null
    ): String {

        return buildString {

            appendLine("Pedido #${pedido.idPedido ?: "sin registrar"} - PizzeriaApp")
            appendLine("Cliente: ${pedido.cliente.nombre}")
            appendLine("Dirección: ${pedido.cliente.direccion}, ${pedido.cliente.comuna.nombre}")
            appendLine("Fecha: ${pedido.fechaPedido.format(formatoFecha)}")
            appendLine("Productos: ${describirProductos(pedido)}")
            appendLine("Total: ${formatearMoneda(pedido.calcularTotal())}")
            appendLine("Estado: ${pedido.estado}. ${descripcionEstado(pedido.estado)}")

            if (repartidor != null) {
                appendLine("Repartidor: $repartidor")
            }

            if (enlace != null) {
                appendLine()
                appendLine("Ver confirmación del pedido: $enlace")
            }
        }.trimEnd()
    }
}
