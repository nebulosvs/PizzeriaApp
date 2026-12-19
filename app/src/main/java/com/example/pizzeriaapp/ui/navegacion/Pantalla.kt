package com.example.pizzeriaapp.ui.navegacion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Pantallas de la app. Desde la semana 8 cada una es una Activity distinta
 * y se abre con un intent explícito (ver [Navegador]). En la semana 9 se
 * agrega el historial de actividades (bitácora).
 */
enum class Pantalla(
    val titulo: String,
    val icono: ImageVector
) {
    INICIO("Inicio", Icons.Default.Home),
    RESUMEN("Resumen", Icons.Default.Dashboard),
    CLIENTES("Clientes", Icons.Default.People),
    PRODUCTOS("Productos", Icons.Default.LocalPizza),
    NUEVO_PEDIDO("Nuevo pedido", Icons.Default.ShoppingCart),
    PEDIDOS("Pedidos", Icons.Default.ReceiptLong),
    INVENTARIO("Inventario", Icons.Default.Inventory2),
    REPARTIDORES("Repartidores", Icons.Default.DeliveryDining),
    HISTORIAL("Historial de actividades", Icons.Default.History)
}
