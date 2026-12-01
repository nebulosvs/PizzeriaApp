package com.example.pizzeriaapp.datos.utils

import com.example.pizzeriaapp.datos.anotaciones.Promocionable
import com.example.pizzeriaapp.datos.modelo.Producto

object ReflectionUtils {

    fun esPromocionable(producto: Producto): Boolean {
        return producto.javaClass.isAnnotationPresent(
            Promocionable::class.java
        )
    }

    fun obtenerPorcentajePromocion(producto: Producto): Int {
        return producto.javaClass
            .getAnnotation(Promocionable::class.java)
            ?.porcentaje ?: 0
    }

    fun obtenerDescripcionPromocion(producto: Producto): String {
        return producto.javaClass
            .getAnnotation(Promocionable::class.java)
            ?.descripcion ?: "Sin promoción"
    }

    fun mostrarInformacionPromocion(producto: Producto): String {
        return """
            Producto: ${producto.nombre}
            Promocionable: ${if (esPromocionable(producto)) "Sí" else "No"}
            Descuento: ${obtenerPorcentajePromocion(producto)}%
            Descripción: ${obtenerDescripcionPromocion(producto)}
        """.trimIndent()
    }

    fun mostrarEstructuraClase(objeto: Any): String {

        val clase = objeto.javaClass

        return buildString {

            appendLine("Clase: ${clase.simpleName}")

            appendLine("\nPropiedades:")

            clase.declaredFields.forEach {
                appendLine("- ${it.name}: ${it.type.simpleName}")
            }

            appendLine("\nMétodos:")

            clase.declaredMethods.forEach {
                appendLine("- ${it.name}()")
            }

            appendLine("\nAnotaciones:")

            clase.annotations.forEach {
                appendLine("- ${it.annotationClass.simpleName}")
            }
        }
    }
}
