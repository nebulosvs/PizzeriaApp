package com.example.pizzeriaapp.datos.modelo

data class ResumenPizzeria(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String?,
    val pedidosPendientes: Int,
    val pedidosCompletados: Int,
    val pedidosCancelados: Int,
    val pedidosRechazados: Int,
    val totalVentas: Double
)
