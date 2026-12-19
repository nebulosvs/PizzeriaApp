package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.PortalClienteScreen
import com.example.pizzeriaapp.viewmodel.HistorialViewModel

/**
 * Portal del cliente (semana 9). Solo lo abre una sesión con rol
 * [Rol.CLIENTE] y muestra únicamente los pedidos de ese cliente.
 */
class PortalClienteActivity : ActividadPizzeria<HistorialViewModel>() {

    override val viewModel: HistorialViewModel by viewModels()

    override val pantalla = Pantalla.INICIO

    override val titulo = "Mi cuenta"

    override val muestraVolver = false

    override val rolesPermitidos = setOf(Rol.CLIENTE)

    override val muestraMenuPersonal = false

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        val correo = sesion?.correo.orEmpty()

        val progreso by SeguimientoPedidosService.progresoEntregas.collectAsState()
        val actividades by viewModel.actividades.collectAsState()

        val misPedidos = remember(estado.pedidos, correo) {
            estado.pedidos.filter { it.cliente.correo == correo }
        }

        val misActividades = remember(actividades, correo) {
            actividades.filter { it.correoCliente == correo }
        }

        PortalClienteScreen(
            nombreCliente = sesion?.nombre.orEmpty(),
            pedidos = misPedidos,
            asignaciones = estado.asignaciones,
            progreso = progreso,
            actividades = misActividades,
            onVerPedido = { id ->
                startActivity(Navegador.intentConfirmacion(this@PortalClienteActivity, id))
            }
        )
    }
}
