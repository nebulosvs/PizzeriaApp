package com.example.pizzeriaapp.datos.servicio

import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.utilidades.Validaciones

class InventarioService(
    inventarioInicial: Map<String, Int>
) {

    private val inventario = inventarioInicial.toMutableMap()

    init {
        require(inventario.all {
            it.key.isNotBlank() && it.value >= 0
        }) {
            "El inventario inicial contiene datos inválidos."
        }
    }

    fun obtenerInventario(): Map<String, Int> {
        return inventario.toMap()
    }

    fun obtenerStock(ingrediente: String): Int {
        return inventario[ingrediente] ?: 0
    }

    fun calcularIngredientesRequeridos(
        productos: List<Producto>,
        cantidades: List<Int>
    ): Map<String, Int> {

        require(productos.size == cantidades.size) {
            "Los productos y cantidades deben coincidir."
        }

        require(cantidades.all {
            Validaciones.validarCantidad(it)
        }) {
            "Las cantidades deben estar entre 1 y 100."
        }

        val requeridos = mutableMapOf<String, Int>()

        productos.forEachIndexed { indice, producto ->

            val cantidad = cantidades[indice]

            producto.ingredientes.forEach { (ingrediente, unidades) ->

                val total = Math.multiplyExact(
                    unidades,
                    cantidad
                )

                requeridos[ingrediente] = Math.addExact(
                    requeridos[ingrediente] ?: 0,
                    total
                )
            }
        }

        return requeridos.toMap()
    }

    fun obtenerIngredientesFaltantes(
        pedido: Pedido
    ): Map<String, Int> {

        val requeridos = calcularIngredientesRequeridos(
            pedido.productos,
            pedido.cantidades
        )

        return requeridos.mapNotNull { (ingrediente, cantidad) ->

            val disponible = obtenerStock(ingrediente)

            if (disponible < cantidad) {
                ingrediente to (cantidad - disponible)
            } else {
                null
            }

        }.toMap()
    }

    fun verificarStock(pedido: Pedido): Boolean {
        return obtenerIngredientesFaltantes(pedido).isEmpty()
    }

    fun descontarIngredientes(pedido: Pedido): Boolean {

        require(pedido.estado == "En preparación") {
            "Solo se puede descontar stock de pedidos en preparación."
        }

        if (!verificarStock(pedido)) {
            return false
        }

        val requeridos = calcularIngredientesRequeridos(
            pedido.productos,
            pedido.cantidades
        )

        requeridos.forEach { (ingrediente, cantidad) ->

            inventario[ingrediente] =
                obtenerStock(ingrediente) - cantidad
        }

        return true
    }

    fun devolverIngredientes(pedido: Pedido) {

        require(pedido.estado == "Cancelado") {
            "Solo se pueden devolver ingredientes de pedidos cancelados."
        }

        val requeridos = calcularIngredientesRequeridos(
            pedido.productos,
            pedido.cantidades
        )

        val inventarioActualizado = inventario.toMutableMap()

        requeridos.forEach { (ingrediente, cantidad) ->

            inventarioActualizado[ingrediente] = Math.addExact(
                obtenerStock(ingrediente),
                cantidad
            )
        }

        inventario.putAll(inventarioActualizado)
    }
}