package com.example.pizzeriaapp.actividades

import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.pizzeriaapp.intents.CompartirPedido
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.PedidosScreen
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel

/**
 * Lista de pedidos.
 *
 * - Puede abrirse filtrada con el extra [Navegador.EXTRA_FILTRO_ESTADO].
 * - "Compartir" y "Correo" usan intents implícitos.
 * - "Nuevo pedido" y "Ver confirmación" usan intents explícitos.
 * - Semana 9: búsqueda, filtros avanzados, editar la entrega, eliminar y
 *   ver el historial de cada pedido.
 */
class PedidosActivity : ActividadPizzeria<ConsultaViewModel>() {

    override val viewModel: ConsultaViewModel by viewModels()

    override val pantalla = Pantalla.PEDIDOS

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        val progreso by SeguimientoPedidosService.progresoEntregas.collectAsState()

        val filtroInicial = intent.getStringExtra(Navegador.EXTRA_FILTRO_ESTADO) ?: "Todos"

        PedidosScreen(
            pedidos = estado.pedidos,
            asignaciones = estado.asignaciones,
            cargando = estado.cargando,
            onMarcarListo = viewModel::marcarPedidoListo,
            onCancelar = viewModel::cancelarPedido,
            onAsignarRepartidor = viewModel::asignarRepartidor,
            onFinalizarEntrega = viewModel::finalizarEntrega,
            onNuevoPedido = {
                startActivity(Navegador.intentPara(this@PedidosActivity, Pantalla.NUEVO_PEDIDO))
            },
            progresoEntregas = progreso,
            filtroInicial = filtroInicial,
            onCompartir = ::compartir,
            onEnviarCorreo = ::enviarCorreo,
            onVerConfirmacion = { id ->
                startActivity(Navegador.intentConfirmacion(this@PedidosActivity, id))
            },
            onActualizarPreferencias = viewModel::actualizarPreferencias,
            onEliminar = viewModel::eliminarPedido,
            onVerHistorial = { id ->
                startActivity(Navegador.intentHistorial(this@PedidosActivity, idPedido = id))
            }
        )
    }

    private fun compartir(idPedido: Int) {

        val pedido = viewModel.buscarPedido(idPedido) ?: return

        if (!CompartirPedido.compartir(this, pedido, viewModel.repartidorDe(idPedido))) {
            Toast.makeText(this, "No hay apps para compartir.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun enviarCorreo(idPedido: Int) {

        val pedido = viewModel.buscarPedido(idPedido) ?: return

        if (!CompartirPedido.enviarCorreo(this, pedido, viewModel.repartidorDe(idPedido))) {
            Toast.makeText(this, "No hay una app de correo instalada.", Toast.LENGTH_SHORT).show()
        }
    }
}
