package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.ProductosScreen
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel

/** Catálogo de productos con su disponibilidad. */
class ProductosActivity : ActividadPizzeria<ConsultaViewModel>() {

    override val viewModel: ConsultaViewModel by viewModels()

    override val pantalla = Pantalla.PRODUCTOS

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        ProductosScreen(
            productos = estado.productos,
            inventario = estado.inventario
        )
    }
}
