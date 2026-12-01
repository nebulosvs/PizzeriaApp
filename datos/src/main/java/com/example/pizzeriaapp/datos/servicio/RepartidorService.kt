package com.example.pizzeriaapp.datos.servicio

import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.utilidades.Validaciones

class RepartidorService(
    repartidoresIniciales: List<Repartidor>
) {

    private val repartidores =
        repartidoresIniciales.toList()

    private val asignaciones =
        mutableMapOf<Int, Repartidor>()

    fun obtenerRepartidores(): List<Repartidor> {
        return repartidores.toList()
    }

    fun obtenerRepartidoresDisponibles(
        zona: String
    ): List<Repartidor> {

        val zonaNormalizada =
            Validaciones.normalizarIdentidad(zona)

        return repartidores.filter {

            it.disponible &&
                    Validaciones.normalizarIdentidad(
                        it.zonaReparto
                    ) == zonaNormalizada
        }
    }


    fun asignarRepartidor(
        pedido: Pedido,
        zona: String
    ): Repartidor? {

        val idPedido = requireNotNull(pedido.idPedido) {
            "El pedido debe estar registrado."
        }

        require(pedido.estado == "Listo") {
            "El pedido debe estar listo para su entrega."
        }

        require(idPedido !in asignaciones) {
            "El pedido ya tiene un repartidor asignado."
        }

        val zonaCliente = pedido.cliente.comuna.nombre

        require(
            Validaciones.normalizarIdentidad(zona) ==
                    Validaciones.normalizarIdentidad(zonaCliente)
        ) {
            "La zona de reparto debe corresponder a la comuna del cliente: $zonaCliente."
        }

        val repartidor = obtenerRepartidoresDisponibles(
            zonaCliente
        ).firstOrNull() ?: return null

        repartidor.asignarEntrega()

        pedido.cambiarEstado("En camino")

        asignaciones[idPedido] = repartidor

        return repartidor
    }


    fun obtenerRepartidorAsignado(
        idPedido: Int
    ): Repartidor? {

        return asignaciones[idPedido]
    }

    fun finalizarEntrega(pedido: Pedido) {

        val idPedido = requireNotNull(pedido.idPedido) {
            "El pedido debe estar registrado."
        }

        require(pedido.estado == "En camino") {
            "El pedido no está en camino."
        }

        val repartidor = requireNotNull(
            asignaciones[idPedido]
        ) {
            "El pedido no tiene un repartidor asignado."
        }

        pedido.cambiarEstado("Entregado")

        repartidor.finalizarEntrega()

        asignaciones.remove(idPedido)
    }
}