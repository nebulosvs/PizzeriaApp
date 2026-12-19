package com.example.pizzeriaapp.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.theme.gradientePrincipal

/**
 * Barra superior con degradado y menú de navegación.
 *
 * Cada opción del menú abre otra Activity con un intent explícito
 * (ver [com.example.pizzeriaapp.ui.navegacion.Navegador]).
 *
 * @param onVolver si no es `null`, se muestra una flecha para volver y el
 * menú pasa al lado derecho de la barra.
 * @param usuario nombre de quien inició sesión (semana 9), se muestra en el menú.
 * @param onCerrarSesion si no es `null`, el menú termina con "Cerrar sesión".
 * @param mostrarMenu `false` oculta las pantallas del personal (portal del
 * cliente); el menú queda solo con la sesión.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    pantallaActual: Pantalla,
    navegacionHabilitada: Boolean,
    onNavegar: (Pantalla) -> Unit,
    onVolver: (() -> Unit)? = null,
    titulo: String = pantallaActual.titulo,
    usuario: String? = null,
    onCerrarSesion: (() -> Unit)? = null,
    mostrarMenu: Boolean = true
) {

    var menuExpandido by remember {
        mutableStateOf(false)
    }

    val menuNavegacion: @Composable () -> Unit = {

        Box {

            IconButton(
                enabled = navegacionHabilitada,
                modifier = Modifier.testTag("boton_menu"),
                onClick = {
                    menuExpandido = true
                }
            ) {

                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Abrir menú de navegación",
                    tint = Color.White.copy(
                        alpha = if (navegacionHabilitada) {
                            1f
                        } else {
                            0.5f
                        }
                    )
                )
            }

            DropdownMenu(
                expanded = menuExpandido,
                onDismissRequest = {
                    menuExpandido = false
                }
            ) {

                if (usuario != null) {
                    Text(
                        text = "Sesión: $usuario",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    HorizontalDivider()
                }

                Pantalla.entries.filter { mostrarMenu }.forEach { pantalla ->

                    val seleccionada =
                        pantalla == pantallaActual

                    val colorContenido =
                        if (seleccionada) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                    DropdownMenuItem(

                        modifier = Modifier
                            .testTag("menu_${pantalla.name}")
                            .background(
                            color = if (seleccionada) {
                                MaterialTheme.colorScheme
                                    .primaryContainer
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(8.dp)
                        ),

                        text = {
                            Text(
                                text = pantalla.titulo,
                                color = colorContenido
                            )
                        },

                        leadingIcon = {
                            Icon(
                                imageVector = pantalla.icono,
                                contentDescription = null,
                                tint = colorContenido
                            )
                        },

                        trailingIcon = {

                            if (seleccionada) {

                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription =
                                        "Pantalla seleccionada",
                                    tint = colorContenido
                                )
                            }
                        },

                        enabled = navegacionHabilitada,

                        onClick = {
                            menuExpandido = false
                            onNavegar(pantalla)
                        }
                    )
                }

                if (onCerrarSesion != null) {

                    HorizontalDivider()

                    DropdownMenuItem(
                        modifier = Modifier.testTag("menu_cerrar_sesion"),
                        text = { Text("Cerrar sesión") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null
                            )
                        },
                        enabled = navegacionHabilitada,
                        onClick = {
                            menuExpandido = false
                            onCerrarSesion()
                        }
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(gradientePrincipal())
    ) {

        TopAppBar(

            title = {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge
                )
            },

            navigationIcon = {

                if (onVolver != null) {

                    IconButton(
                        onClick = onVolver,
                        modifier = Modifier.testTag("boton_volver")
                    ) {

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }

                } else {

                    menuNavegacion()
                }
            },

            actions = {

                if (onVolver != null) {

                    menuNavegacion()

                } else {

                    IconButton(
                        enabled = false,
                        onClick = {}
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalPizza,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            },

            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White
            )
        )
    }
}