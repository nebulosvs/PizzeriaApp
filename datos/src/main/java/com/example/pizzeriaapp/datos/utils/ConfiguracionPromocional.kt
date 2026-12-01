package com.example.pizzeriaapp.datos.utils

import java.time.LocalDate

object ConfiguracionPromocional {

    val fechaInicio: LocalDate = LocalDate.of(
        2026, 11, 29
    )

    val fechaFin: LocalDate = LocalDate.of(
        2026, 12, 31
    )

    fun estaActiva(
        fechaActual: LocalDate = LocalDate.now()
    ): Boolean {

        return Promociones.estaEnPeriodoPromocional(
            fechaActual = fechaActual,
            fechaInicio = fechaInicio,
            fechaFin = fechaFin
        )
    }
}