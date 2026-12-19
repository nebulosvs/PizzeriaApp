package com.example.pizzeriaapp.actividades

import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.HistorialScreen
import com.example.pizzeriaapp.viewmodel.HistorialViewModel

/**
 * Historial de actividades (bitácora) de la semana 9.
 *
 * Se abre desde el menú (todo el historial) o desde un pedido o un cliente
 * con los extras [Navegador.EXTRA_HISTORIAL_PEDIDO] y
 * [Navegador.EXTRA_HISTORIAL_CLIENTE].
 */
class HistorialActivity : ActividadPizzeria<HistorialViewModel>() {

    override val viewModel: HistorialViewModel by viewModels()

    override val pantalla = Pantalla.HISTORIAL

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        val actividades by viewModel.actividades.collectAsState()
        val error by viewModel.errorBitacora.collectAsState()

        val pedidoInicial = intent.getIntExtra(Navegador.EXTRA_HISTORIAL_PEDIDO, -1).takeIf { it > 0 }
        val clienteInicial = intent.getStringExtra(Navegador.EXTRA_HISTORIAL_CLIENTE)

        var filtroFijo by rememberSaveable { mutableStateOf(true) }

        HistorialScreen(
            actividades = actividades,
            error = error,
            idPedido = pedidoInicial.takeIf { filtroFijo },
            correoCliente = clienteInicial.takeIf { filtroFijo },
            onQuitarFiltroFijo = { filtroFijo = false }
        )
    }
}
