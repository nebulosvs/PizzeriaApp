package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.ui.estado.ResultadoOperacion
import kotlinx.coroutines.flow.Flow

/**
 * ViewModel de consulta y actualización: lista de pedidos, historial,
 * repartidores, catálogo, inventario y confirmación de un pedido.
 *
 * Cambia el estado de los pedidos ya registrados (listo, cancelado, en
 * camino, entregado); no registra datos nuevos.
 */
class ConsultaViewModel(
    repositorio: RepositorioPizzeria = ContenedorPizzeria.repositorio,
    cambios: Flow<Long> = ContenedorPizzeria.cambios,
    cargaAnimada: Boolean = ContenedorPizzeria.marcarCargaInicial()
) : BaseViewModel(repositorio, cambios, cargaAnimada) {

    /** Busca un pedido cargado por su id. */
    fun buscarPedido(idPedido: Int): Pedido? {
        return estadoActual().pedidos.find { it.idPedido == idPedido }
    }

    /** Nombre del repartidor asignado al pedido, si tiene. */
    fun repartidorDe(idPedido: Int): String? {
        return estadoActual().asignaciones[idPedido]
    }

    fun marcarPedidoListo(id: Int) {

        ejecutarOperacion("Actualizando pedido...") {

            repositorio.marcarPedidoListo(id)

            ResultadoOperacion.Exito("Pedido #$id listo para su entrega.")
        }
    }

    fun cancelarPedido(id: Int) {

        ejecutarOperacion("Cancelando pedido...") {

            repositorio.cancelarPedido(id)

            ResultadoOperacion.Exito("Pedido #$id cancelado. Inventario actualizado.")
        }
    }

    fun asignarRepartidor(idPedido: Int) {

        ejecutarOperacion("Buscando repartidor disponible...") {

            val pedido = requireNotNull(repositorio.buscarPedidoPorId(idPedido)) {
                "El pedido no existe."
            }

            val comuna = pedido.cliente.comuna.nombre

            val repartidor = requireNotNull(repositorio.asignarRepartidor(idPedido)) {
                "No hay repartidores disponibles en $comuna."
            }

            ResultadoOperacion.Exito(
                "Repartidor ${repartidor.nombre} asignado al pedido #$idPedido."
            )
        }
    }

    /** Cambia las preferencias de entrega (solo antes de que salga a reparto). */
    fun actualizarPreferencias(idPedido: Int, preferencias: PreferenciasEntrega) {

        ejecutarOperacion("Guardando preferencias...") {

            try {
                repositorio.actualizarPreferenciasEntrega(idPedido, preferencias)
                ResultadoOperacion.Exito("Preferencias del pedido #$idPedido actualizadas.")
            } catch (e: IllegalArgumentException) {
                ResultadoOperacion.Error(e.message ?: "No se pudieron cambiar las preferencias.")
            }
        }
    }

    /**
     * Elimina un pedido. Solo se permite en preparación (devuelve el stock)
     * o ya cerrado (entregado, cancelado o rechazado).
     */
    fun eliminarPedido(idPedido: Int) {

        ejecutarOperacion("Eliminando pedido...") {

            try {
                repositorio.eliminarPedido(idPedido)
                ResultadoOperacion.Exito("Pedido #$idPedido eliminado.")
            } catch (e: IllegalStateException) {
                ResultadoOperacion.Error(e.message ?: "No se puede eliminar el pedido.")
            }
        }
    }

    fun finalizarEntrega(idPedido: Int) {

        ejecutarOperacion("Finalizando entrega...") {

            repositorio.finalizarEntrega(idPedido)

            ResultadoOperacion.Exito("Pedido #$idPedido entregado correctamente.")
        }
    }
}
