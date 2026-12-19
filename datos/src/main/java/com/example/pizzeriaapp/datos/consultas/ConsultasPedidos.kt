package com.example.pizzeriaapp.datos.consultas

import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.utilidades.Validaciones
import java.time.LocalDate

/** Criterios para ordenar la lista de pedidos (semana 9). */
enum class OrdenPedidos(val nombre: String) {
    MAS_RECIENTES("Más recientes"),
    MAS_ANTIGUOS("Más antiguos"),
    MAYOR_TOTAL("Mayor total"),
    MENOR_TOTAL("Menor total"),
    CLIENTE_A_Z("Cliente A-Z"),
    ESTADO("Estado");

    override fun toString(): String = nombre
}

/**
 * Filtro combinado de pedidos. Cada criterio `null` (o vacío) no filtra.
 *
 * @property texto busca en el número de pedido, el nombre y el correo del
 * cliente y los productos, sin distinguir mayúsculas ni tildes.
 */
data class FiltroPedidos(
    val texto: String = "",
    val estados: Set<String> = emptySet(),
    val tamano: TamanoPizza? = null,
    val comuna: Comuna? = null,
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null,
    val totalMinimo: Double? = null,
    val orden: OrdenPedidos = OrdenPedidos.MAS_RECIENTES
) {

    /** Cantidad de criterios activos (sin contar el orden). */
    val criteriosActivos: Int
        get() = listOf(
            texto.isNotBlank(),
            estados.isNotEmpty(),
            tamano != null,
            comuna != null,
            desde != null || hasta != null,
            totalMinimo != null
        ).count { it }
}

/**
 * Búsqueda, filtros avanzados y orden de pedidos. Son funciones puras: no
 * cambian la lista original y se prueban con JUnit.
 */
object ConsultasPedidos {

    /** Orden en que se muestran los estados al ordenar por estado. */
    private val ORDEN_ESTADOS = listOf(
        "En preparación", "Listo", "En camino", "Entregado", "Cancelado", "Rechazado"
    )

    fun aplicar(pedidos: List<Pedido>, filtro: FiltroPedidos): List<Pedido> {

        if (filtro.desde != null && filtro.hasta != null) {
            require(!filtro.hasta.isBefore(filtro.desde)) {
                "La fecha final no puede ser anterior a la inicial."
            }
        }

        val termino = sinTildes(Validaciones.normalizarIdentidad(filtro.texto))

        val filtrados = pedidos.filter { pedido ->

            (termino.isEmpty() || coincideTexto(pedido, termino)) &&
                    (filtro.estados.isEmpty() || pedido.estado in filtro.estados) &&
                    (filtro.tamano == null || pedido.tamano == filtro.tamano) &&
                    (filtro.comuna == null || pedido.cliente.comuna == filtro.comuna) &&
                    (filtro.desde == null || !pedido.fechaPedido.isBefore(filtro.desde)) &&
                    (filtro.hasta == null || !pedido.fechaPedido.isAfter(filtro.hasta)) &&
                    (filtro.totalMinimo == null || pedido.calcularTotal() >= filtro.totalMinimo)
        }

        return ordenar(filtrados, filtro.orden)
    }

    fun ordenar(pedidos: List<Pedido>, orden: OrdenPedidos): List<Pedido> {

        val porId = compareBy<Pedido> { it.idPedido ?: 0 }

        return when (orden) {
            OrdenPedidos.MAS_RECIENTES ->
                pedidos.sortedWith(compareByDescending<Pedido> { it.fechaPedido }.then(porId.reversed()))

            OrdenPedidos.MAS_ANTIGUOS ->
                pedidos.sortedWith(compareBy<Pedido> { it.fechaPedido }.then(porId))

            OrdenPedidos.MAYOR_TOTAL ->
                pedidos.sortedWith(compareByDescending<Pedido> { it.calcularTotal() }.then(porId))

            OrdenPedidos.MENOR_TOTAL ->
                pedidos.sortedWith(compareBy<Pedido> { it.calcularTotal() }.then(porId))

            OrdenPedidos.CLIENTE_A_Z ->
                pedidos.sortedWith(compareBy<Pedido> { sinTildes(it.cliente.nombre.lowercase()) }.then(porId))

            OrdenPedidos.ESTADO ->
                pedidos.sortedWith(compareBy<Pedido> { ORDEN_ESTADOS.indexOf(it.estado) }.then(porId))
        }
    }

    /** Cuántos pedidos hay en cada estado, en el orden habitual. */
    fun contarPorEstado(pedidos: List<Pedido>): Map<String, Int> {

        val conteo = pedidos.groupingBy { it.estado }.eachCount()

        return ORDEN_ESTADOS.associateWith { conteo[it] ?: 0 }
    }

    private fun coincideTexto(pedido: Pedido, termino: String): Boolean {

        val campos = buildList {
            add(pedido.idPedido?.toString() ?: "")
            add("#${pedido.idPedido ?: ""}")
            add(pedido.cliente.nombre)
            add(pedido.cliente.correo)
            addAll(pedido.productos.map { it.nombre })
        }

        return campos.any { sinTildes(it.lowercase()).contains(termino) }
    }
}

/** Quita tildes y diéresis para comparar textos en español. */
internal fun sinTildes(texto: String): String {

    val normalizado = java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)

    return normalizado.replace(Regex("\\p{Mn}+"), "")
}
