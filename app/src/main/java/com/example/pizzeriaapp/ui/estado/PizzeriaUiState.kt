
package com.example.pizzeriaapp.ui.estado

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria

data class PizzeriaUiState(

    val cargando: Boolean = true,

    val progreso: Float = 0f,

    val mensajeCarga: String = "Cargando información...",

    val mensajeExito: String? = null,

    val mensajeError: String? = null,

    val clientes: List<Cliente> = emptyList(),

    val productos: List<Producto> = emptyList(),

    val pedidos: List<Pedido> = emptyList(),

    val repartidores: List<Repartidor> = emptyList(),

    val inventario: Map<String, Int> = emptyMap(),

    val zonasReparto: List<String> = emptyList(),

    val asignaciones: Map<Int, String> = emptyMap(),

    val resumen: ResumenPizzeria = ResumenPizzeria(
        totalClientes = 0,
        totalPedidos = 0,
        ultimoCliente = null,
        pedidosPendientes = 0,
        pedidosCompletados = 0,
        pedidosCancelados = 0,
        pedidosRechazados = 0,
        totalVentas = 0.0
    ),

    val borradores: List<BorradorPedidoUi> = emptyList()
)
