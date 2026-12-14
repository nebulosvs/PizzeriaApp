package com.example.pizzeriaapp.datos.modelo

/**
 * Cálculos de disponibilidad de productos según el inventario.
 *
 * Antes estos cálculos se repetían en `ProductosScreen` y
 * `NuevoPedidoScreen`; ahora las pantallas y [com.example.pizzeriaapp.datos.servicio.InventarioService]
 * usan las mismas funciones, así que siempre muestran el mismo resultado.
 */

/**
 * Cantidad de unidades del producto que se pueden preparar con el
 * [inventario] actual.
 *
 * Por cada ingrediente se divide el stock disponible entre las unidades
 * que pide la receta, y se toma el menor resultado (el ingrediente que se
 * acaba primero limita la preparación).
 *
 * - Un ingrediente que no aparece en el inventario cuenta como stock 0.
 * - Un stock negativo (dato inválido) se trata como 0.
 * - Un producto sin ingredientes devuelve 0, porque no hay receta con la
 *   que calcular la disponibilidad.
 *
 * @return unidades que se pueden preparar; nunca es negativo.
 */
fun Producto.calcularCapacidad(inventario: Map<String, Int>): Int {

    if (ingredientes.isEmpty()) return 0

    return ingredientes.minOf { (ingrediente, unidadesPorProducto) ->

        val stock = (inventario[ingrediente] ?: 0).coerceAtLeast(0)

        stock / unidadesPorProducto
    }
}

/** `true` si se puede preparar al menos una unidad del producto. */
fun Producto.estaDisponible(inventario: Map<String, Int>): Boolean {
    return calcularCapacidad(inventario) > 0
}

/**
 * Suma los ingredientes que necesitan los [productos] en las [cantidades]
 * indicadas (la posición de cada cantidad corresponde a la del producto).
 *
 * @throws IllegalArgumentException si las listas no tienen el mismo tamaño.
 * @throws ArithmeticException si el total no cabe en un `Int`.
 */
fun calcularIngredientesRequeridos(
    productos: List<Producto>,
    cantidades: List<Int>
): Map<String, Int> {

    require(productos.size == cantidades.size) {
        "Los productos y cantidades deben coincidir."
    }

    val requeridos = linkedMapOf<String, Int>()

    productos.forEachIndexed { indice, producto ->

        producto.ingredientes.forEach { (ingrediente, unidades) ->

            val total = Math.multiplyExact(unidades, cantidades[indice])

            requeridos[ingrediente] = Math.addExact(
                requeridos[ingrediente] ?: 0,
                total
            )
        }
    }

    return requeridos
}

/**
 * Ingredientes que faltan para cubrir los [requeridos] con el
 * [inventario]: para cada uno, cuántas unidades faltan.
 *
 * @return mapa vacío si el inventario alcanza.
 */
fun calcularIngredientesFaltantes(
    requeridos: Map<String, Int>,
    inventario: Map<String, Int>
): Map<String, Int> {

    return requeridos.mapNotNull { (ingrediente, cantidad) ->

        val disponible = (inventario[ingrediente] ?: 0).coerceAtLeast(0)

        if (disponible < cantidad) {
            ingrediente to (cantidad - disponible)
        } else {
            null
        }

    }.toMap()
}
