package com.example.pizzeriaapp.datos.modelo

/**
 * Tamaño de las pizzas de un pedido (semana 9).
 *
 * El tamaño multiplica el precio de cada producto del pedido. "Mediana" es
 * el tamaño de referencia (factor 1,0), así que los precios del catálogo y
 * los pedidos de semanas anteriores no cambian.
 */
enum class TamanoPizza(
    val nombre: String,
    val factorPrecio: Double
) {

    PERSONAL("Personal", 0.7),

    MEDIANA("Mediana", 1.0),

    FAMILIAR("Familiar", 1.4);

    override fun toString(): String = nombre

    companion object {

        /** Busca un tamaño por su nombre de enum; si no existe usa Mediana. */
        fun desdeCodigo(codigo: String?): TamanoPizza {
            return entries.firstOrNull { it.name == codigo } ?: MEDIANA
        }
    }
}
