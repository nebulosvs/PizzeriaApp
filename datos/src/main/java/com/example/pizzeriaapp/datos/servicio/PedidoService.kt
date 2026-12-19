package com.example.pizzeriaapp.datos.servicio

import com.example.pizzeriaapp.datos.modelo.Pedido
import java.time.LocalDate

class PedidoService {

    private val pedidos = mutableListOf<Pedido>()

    private var siguienteId = 1

    fun registrarPedido(pedido: Pedido): Pedido {

        require(pedido.idPedido == null) {
            "El pedido ya tiene un identificador asignado."
        }

        val nuevoPedido = pedido.asignarIdentificador(
            siguienteId
        )

        pedidos.add(nuevoPedido)

        siguienteId++

        return nuevoPedido
    }

    fun buscarPedidoPorId(id: Int): Pedido? {
        return pedidos.find {
            it.idPedido == id
        }
    }

    /** Quita el pedido de la lista. Devuelve `false` si no existía. */
    fun eliminarPedido(id: Int): Boolean {
        return pedidos.removeIf { it.idPedido == id }
    }

    fun obtenerPedidos(): List<Pedido> {
        return pedidos.toList()
    }

    fun obtenerPedidosDelDia(
        fecha: LocalDate = LocalDate.now()
    ): List<Pedido> {

        return pedidos.filter {
            it.fechaPedido == fecha
        }
    }

    fun obtenerPedidosCompletados(): List<Pedido> {
        return pedidos.filter {
            it.estado == "Entregado"
        }
    }

    fun obtenerPedidosPendientes(): List<Pedido> {
        return pedidos.filter {
            it.estado in setOf(
                "En preparación",
                "Listo",
                "En camino"
            )
        }
    }

    fun obtenerPedidosCancelados(): List<Pedido> {
        return pedidos.filter {
            it.estado == "Cancelado"
        }
    }

    fun obtenerPedidosRechazados(): List<Pedido> {
        return pedidos.filter {
            it.estado == "Rechazado"
        }
    }

    fun obtenerResumenEstados(): Map<String, Int> {

        return linkedMapOf(
            "Pendientes" to obtenerPedidosPendientes().size,
            "Completados" to obtenerPedidosCompletados().size,
            "Cancelados" to obtenerPedidosCancelados().size,
            "Rechazados" to obtenerPedidosRechazados().size
        )
    }

    fun calcularTotalVentas(): Double {

        return obtenerPedidosCompletados().sumOf {
            it.calcularTotal()
        }
    }
}