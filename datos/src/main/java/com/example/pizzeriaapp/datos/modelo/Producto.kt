package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.utilidades.Validaciones

open class Producto(
    nombre: String,
    val precio: Double,
    categoria: String,
    ingredientes: Map<String, Int> = emptyMap()
) {

    val nombre: String =
        Validaciones.normalizarTexto(nombre)

    val categoria: String =
        Validaciones.normalizarTexto(categoria)

    val ingredientes: Map<String, Int> =
        ingredientes.toMap()

    private val nombreIdentidad =
        Validaciones.normalizarIdentidad(this.nombre)

    private val categoriaIdentidad =
        Validaciones.normalizarIdentidad(this.categoria)

    init {
        require(Validaciones.validarTexto(this.nombre)) {
            "El nombre del producto no puede estar vacío."
        }

        require(Validaciones.validarTexto(this.categoria)) {
            "La categoría no puede estar vacía."
        }

        require(Validaciones.validarPrecio(precio)) {
            "El precio debe ser positivo y finito."
        }

        require(this.ingredientes.all {
            it.key.isNotBlank() && it.value > 0
        }) {
            "Los ingredientes deben tener nombres y cantidades válidas."
        }
    }

    open fun detallarProducto(): String {
        return "$nombre - $categoria - Precio: $$precio"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Producto) return false

        return nombreIdentidad == other.nombreIdentidad &&
                categoriaIdentidad == other.categoriaIdentidad
    }

    override fun hashCode(): Int {
        var resultado = nombreIdentidad.hashCode()

        resultado = 31 * resultado +
                categoriaIdentidad.hashCode()

        return resultado
    }
}