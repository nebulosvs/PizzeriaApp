package com.example.pizzeriaapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush

@Composable
fun gradientePrincipal(): Brush {

    val modoOscuro = isSystemInDarkTheme()

    return Brush.horizontalGradient(
        colors = if (modoOscuro) {
            listOf(
                BorgonaOscuro,
                CarminOscuro
            )
        } else {
            listOf(
                Borgona,
                Carmin
            )
        }
    )
}

@Composable
fun gradienteVentas(): Brush {

    val modoOscuro = isSystemInDarkTheme()

    return Brush.horizontalGradient(
        colors = if (modoOscuro) {
            listOf(
                VentasInicioOscuro,
                VentasFinOscuro
            )
        } else {
            listOf(
                VentasInicioClaro,
                VentasFinClaro
            )
        }
    )
}