package com.example.pizzeriaapp.ui.estado

import com.example.pizzeriaapp.datos.modelo.Pedido

data class BorradorPedidoUi(
    val idTemporal: Int,
    val pedido: Pedido
)