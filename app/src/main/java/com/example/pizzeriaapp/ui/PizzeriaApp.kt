package com.example.pizzeriaapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pizzeriaapp.ui.componentes.BarraSuperior
import com.example.pizzeriaapp.ui.componentes.IndicadorCarga
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.InicioScreen
import com.example.pizzeriaapp.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.pantallas.ClientesScreen
import com.example.pizzeriaapp.ui.pantallas.ProductosScreen
import com.example.pizzeriaapp.ui.pantallas.InventarioScreen
import com.example.pizzeriaapp.ui.pantallas.NuevoPedidoScreen
import com.example.pizzeriaapp.ui.pantallas.PedidosScreen
import com.example.pizzeriaapp.ui.pantallas.RepartidoresScreen

@Composable
fun PizzeriaApp(
    viewModel: PizzeriaViewModel = viewModel()
) {

    val estado by viewModel.uiState.observeAsState(
        PizzeriaUiState()
    )

    var pantallaActual by rememberSaveable {
        mutableStateOf(Pantalla.INICIO)
    }

    var pantallaPendiente by remember {
        mutableStateOf<Pantalla?>(null)
    }

    val visibilidad = remember {
        MutableTransitionState(false)
    }

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    LaunchedEffect(estado.cargando) {

        if (
            !estado.cargando &&
            pantallaPendiente == null
        ) {
            visibilidad.targetState = true
        }
    }

    LaunchedEffect(
        visibilidad.isIdle,
        visibilidad.currentState,
        pantallaPendiente
    ) {

        val destino = pantallaPendiente

        if (
            visibilidad.isIdle &&
            !visibilidad.currentState &&
            destino != null
        ) {

            pantallaActual = destino
            pantallaPendiente = null

            visibilidad.targetState = true
        }
    }

    LaunchedEffect(
        estado.mensajeExito,
        estado.mensajeError
    ) {

        val mensaje =
            estado.mensajeError ?: estado.mensajeExito

        if (mensaje != null) {

            snackbarHostState.showSnackbar(mensaje)

            viewModel.limpiarMensajes()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {

            BarraSuperior(
                pantallaActual = pantallaActual,
                navegacionHabilitada =
                    !estado.cargando &&
                            pantallaPendiente == null &&
                            visibilidad.isIdle,
                onNavegar = { destino ->

                    if (destino != pantallaActual) {

                        pantallaPendiente = destino

                        visibilidad.targetState = false
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState
            )
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            AnimatedVisibility(
                visibleState = visibilidad,
                enter = fadeIn(
                    animationSpec = tween(500)
                ),
                exit = fadeOut(
                    animationSpec = tween(300)
                )
            ) {

                when (pantallaActual) {

                    Pantalla.INICIO -> {

                        InicioScreen(
                            resumen = estado.resumen
                        )
                    }

                    Pantalla.CLIENTES -> {

                        ClientesScreen(
                            clientes = estado.clientes,
                            cargando = estado.cargando,
                            mensajeExito = estado.mensajeExito,
                            mensajeError = estado.mensajeError,
                            onRegistrarCliente = viewModel::registrarCliente
                        )
                    }

                    Pantalla.PRODUCTOS -> {

                        ProductosScreen(
                            productos = estado.productos,
                            inventario = estado.inventario
                        )
                    }

                    Pantalla.INVENTARIO -> {

                        InventarioScreen(
                            inventario = estado.inventario
                        )
                    }


                    Pantalla.NUEVO_PEDIDO -> {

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

                                pantallaPendiente = Pantalla.CLIENTES

                                visibilidad.targetState = false
                            }
                        )
                    }


                    Pantalla.PEDIDOS -> {

                        PedidosScreen(
                            pedidos = estado.pedidos,
                            asignaciones = estado.asignaciones,
                            cargando = estado.cargando,
                            onMarcarListo = viewModel::marcarPedidoListo,
                            onCancelar = viewModel::cancelarPedido,
                            onAsignarRepartidor = viewModel::asignarRepartidor,
                            onFinalizarEntrega = viewModel::finalizarEntrega,
                            onNuevoPedido = {

                                pantallaPendiente = Pantalla.NUEVO_PEDIDO

                                visibilidad.targetState = false
                            }
                        )
                    }

                    Pantalla.REPARTIDORES -> {

                        RepartidoresScreen(
                            repartidores = estado.repartidores,
                            asignaciones = estado.asignaciones
                        )
                    }

                    else -> {

                        PantallaProvisional(
                            pantalla = pantallaActual
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = estado.cargando,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(
                    animationSpec = tween(200)
                ),
                exit = fadeOut(
                    animationSpec = tween(300)
                )
            ) {

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        IndicadorCarga(
                            progreso = estado.progreso,
                            mensaje = if (estado.cargando) {
                                estado.mensajeCarga
                            } else {
                                "Proceso finalizado"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PantallaProvisional(
    pantalla: Pantalla
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Icon(
            imageVector = pantalla.icono,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        Text(
            text = pantalla.titulo,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(
            modifier = Modifier.height(8.dp)
        )

        Text(
            text = "Pantalla en desarrollo",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
