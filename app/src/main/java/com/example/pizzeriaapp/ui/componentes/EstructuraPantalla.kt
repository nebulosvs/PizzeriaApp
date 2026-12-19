package com.example.pizzeriaapp.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Pantalla

/**
 * Estructura común de todas las Activities.
 *
 * Reúne lo que antes hacía `PizzeriaApp` para una sola Activity:
 * barra superior con el menú, mensajes en un Snackbar y la capa de carga
 * con [IndicadorCarga] mientras el ViewModel trabaja.
 *
 * El contenido aparece con un Fade In de 500 ms controlado por un
 * [MutableTransitionState] (la misma animación de la semana 6); el cambio
 * entre Activities usa además las transiciones de `ActividadPizzeria`.
 *
 * @param pantalla pantalla actual (título y opción marcada en el menú).
 * @param estado estado de la interfaz que entrega el ViewModel.
 * @param onNavegar abre otra pantalla con un intent explícito.
 * @param onLimpiarMensajes borra el mensaje ya mostrado.
 * @param onVolver si no es `null`, muestra la flecha para volver.
 * @param titulo texto de la barra superior (por defecto, el de la pantalla).
 * @param contenido contenido propio de la pantalla.
 */
@Composable
fun EstructuraPantalla(
    pantalla: Pantalla,
    estado: PizzeriaUiState,
    onNavegar: (Pantalla) -> Unit,
    onLimpiarMensajes: () -> Unit,
    onVolver: (() -> Unit)? = null,
    titulo: String = pantalla.titulo,
    usuario: String? = null,
    onCerrarSesion: (() -> Unit)? = null,
    mostrarMenu: Boolean = true,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contenido: @Composable BoxScope.() -> Unit
) {

    LaunchedEffect(
        estado.mensajeExito,
        estado.mensajeError
    ) {

        val mensaje = estado.mensajeError ?: estado.mensajeExito

        if (mensaje != null) {

            snackbarHostState.showSnackbar(mensaje)

            onLimpiarMensajes()
        }
    }

    // Empieza invisible y pasa a visible al mostrarse la pantalla.
    val visibilidadContenido = remember {
        MutableTransitionState(false).apply { targetState = true }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {

            BarraSuperior(
                pantallaActual = pantalla,
                navegacionHabilitada = !estado.cargando,
                onNavegar = onNavegar,
                onVolver = onVolver,
                titulo = titulo,
                usuario = usuario,
                onCerrarSesion = onCerrarSesion,
                mostrarMenu = mostrarMenu
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("pantalla_${pantalla.name}")
        ) {

            AnimatedVisibility(
                visibleState = visibilidadContenido,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = tween(500)),
                exit = fadeOut(animationSpec = tween(300))
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("contenido_${pantalla.name}")
                ) {
                    contenido()
                }
            }

            AnimatedVisibility(
                visible = estado.cargando,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(300))
            ) {

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("capa_carga"),
                    color = MaterialTheme.colorScheme.surface
                ) {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        IndicadorCarga(
                            progreso = estado.progreso,
                            mensaje = estado.mensajeCarga
                        )
                    }
                }
            }
        }
    }
}
