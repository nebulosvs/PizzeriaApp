package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.InventarioScreen
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel

/** Stock de ingredientes. */
class InventarioActivity : ActividadPizzeria<ConsultaViewModel>() {

    override val viewModel: ConsultaViewModel by viewModels()

    override val pantalla = Pantalla.INVENTARIO

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        InventarioScreen(
            inventario = estado.inventario
        )
    }
}
