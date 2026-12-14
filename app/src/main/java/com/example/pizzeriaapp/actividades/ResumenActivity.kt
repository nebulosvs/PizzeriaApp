package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.InicioScreen
import com.example.pizzeriaapp.viewmodel.MainViewModel

/** Panel con el resumen de clientes, pedidos y ventas. */
class ResumenActivity : ActividadPizzeria<MainViewModel>() {

    override val viewModel: MainViewModel by viewModels()

    override val pantalla = Pantalla.RESUMEN

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        InicioScreen(
            resumen = estado.resumen
        )
    }
}
