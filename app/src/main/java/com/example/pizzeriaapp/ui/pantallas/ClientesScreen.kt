package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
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
import com.example.pizzeriaapp.datos.consultas.ClienteConHistorial
import com.example.pizzeriaapp.datos.consultas.ConsultasClientes
import com.example.pizzeriaapp.datos.consultas.FiltroClientes
import com.example.pizzeriaapp.datos.consultas.OrdenClientes
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.ui.componentes.DialogoEliminar
import com.example.pizzeriaapp.utilidades.Validaciones

/**
 * Gestión de clientes.
 *
 * Semana 9: CRUD completo (registrar, editar, eliminar con confirmación),
 * preferencias de compra, búsqueda, filtros (comuna, con pedidos en curso)
 * y orden con [ConsultasClientes], y acceso al historial de cada cliente.
 *
 * Los parámetros de texto de los callbacks son, en orden: nombre,
 * teléfono, dirección, correo, comuna y preferencias.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientesScreen(
    clientes: List<Cliente>,
    cargando: Boolean,
    mensajeExito: String?,
    mensajeError: String?,
    onRegistrarCliente: (String, String, String, String, Comuna, String) -> Unit,
    modifier: Modifier = Modifier,
    pedidos: List<Pedido> = emptyList(),
    onActualizarCliente: (String, String, String, String, Comuna, String) -> Unit = { _, _, _, _, _, _ -> },
    onEliminarCliente: (String) -> Unit = {},
    onVerHistorial: (String) -> Unit = {}
) {

    var preferencias by rememberSaveable {
        mutableStateOf("")
    }

    /** Correo del cliente que se está editando, o `null` si es uno nuevo. */
    var correoEditando by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var correoEliminar by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var busqueda by rememberSaveable { mutableStateOf("") }

    var comunaFiltro by remember { mutableStateOf<Comuna?>(null) }

    var soloEnCurso by rememberSaveable { mutableStateOf(false) }

    var orden by remember { mutableStateOf(OrdenClientes.NOMBRE_A_Z) }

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
        preferencias = ""
        correoEditando = null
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

    fun empezarEdicion(cliente: Cliente) {

        nombre = cliente.nombre
        correo = cliente.correo
        telefono = cliente.contacto
        direccion = cliente.direccion
        comunaSeleccionada = cliente.comuna
        preferencias = cliente.preferencias
        correoEditando = cliente.correo
        intentoRegistro = false
    }

    val editando = correoEditando != null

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
                        imageVector = if (editando) Icons.Default.Edit else Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = if (editando) "Editar cliente" else "Nuevo cliente",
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
                    // El correo identifica al cliente: no se cambia al editar.
                    enabled = !cargando && !editando,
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

                // Preferencias de compra (semana 9)

                OutlinedTextField(
                    value = preferencias,
                    onValueChange = {
                        preferencias = it.take(Cliente.MAXIMO_PREFERENCIAS)
                    },
                    label = {
                        Text("Preferencias de compra (opcional)")
                    },
                    placeholder = {
                        Text("Ej.: sin cebolla, prefiere masa delgada")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null
                        )
                    },
                    supportingText = {
                        Text("${preferencias.length}/${Cliente.MAXIMO_PREFERENCIAS}")
                    },
                    enabled = !cargando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campo_preferencias_cliente")
                )

                // Botón de registro

                Button(
                    onClick = {

                        intentoRegistro = true

                        if (formularioValido) {

                            registroPendiente = true

                            val accion = if (editando) onActualizarCliente else onRegistrarCliente

                            accion(
                                nombre,
                                telefono,
                                direccion,
                                correo,
                                requireNotNull(comunaSeleccionada),
                                preferencias
                            )
                        }
                    },
                    enabled = !cargando && !registroPendiente,
                    modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boton_registrar_cliente")
                ) {

                    Icon(
                        if (editando) Icons.Default.Save else Icons.Default.PersonAdd,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(if (editando) "Guardar cambios" else "Registrar cliente")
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

                    Text(if (editando) "Cancelar edición" else "Limpiar formulario")
                }

            }

        }
    }

    // Listado de clientes registrados

    val filtroClientes = FiltroClientes(
        texto = busqueda,
        comuna = comunaFiltro,
        soloConPedidosEnCurso = soloEnCurso,
        orden = orden
    )

    val clientesVisibles = remember(clientes, pedidos, filtroClientes) {
        ConsultasClientes.aplicar(
            ConsultasClientes.conHistorial(clientes, pedidos),
            filtroClientes
        )
    }

    val listadoClientes: @Composable () -> Unit = {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Clientes registrados (${clientesVisibles.size} de ${clientes.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                label = { Text("Buscar por nombre, correo, teléfono o preferencia") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buscar_clientes")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                FilterChip(
                    selected = comunaFiltro == null,
                    onClick = { comunaFiltro = null },
                    label = { Text("Todas las comunas") }
                )

                Comuna.entries.forEach { comuna ->
                    FilterChip(
                        selected = comunaFiltro == comuna,
                        onClick = { comunaFiltro = comuna },
                        label = { Text(comuna.nombre) }
                    )
                }

                FilterChip(
                    selected = soloEnCurso,
                    onClick = { soloEnCurso = !soloEnCurso },
                    label = { Text("Con pedidos en curso") },
                    modifier = Modifier.testTag("filtro_en_curso")
                )
            }

            SelectorOpcion(
                titulo = "Ordenar por",
                actual = orden.nombre,
                opciones = OrdenClientes.entries.toList(),
                texto = { it.nombre },
                onElegir = { orden = it },
                etiqueta = "orden_clientes"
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

            } else if (clientesVisibles.isEmpty()) {

                Text(
                    text = "Ningún cliente coincide con la búsqueda.",
                    style = MaterialTheme.typography.bodyMedium
                )

            } else {

                clientesVisibles.forEach { item ->

                    key(item.cliente.correo) {

                        // Fade In al aparecer (por ejemplo, al cambiar el filtro).
                        val visible = remember {
                            MutableTransitionState(false).apply { targetState = true }
                        }

                        AnimatedVisibility(
                            visibleState = visible,
                            enter = fadeIn(tween(400)),
                            exit = fadeOut(tween(250))
                        ) {
                            TarjetaCliente(
                                item = item,
                                cargando = cargando,
                                onEditar = { empezarEdicion(item.cliente) },
                                onEliminar = { correoEliminar = item.cliente.correo },
                                onVerHistorial = { onVerHistorial(item.cliente.correo) }
                            )
                        }
                    }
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

    // Confirmación de eliminación (semana 9)

    correoEliminar?.let { correoCliente ->

        val nombreCliente = clientes.firstOrNull { it.correo == correoCliente }?.nombre ?: correoCliente

        DialogoEliminar(
            titulo = "Eliminar a $nombreCliente",
            mensaje = "Se quitará el cliente y se desactivará su cuenta. Sus pedidos anteriores " +
                    "se conservan. No se puede eliminar si tiene pedidos en curso. ¿Deseas continuar?",
            onDismiss = { correoEliminar = null },
            onConfirmar = {
                correoEliminar = null
                if (correoEditando == correoCliente) limpiarFormulario()
                onEliminarCliente(correoCliente)
            }
        )
    }
}

@Composable
private fun TarjetaCliente(
    item: ClienteConHistorial,
    cargando: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onVerHistorial: () -> Unit
) {

    val cliente = item.cliente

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

            if (cliente.preferencias.isNotEmpty()) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )

                    Text(
                        text = "Preferencias: ${cliente.preferencias}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text(
                text = "${item.totalPedidos} pedido(s), ${item.pedidosEnCurso} en curso · " +
                        "Comprado: ${ExportadorPedidos.formatearMoneda(item.totalGastado)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                TextButton(
                    onClick = onEditar,
                    enabled = !cargando,
                    modifier = Modifier.testTag("editar_${cliente.correo}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Editar")
                }

                TextButton(
                    onClick = onVerHistorial,
                    modifier = Modifier.testTag("historial_${cliente.correo}")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Historial")
                }

                TextButton(
                    onClick = onEliminar,
                    enabled = !cargando,
                    modifier = Modifier.testTag("eliminar_${cliente.correo}")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
