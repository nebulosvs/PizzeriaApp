package com.example.pizzeriaapp.datos.utils

import org.junit.Assert.*
import org.junit.Test

class ConfiguracionPromocionalTest {

    @Test
    fun periodoPromocionalValido() {

        assertFalse(
            ConfiguracionPromocional.fechaFin.isBefore(
                ConfiguracionPromocional.fechaInicio
            )
        )
    }

    @Test
    fun promocionActivaEnFechaDeInicio() {

        assertTrue(
            ConfiguracionPromocional.estaActiva(
                ConfiguracionPromocional.fechaInicio
            )
        )
    }

    @Test
    fun promocionActivaEnFechaDeTermino() {

        assertTrue(
            ConfiguracionPromocional.estaActiva(
                ConfiguracionPromocional.fechaFin
            )
        )
    }

    @Test
    fun promocionActivaDurantePeriodo() {

        assertTrue(
            ConfiguracionPromocional.estaActiva(
                ConfiguracionPromocional.fechaInicio.plusDays(1)
            )
        )
    }

    @Test
    fun promocionInactivaAntesDelPeriodo() {

        assertFalse(
            ConfiguracionPromocional.estaActiva(
                ConfiguracionPromocional.fechaInicio.minusDays(1)
            )
        )
    }

    @Test
    fun promocionInactivaDespuesDelPeriodo() {

        assertFalse(
            ConfiguracionPromocional.estaActiva(
                ConfiguracionPromocional.fechaFin.plusDays(1)
            )
        )
    }
}
