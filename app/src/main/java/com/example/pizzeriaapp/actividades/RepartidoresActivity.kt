package com.example.pizzeriaapp.actividades

import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.pizzeriaapp.datos.seguimiento.SimuladorEntregas
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.receptor.ConectividadReceiver
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import com.example.pizzeriaapp.ui.componentes.PanelSeguimiento
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.RepartidoresScreen
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel

/**
 * Repartidores y seguimiento de entregas.
 *
 * Desde aquí se ve el estado del [SeguimientoPedidosService] y se puede
 * pedir una sincronización, que llega al [ConectividadReceiver] como
 * broadcast.
 */
class RepartidoresActivity : ActividadPizzeria<ConsultaViewModel>() {

    override val viewModel: ConsultaViewModel by viewModels()

    override val pantalla = Pantalla.REPARTIDORES

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        val servicioActivo by SeguimientoPedidosService.activo.collectAsState()
        val progreso by SeguimientoPedidosService.progresoEntregas.collectAsState()
        val ultimaSincronizacion by ContenedorPizzeria.ultimaSincronizacion.collectAsState()

        RepartidoresScreen(
            repartidores = estado.repartidores,
            asignaciones = estado.asignaciones,
            panelSuperior = {

                PanelSeguimiento(
                    pedidosEnCamino = estado.pedidos.filter {
                        it.estado == SimuladorEntregas.ESTADO_EN_CAMINO
                    },
                    asignaciones = estado.asignaciones,
                    progreso = progreso,
                    servicioActivo = servicioActivo,
                    ultimaSincronizacion = ultimaSincronizacion,
                    onIniciarSeguimiento = ::iniciarSeguimiento,
                    onDetenerSeguimiento = {
                        SeguimientoPedidosService.detener(this@RepartidoresActivity)
                    },
                    onSincronizar = {
                        sendBroadcast(
                            ConectividadReceiver.crearIntentSincronizar(this@RepartidoresActivity)
                        )
                    }
                )
            }
        )
    }

    private fun iniciarSeguimiento() {

        if (!SeguimientoPedidosService.iniciar(this)) {
            Toast.makeText(
                this,
                "Android no permitió iniciar el seguimiento.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
