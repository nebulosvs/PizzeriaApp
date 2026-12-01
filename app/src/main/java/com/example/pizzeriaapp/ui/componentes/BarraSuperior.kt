package com.example.pizzeriaapp.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.theme.gradientePrincipal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    pantallaActual: Pantalla,
    navegacionHabilitada: Boolean,
    onNavegar: (Pantalla) -> Unit
) {

    var menuExpandido by remember {
        mutableStateOf(false)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(gradientePrincipal())
    ) {

        TopAppBar(

            title = {
                Text(
                    text = pantallaActual.titulo,
                    style = MaterialTheme.typography.titleLarge
                )
            },

            navigationIcon = {

                Box {

                    IconButton(
                        enabled = navegacionHabilitada,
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

                        Pantalla.entries.forEach { pantalla ->

                            val seleccionada =
                                pantalla == pantallaActual

                            val colorContenido =
                                if (seleccionada) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }

                            DropdownMenuItem(

                                modifier = Modifier.background(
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
                    }
                }
            },

            actions = {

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