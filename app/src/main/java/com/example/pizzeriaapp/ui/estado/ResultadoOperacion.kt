package com.example.pizzeriaapp.ui.estado

sealed interface ResultadoOperacion {

    val mensaje: String

    data class Exito(
        override val mensaje: String
    ) : ResultadoOperacion

    data class Error(
        override val mensaje: String
    ) : ResultadoOperacion
}