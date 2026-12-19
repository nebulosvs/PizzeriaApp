package com.example.pizzeriaapp.datos.consultas

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.utilidades.Validaciones

/** Criterios para ordenar la lista de clientes (semana 9). */
enum class OrdenClientes(val nombre: String) {
    NOMBRE_A_Z("Nombre A-Z"),
    NOMBRE_Z_A("Nombre Z-A"),
    MAS_PEDIDOS("Más pedidos"),
    MAYOR_GASTO("Mayor gasto");

    override fun toString(): String = nombre
}

/** Filtro de clientes; cada criterio vacío o `null` no filtra. */
data class FiltroClientes(
    val texto: String = "",
    val comuna: Comuna? = null,
    val soloConPedidosEnCurso: Boolean = false,
    val orden: OrdenClientes = OrdenClientes.NOMBRE_A_Z
)

/** Cliente con los datos de su historial de compras. */
data class ClienteConHistorial(
    val cliente: Cliente,
    val pedidos: List<Pedido>
) {
    val totalPedidos: Int get() = pedidos.size

    val pedidosEnCurso: Int
        get() = pedidos.count { it.estado in Pedido.ESTADOS_ACTIVOS }

    /** Suma de los pedidos entregados. */
    val totalGastado: Double
        get() = pedidos.filter { it.estado == "Entregado" }.sumOf { it.calcularTotal() }
}

/** Búsqueda, filtros y orden de clientes, como funciones puras. */
object ConsultasClientes {

    /** Une cada cliente con sus pedidos (por correo). */
    fun conHistorial(clientes: List<Cliente>, pedidos: List<Pedido>): List<ClienteConHistorial> {

        val porCorreo = pedidos.groupBy { it.cliente.correo }

        return clientes.map { ClienteConHistorial(it, porCorreo[it.correo].orEmpty()) }
    }

    fun aplicar(
        clientes: List<ClienteConHistorial>,
        filtro: FiltroClientes
    ): List<ClienteConHistorial> {

        val termino = sinTildes(Validaciones.normalizarIdentidad(filtro.texto))

        val filtrados = clientes.filter { item ->

            val c = item.cliente

            val coincide = termino.isEmpty() ||
                    listOf(c.nombre, c.correo, c.contacto, c.direccion, c.preferencias)
                        .any { sinTildes(it.lowercase()).contains(termino) }

            coincide &&
                    (filtro.comuna == null || c.comuna == filtro.comuna) &&
                    (!filtro.soloConPedidosEnCurso || item.pedidosEnCurso > 0)
        }

        val porNombre = compareBy<ClienteConHistorial> { sinTildes(it.cliente.nombre.lowercase()) }

        return when (filtro.orden) {
            OrdenClientes.NOMBRE_A_Z -> filtrados.sortedWith(porNombre)
            OrdenClientes.NOMBRE_Z_A -> filtrados.sortedWith(porNombre.reversed())
            OrdenClientes.MAS_PEDIDOS ->
                filtrados.sortedWith(compareByDescending<ClienteConHistorial> { it.totalPedidos }.then(porNombre))
            OrdenClientes.MAYOR_GASTO ->
                filtrados.sortedWith(compareByDescending<ClienteConHistorial> { it.totalGastado }.then(porNombre))
        }
    }
}
