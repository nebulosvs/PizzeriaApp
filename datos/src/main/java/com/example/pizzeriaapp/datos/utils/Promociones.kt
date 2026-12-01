package com.example.pizzeriaapp.datos.utils

import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.utilidades.Validaciones
import java.time.LocalDate

object Promociones {

    fun estaEnPeriodoPromocional(
        fechaActual: LocalDate,
        fechaInicio: LocalDate,
        fechaFin: LocalDate
    ): Boolean {

        require(!fechaFin.isBefore(fechaInicio)) {
            "La fecha de término no puede ser anterior a la fecha de inicio."
        }

        return fechaActual in fechaInicio..fechaFin
    }

    fun calcularDescuentoProductos(
        productos: List<Producto>,
        cantidades: List<Int>,
        fechaActual: LocalDate,
        fechaInicio: LocalDate,
        fechaFin: LocalDate
    ): Double {

        require(productos.size == cantidades.size) {
            "Los productos y cantidades deben coincidir."
        }

        require(cantidades.all { Validaciones.validarCantidad(it) }) {
            "Las cantidades deben estar entre 1 y 100."
        }

        if (!estaEnPeriodoPromocional(
                fechaActual,
                fechaInicio,
                fechaFin
            )
        ) {
            return 0.0
        }

        return productos.indices.sumOf { indice ->

            val producto = productos[indice]
            val cantidad = cantidades[indice]

            val porcentaje =
                ReflectionUtils.obtenerPorcentajePromocion(producto)

            require(porcentaje in 0..100) {
                "El porcentaje de promoción no es válido."
            }

            producto.precio * cantidad * porcentaje / 100.0
        }
    }
}
