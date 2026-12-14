package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.utilidades.Validaciones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientesScreen(
    clientes: List<Cliente>,
    cargando: Boolean,
    mensajeExito: String?,
    mensajeError: String?,
    onRegistrarCliente: (String, String, String, String, Comuna) -> Unit,
    modifier: Modifier = Modifier
) {

    var nombre by rememberSaveable {
        mutableStateOf("")
    }

    var correo by rememberSaveable {
        mutableStateOf("")
    }

    var telefono by rememberSaveable {
        mutableStateOf("")
    }

    var direccion by rememberSaveable {
        mutableStateOf("")
    }

    var comunaSeleccionada by rememberSaveable {
        mutableStateOf<Comuna?>(null)
    }

    var menuComunasExpandido by remember {
        mutableStateOf(false)
    }

    var intentoRegistro by rememberSaveable {
        mutableStateOf(false)
    }

    var registroPendiente by rememberSaveable {
        mutableStateOf(false)
    }

    // Validaciones del formulario

    val nombreValido = Validaciones.validarTexto(nombre)

    val correoValido = Validaciones.validarCorreo(correo)

    val telefonoValido = Validaciones.validarTelefono(telefono)

    val direccionValida = Validaciones.validarTexto(direccion)

    val comunaValida = comunaSeleccionada != null

    val formularioValido =
        nombreValido &&
                correoValido &&
                telefonoValido &&
                direccionValida &&
                comunaValida

    // Limpiar formulario

    fun limpiarFormulario() {

        nombre = ""
        correo = ""
        telefono = ""
        direccion = ""
        comunaSeleccionada = null
        menuComunasExpandido = false
        intentoRegistro = false
        registroPendiente = false
    }

    // Procesar resultado del registro

    LaunchedEffect(mensajeExito, mensajeError) {

        if (registroPendiente) {

            when {

                mensajeExito != null -> {
                    limpiarFormulario()
                }

                mensajeError != null -> {
                    registroPendiente = false
                }
            }
        }
    }

    val formulario: @Composable () -> Unit = {

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "Nuevo cliente",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Nombre

                OutlinedTextField(
                    value = nombre,
                    onValueChange = {
                        nombre = it
                    },
                    label = {
                        Text("Nombre completo")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    enabled = !cargando,
                    isError = (intentoRegistro || nombre.isNotEmpty()) && !nombreValido,
                    supportingText = {

                        if ((intentoRegistro || nombre.isNotEmpty()) && !nombreValido) {

                            Text("Ingresa el nombre del cliente.")
                        }
                    },
                    modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campo_nombre_cliente")
                )

                // Correo electrónico

                OutlinedTextField(
                    value = correo,
                    onValueChange = {
                        correo = it
                    },
                    label = {
                        Text("Correo electrónico")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Email,
                            contentDescription = null
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    singleLine = true,
                    enabled = !cargando,
                    isError = (intentoRegistro || correo.isNotEmpty()) && !correoValido,
                    supportingText = {

                        if ((intentoRegistro || correo.isNotEmpty()) && !correoValido) {

                            Text("Ingresa un correo electrónico válido.")
                        }
                    },
                    modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campo_correo_cliente")
                )

                // Teléfono

                OutlinedTextField(
                    value = telefono,
                    onValueChange = {
                        telefono = it
                    },
                    label = {
                        Text("Teléfono")
                    },
                    placeholder = {
                        Text("912345678")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Phone,
                            contentDescription = null
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    singleLine = true,
                    enabled = !cargando,
                    isError = (intentoRegistro || telefono.isNotEmpty()) && !telefonoValido,
                    supportingText = {

                        if ((intentoRegistro || telefono.isNotEmpty()) && !telefonoValido) {

                            Text("Ingresa un número de teléfono válido.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Dirección

                OutlinedTextField(
                    value = direccion,
                    onValueChange = {
                        direccion = it
                    },
                    label = {
                        Text("Dirección")
                    },
                    placeholder = {
                        Text("Av. Alameda 1234")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    enabled = !cargando,
                    isError = (intentoRegistro || direccion.isNotEmpty()) && !direccionValida,
                    supportingText = {

                        if ((intentoRegistro || direccion.isNotEmpty()) && !direccionValida) {

                            Text("Ingresa la dirección del cliente.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Selector de comuna

                ExposedDropdownMenuBox(
                    expanded = menuComunasExpandido,
                    onExpandedChange = {

                        if (!cargando) {

                            menuComunasExpandido = it
                        }
                    }
                ) {

                    OutlinedTextField(
                        value = comunaSeleccionada?.nombre ?: "",
                        onValueChange = {},
                        readOnly = true,
                        enabled = !cargando,
                        label = {
                            Text("Comuna")
                        },
                        placeholder = {
                            Text("Selecciona una comuna")
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {

                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = menuComunasExpandido
                            )
                        },
                        isError = intentoRegistro && !comunaValida,
                        supportingText = {

                            if (intentoRegistro && !comunaValida) {

                                Text("Debes seleccionar una comuna.")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(
                                ExposedDropdownMenuAnchorType.PrimaryNotEditable
                            )
                    )

                    ExposedDropdownMenu(
                        expanded = menuComunasExpandido,
                        onDismissRequest = {
                            menuComunasExpandido = false
                        }
                    ) {

                        Comuna.entries.forEach { comuna ->

                            DropdownMenuItem(
                                text = {
                                    Text(comuna.nombre)
                                },
                                trailingIcon = {

                                    if (comunaSeleccionada == comuna) {

                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Seleccionada"
                                        )
                                    }
                                },
                                onClick = {

                                    comunaSeleccionada = comuna

                                    menuComunasExpandido = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "Actualmente realizamos entregas en Santiago Centro y Providencia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Botón de registro

                Button(
                    onClick = {

                        intentoRegistro = true

                        if (formularioValido) {

                            registroPendiente = true

                            onRegistrarCliente(
                                nombre,
                                telefono,
                                direccion,
                                correo,
                                requireNotNull(comunaSeleccionada)
                            )
                        }
                    },
                    enabled = !cargando && !registroPendiente,
                    modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boton_registrar_cliente")
                ) {

                    Icon(
                        Icons.Default.PersonAdd,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(8.dp))

                    Text("Registrar cliente")
                }

                // Botón para limpiar el formulario

                OutlinedButton(
                    onClick = {
                        limpiarFormulario()
                    },
                    enabled = !cargando && !registroPendiente,
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Icon(
                        Icons.Default.Clear,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(8.dp))

                    Text("Limpiar formulario")
                }

            }

        }
    }

    // Listado de clientes registrados

    val listadoClientes: @Composable () -> Unit = {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Clientes registrados (${clientes.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (clientes.isEmpty()) {

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "No hay clientes registrados.",
                            style = MaterialTheme.typography.bodyLarge
                        )

                        Text(
                            text = "Completa el formulario para registrar un cliente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

            } else {

                clientes.forEach { cliente ->
                    TarjetaCliente(cliente)
                }
            }
        }
    }

    // Distribución adaptativa

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {

        val pantallaAmplia = maxWidth >= 600.dp

        val formatoHorizontal = maxWidth > maxHeight

        val dosColumnas =
            pantallaAmplia && formatoHorizontal

        val margen = if (pantallaAmplia) {
            24.dp
        } else {
            20.dp
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(
                    max = if (dosColumnas) {
                        1200.dp
                    } else {
                        720.dp
                    }
                )
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(margen),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Gestión de clientes",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Registra nuevos clientes y consulta sus datos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (dosColumnas) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        formulario()
                    }

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        listadoClientes()
                    }
                }

            } else {

                formulario()

                HorizontalDivider()

                listadoClientes()
            }
        }
    }
}

@Composable
private fun TarjetaCliente(
    cliente: Cliente
) {

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Nombre del cliente

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = cliente.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()

            // Correo electrónico

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.Email,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = cliente.correo,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Teléfono

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = cliente.contacto,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Dirección

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.Home,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = cliente.direccion,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Comuna

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = cliente.comuna.nombre,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
