package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.NuevoPedidoScreen
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

/**
 * Formulario de pedidos: cliente, productos y cantidades con validación
 * en tiempo real y botón para confirmar.
 */
class NuevoPedidoActivity : ActividadPizzeria<RegistroViewModel>() {

    override val viewModel: RegistroViewModel by viewModels()

    override val pantalla = Pantalla.NUEVO_PEDIDO

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        NuevoPedidoScreen(
            clientes = estado.clientes,
            productos = estado.productos,
            inventario = estado.inventario,
            cargando = estado.cargando,
            mensajeExito = estado.mensajeExito,
            mensajeError = estado.mensajeError,
            borradores = estado.borradores,
            onRegistrarPedido = viewModel::registrarPedido,
            onGuardarBorrador = viewModel::guardarBorrador,
            onCombinarBorradores = viewModel::combinarBorradores,
            onEliminarBorrador = viewModel::eliminarBorrador,
            onRegistrarBorrador = viewModel::registrarBorrador,
            onIrAClientes = {
                // Intent explícito: deja este formulario abierto debajo.
                startActivity(Navegador.intentPara(this@NuevoPedidoActivity, Pantalla.CLIENTES))
            }
        )
    }
}
