package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.datos.anotaciones.Promocionable

@Promocionable(
    porcentaje = 15,
    descripcion = "Promoción especial en pizzas"
)
class Pizza(
    nombre: String,
    precio: Double,
    ingredientes: Map<String, Int>
) : Producto(
    nombre = nombre,
    precio = precio,
    categoria = "Pizza",
    ingredientes = ingredientes
) {

    override fun detallarProducto(): String {
        return """
            Pizza: $nombre
            Precio: $$precio
            Ingredientes: ${ingredientes.keys.joinToString(", ")}
        """.trimIndent()
    }
}