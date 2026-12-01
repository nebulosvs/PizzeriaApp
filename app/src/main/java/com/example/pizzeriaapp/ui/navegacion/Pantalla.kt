package com.example.pizzeriaapp.ui.navegacion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class Pantalla(
    val titulo: String,
    val icono: ImageVector
) {
    INICIO("Inicio", Icons.Default.Home),
    CLIENTES("Clientes", Icons.Default.People),
    PRODUCTOS("Productos", Icons.Default.LocalPizza),
    NUEVO_PEDIDO("Nuevo pedido", Icons.Default.ShoppingCart),
    PEDIDOS("Pedidos", Icons.Default.ReceiptLong),
    INVENTARIO("Inventario", Icons.Default.Inventory2),
    REPARTIDORES("Repartidores", Icons.Default.DeliveryDining)
}
