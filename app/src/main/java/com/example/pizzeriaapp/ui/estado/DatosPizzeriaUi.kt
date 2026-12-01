package com.example.pizzeriaapp.ui.estado

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria

data class DatosPizzeriaUi(
    val clientes: List<Cliente>,
    val productos: List<Producto>,
    val pedidos: List<Pedido>,
    val repartidores: List<Repartidor>,
    val inventario: Map<String, Int>,
    val zonasReparto: List<String>,
    val asignaciones: Map<Int, String>,
    val resumen: ResumenPizzeria
)