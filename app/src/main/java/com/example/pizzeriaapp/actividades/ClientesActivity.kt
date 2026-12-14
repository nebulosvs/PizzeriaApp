package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.ClientesScreen
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

/** Registro y listado de clientes. */
class ClientesActivity : ActividadPizzeria<RegistroViewModel>() {

    override val viewModel: RegistroViewModel by viewModels()

    override val pantalla = Pantalla.CLIENTES

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        ClientesScreen(
            clientes = estado.clientes,
            cargando = estado.cargando,
            mensajeExito = estado.mensajeExito,
            mensajeError = estado.mensajeError,
            onRegistrarCliente = viewModel::registrarCliente
        )
    }
}
