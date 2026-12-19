package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.consultas.ConsultasPedidos
import com.example.pizzeriaapp.datos.consultas.FiltroPedidos
import com.example.pizzeriaapp.datos.consultas.OrdenPedidos
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.ui.componentes.DialogoEliminar
import com.example.pizzeriaapp.ui.componentes.DialogoPreferencias
import java.time.LocalDate
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Lista de pedidos (semana 8, paso 2).
 *
 * Usa un [LazyColumn]: cada tarjeta muestra como título el nombre del
 * cliente, como descripción breve el estado del pedido y botones para
 * actualizarlo (marcar listo, asignar repartidor, finalizar) o cancelarlo.
 * Además permite compartir el pedido con un intent implícito.
 *
 * @param progresoEntregas avance (0 a 1) de las entregas que sigue el servicio.
 * @param filtroInicial estado con el que se abre la lista; llega como extra
 * del intent explícito que abre la Activity.
 * @param onCompartir comparte el pedido por mensaje (intent implícito ACTION_SEND).
 * @param onEnviarCorreo envía el pedido por correo (intent implícito ACTION_SENDTO).
 * @param onVerConfirmacion abre la confirmación del pedido (intent explícito).
 *
 * Semana 9: búsqueda por texto, filtros avanzados (tamaño, comuna, fecha y
 * monto mínimo) y orden, con [ConsultasPedidos]; editar las preferencias de
 * entrega, eliminar con confirmación y abrir el historial de cada pedido.
 * Las tarjetas entran y salen con Fade In / Fade Out al filtrar.
 *
 * @param onActualizarPreferencias guarda nuevas preferencias de entrega.
 * @param onEliminar elimina el pedido (después de confirmar).
 * @param onVerHistorial abre la línea de tiempo del pedido en la bitácora.
 */
@Composable
fun PedidosScreen(
    pedidos: List<Pedido>,
    asignaciones: Map<Int, String>,
    cargando: Boolean,
    onMarcarListo: (Int) -> Unit,
    onCancelar: (Int) -> Unit,
    onAsignarRepartidor: (Int) -> Unit,
    onFinalizarEntrega: (Int) -> Unit,
    onNuevoPedido: () -> Unit,
    modifier: Modifier = Modifier,
    progresoEntregas: Map<Int, Float> = emptyMap(),
    filtroInicial: String = "Todos",
    onCompartir: (Int) -> Unit = {},
    onEnviarCorreo: (Int) -> Unit = {},
    onVerConfirmacion: (Int) -> Unit = {},
    onActualizarPreferencias: (Int, PreferenciasEntrega) -> Unit = { _, _ -> },
    onEliminar: (Int) -> Unit = {},
    onVerHistorial: (Int) -> Unit = {}
) {

    var filtro by rememberSaveable {
        mutableStateOf(filtroInicial)
    }

    var busqueda by rememberSaveable { mutableStateOf("") }

    var filtrosAvanzados by rememberSaveable { mutableStateOf(false) }

    var tamanoFiltro by remember { mutableStateOf<TamanoPizza?>(null) }

    var comunaFiltro by remember { mutableStateOf<Comuna?>(null) }

    var diasFiltro by rememberSaveable { mutableStateOf<Int?>(null) }

    var totalMinimoTexto by rememberSaveable { mutableStateOf("") }

    var orden by remember { mutableStateOf(OrdenPedidos.MAS_RECIENTES) }

    var pedidoEditar by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var pedidoEliminar by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var pedidoCancelar by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var pedidoAsignar by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var pedidoFinalizar by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    val filtros = listOf(
        "Todos",
        "En preparación",
        "Listo",
        "En camino",
        "Entregado",
        "Cancelado",
        "Rechazado"
    )

    val consulta = FiltroPedidos(
        texto = busqueda,
        estados = if (filtro == "Todos") emptySet() else setOf(filtro),
        tamano = tamanoFiltro,
        comuna = comunaFiltro,
        desde = diasFiltro?.let { LocalDate.now().minusDays(it.toLong()) },
        totalMinimo = totalMinimoTexto.toDoubleOrNull(),
        orden = orden
    )

    val pedidosFiltrados = remember(pedidos, consulta) {
        ConsultasPedidos.aplicar(pedidos, consulta)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("lista_pedidos"),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {

            Text(
                text = "Historial de pedidos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Consulta y administra el estado de los pedidos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {

            Button(
                onClick = onNuevoPedido,
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {

                Icon(
                    Icons.Default.AddShoppingCart,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text("Nuevo pedido")
            }
        }

        item {

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                label = { Text("Buscar por cliente, producto o número") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (busqueda.isNotEmpty()) {
                        IconButton(onClick = { busqueda = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buscar_pedidos")
            )
        }

        item {

            Text(
                text = "Filtrar por estado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.horizontalScroll(
                    rememberScrollState()
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                filtros.forEach { opcion ->

                    FilterChip(
                        selected = filtro == opcion,
                        onClick = { filtro = opcion },
                        label = { Text(opcion) },
                        enabled = !cargando
                    )
                }
            }
        }

        item {

            TextButton(
                onClick = { filtrosAvanzados = !filtrosAvanzados },
                modifier = Modifier.testTag("boton_filtros_avanzados")
            ) {
                Icon(Icons.Default.FilterList, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                val activos = consulta.criteriosActivos
                Text(
                    if (activos > 0) "Filtros avanzados y orden ($activos activos)"
                    else "Filtros avanzados y orden"
                )
            }

            AnimatedVisibility(
                visible = filtrosAvanzados,
                enter = fadeIn(tween(400)) + expandVertically(),
                exit = fadeOut(tween(250)) + shrinkVertically()
            ) {
                FiltrosAvanzados(
                    tamano = tamanoFiltro,
                    onTamano = { tamanoFiltro = it },
                    comuna = comunaFiltro,
                    onComuna = { comunaFiltro = it },
                    dias = diasFiltro,
                    onDias = { diasFiltro = it },
                    totalMinimo = totalMinimoTexto,
                    onTotalMinimo = { totalMinimoTexto = it.filter(Char::isDigit) },
                    orden = orden,
                    onOrden = { orden = it },
                    onLimpiar = {
                        tamanoFiltro = null
                        comunaFiltro = null
                        diasFiltro = null
                        totalMinimoTexto = ""
                        orden = OrdenPedidos.MAS_RECIENTES
                    }
                )
            }
        }

        item {

            Text(
                text = "Mostrando ${pedidosFiltrados.size} de ${pedidos.size} pedidos",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (pedidosFiltrados.isEmpty()) {

            item {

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
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp)
                        )

                        Text(
                            text = if (pedidos.isEmpty()) {
                                "No hay pedidos registrados."
                            } else {
                                "No hay pedidos con estos filtros."
                            }
                        )
                    }
                }
            }

        } else {

            items(
                items = pedidosFiltrados,
                key = { requireNotNull(it.idPedido) }
            ) { pedido ->

                val id = requireNotNull(pedido.idPedido)

                TarjetaPedido(
                    pedido = pedido,
                    repartidor = asignaciones[id],
                    cargando = cargando,
                    progresoEntrega = progresoEntregas[id],
                    onMarcarListo = {
                        onMarcarListo(id)
                    },
                    onCancelar = {
                        pedidoCancelar = id
                    },
                    onAsignar = {
                        pedidoAsignar = id
                    },
                    onFinalizar = {
                        pedidoFinalizar = id
                    },
                    onCompartir = {
                        onCompartir(id)
                    },
                    onEnviarCorreo = {
                        onEnviarCorreo(id)
                    },
                    onVerConfirmacion = {
                        onVerConfirmacion(id)
                    },
                    onEditarEntrega = {
                        pedidoEditar = id
                    },
                    onEliminar = {
                        pedidoEliminar = id
                    },
                    onVerHistorial = {
                        onVerHistorial(id)
                    },
                    modifier = Modifier
                        .testTag("pedido_$id")
                        .animateItem(
                            fadeInSpec = tween(400),
                            fadeOutSpec = tween(250)
                        )
                )
            }
        }
    }

    // Confirmación de cancelación

    pedidoCancelar?.let { id ->

        AlertDialog(
            onDismissRequest = {
                pedidoCancelar = null
            },
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null
                )
            },
            title = {
                Text("Cancelar pedido #$id")
            },
            text = {
                Text(
                    "El pedido quedará cancelado y los ingredientes serán devueltos al inventario. ¿Deseas continuar?"
                )
            },
            confirmButton = {

                TextButton(
                    onClick = {

                        pedidoCancelar = null
                        onCancelar(id)
                    },
                    modifier = Modifier.testTag("confirmar_cancelacion")
                ) {
                    Text(
                        text = "Cancelar pedido",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        pedidoCancelar = null
                    }
                ) {
                    Text("Volver")
                }
            }
        )
    }

    // Edición de preferencias de entrega (semana 9)

    pedidoEditar?.let { id ->

        val pedido = pedidos.firstOrNull { it.idPedido == id }

        if (pedido != null) {

            DialogoPreferencias(
                idPedido = id,
                inicial = pedido.preferencias,
                onDismiss = { pedidoEditar = null },
                onGuardar = { nuevas ->
                    pedidoEditar = null
                    onActualizarPreferencias(id, nuevas)
                }
            )
        }
    }

    // Confirmación de eliminación (semana 9)

    pedidoEliminar?.let { id ->

        val pedido = pedidos.firstOrNull { it.idPedido == id }

        val detalle = if (pedido?.estado == "En preparación") {
            "El pedido se cancelará, sus ingredientes vuelven al inventario y se quitará de la lista."
        } else {
            "El pedido se quitará de la lista. Queda registrado en el historial de actividades."
        }

        DialogoEliminar(
            titulo = "Eliminar pedido #$id",
            mensaje = "$detalle ¿Deseas continuar?",
            onDismiss = { pedidoEliminar = null },
            onConfirmar = {
                pedidoEliminar = null
                onEliminar(id)
            }
        )
    }

    // Selección de zona de reparto

    pedidoAsignar?.let { id ->

        val pedido = pedidos.firstOrNull {
            it.idPedido == id
        }

        if (pedido != null) {

            DialogoAsignarRepartidor(
                pedido = pedido,
                onDismiss = {
                    pedidoAsignar = null
                },
                onConfirmar = {

                    pedidoAsignar = null

                    onAsignarRepartidor(id)
                }
            )
        }
    }

    // Confirmación de entrega

    pedidoFinalizar?.let { id ->

        AlertDialog(
            onDismissRequest = {
                pedidoFinalizar = null
            },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null
                )
            },
            title = {
                Text("Finalizar entrega #$id")
            },
            text = {
                Text(
                    "El pedido quedará entregado, se contabilizará la venta y el repartidor volverá a estar disponible."
                )
            },
            confirmButton = {

                TextButton(
                    onClick = {

                        pedidoFinalizar = null
                        onFinalizarEntrega(id)
                    }
                ) {
                    Text("Confirmar entrega")
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        pedidoFinalizar = null
                    }
                ) {
                    Text("Volver")
                }
            }
        )
    }
}

/**
 * Tarjeta de un pedido: título con el cliente, descripción del estado,
 * detalle económico y botones para actualizar, cancelar o compartir.
 */
@Composable
private fun TarjetaPedido(
    pedido: Pedido,
    repartidor: String?,
    cargando: Boolean,
    progresoEntrega: Float?,
    onMarcarListo: () -> Unit,
    onCancelar: () -> Unit,
    onAsignar: () -> Unit,
    onFinalizar: () -> Unit,
    onCompartir: () -> Unit,
    onEnviarCorreo: () -> Unit,
    onVerConfirmacion: () -> Unit,
    onEditarEntrega: () -> Unit,
    onEliminar: () -> Unit,
    onVerHistorial: () -> Unit,
    modifier: Modifier = Modifier
) {

    var detalleExpandido by rememberSaveable {
        mutableStateOf(false)
    }

    val formatoMoneda = remember {
        NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CL")
        )
    }

    val formatoFecha = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Título: nombre del cliente.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        Icons.Default.Person,
                        contentDescription = null
                    )

                    Text(
                        text = pedido.cliente.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("titulo_pedido")
                    )
                }

                Text(
                    text = pedido.fechaPedido.format(formatoFecha),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = "Pedido #${pedido.idPedido}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Descripción breve: estado del pedido.
            EstadoPedido(pedido.estado)

            Text(
                text = ExportadorPedidos.descripcionEstado(pedido.estado),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("descripcion_estado")
            )

            if (progresoEntrega != null) {

                LinearProgressIndicator(
                    progress = { progresoEntrega.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("progreso_entrega")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Column {

                    Text(
                        text = pedido.cliente.direccion,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = pedido.cliente.comuna.nombre,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (repartidor != null) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        Icons.Default.DeliveryDining,
                        contentDescription = null
                    )

                    Text("Repartidor: $repartidor")
                }
            }

            // Semana 9: tamaño y preferencias de entrega.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.LocalPizza,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = "Tamaño: ${pedido.tamano.nombre}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("tamano_pedido")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    text = "Entrega: ${pedido.preferencias.descripcion()}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preferencias_pedido")
                )

                if (pedido.estado == "En preparación" || pedido.estado == "Listo") {
                    IconButton(
                        onClick = onEditarEntrega,
                        enabled = !cargando,
                        modifier = Modifier.testTag("boton_editar_entrega")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar preferencias de entrega")
                    }
                }
            }

            HorizontalDivider()

            pedido.productos.forEachIndexed { indice, producto ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(
                        text = producto.nombre,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "x${pedido.cantidades[indice]}",
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            TextButton(
                onClick = {
                    detalleExpandido = !detalleExpandido
                },
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    if (detalleExpandido) {
                        "Ocultar detalle económico"
                    } else {
                        "Ver detalle económico"
                    }
                )

                Icon(
                    imageVector = if (detalleExpandido) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = null
                )
            }

            AnimatedVisibility(
                visible = detalleExpandido,
                enter = fadeIn(tween(400)) + expandVertically(),
                exit = fadeOut(tween(250)) + shrinkVertically()
            ) {

              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                if (
                    pedido.estado == "Cancelado" ||
                    pedido.estado == "Rechazado"
                ) {

                    Text(
                        text = "Desglose original de la solicitud",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                FilaDetallePedido(
                    titulo = "Subtotal",
                    valor = formatoMoneda.format(
                        pedido.calcularSubtotal()
                    )
                )


                FilaDetallePedido(
                    titulo = "Descuento aplicado",
                    valor = "-${formatoMoneda.format(
                        pedido.calcularDescuento()
                    )}"
                )

                if (
                    pedido.fechaInicioPromocion != null &&
                    pedido.fechaFinPromocion != null &&
                    pedido.calcularDescuento() > 0.0
                ) {

                    Text(
                        text = "Descuentos calculados según las condiciones " +
                                "vigentes al registrar el pedido.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilaDetallePedido(
                    titulo = "IVA (19%)",
                    valor = formatoMoneda.format(
                        pedido.calcularImpuesto()
                    )
                )
              }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Total",
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = formatoMoneda.format(
                        pedido.calcularTotal()
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            when (pedido.estado) {

                "En preparación" -> {

                    Button(
                        onClick = onMarcarListo,
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Default.Check,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Marcar como listo")
                    }

                    OutlinedButton(
                        onClick = onCancelar,
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Text(
                            text = "Cancelar pedido",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                "Listo" -> {

                    Button(
                        onClick = onAsignar,
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Default.DeliveryDining,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Asignar repartidor")
                    }
                }

                "En camino" -> {

                    Button(
                        onClick = onFinalizar,
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Finalizar entrega")
                    }
                }

                "Entregado" -> {

                    Text(
                        text = "Entrega completada correctamente.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                "Cancelado" -> {

                    Text(
                        text = "Pedido cancelado. Ingredientes devueltos al inventario.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                "Rechazado" -> {

                    Text(
                        text = "Pedido rechazado por stock insuficiente. El inventario no fue modificado.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Compartir (intents implícitos) y ver la confirmación (intent explícito).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                OutlinedButton(
                    onClick = onCompartir,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("boton_compartir")
                ) {

                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(Modifier.width(4.dp))

                    Text("Compartir")
                }

                OutlinedButton(
                    onClick = onEnviarCorreo,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("boton_correo")
                ) {

                    Icon(
                        Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(Modifier.width(4.dp))

                    Text("Correo")
                }
            }

            TextButton(
                onClick = onVerConfirmacion,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boton_ver_confirmacion")
            ) {

                Icon(
                    Icons.Default.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text("Ver confirmación del pedido")
            }

            // Semana 9: historial del pedido y eliminación.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                TextButton(
                    onClick = onVerHistorial,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("boton_historial_pedido")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Historial")
                }

                if (pedido.estado in Pedido.ESTADOS_ELIMINABLES) {
                    TextButton(
                        onClick = onEliminar,
                        enabled = !cargando,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("boton_eliminar_pedido")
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
}

@Composable
private fun EstadoPedido(estado: String) {

    val colorFondo = when (estado) {

        "Cancelado", "Rechazado" ->
            MaterialTheme.colorScheme.errorContainer

        "Entregado" ->
            MaterialTheme.colorScheme.secondaryContainer

        "Listo", "En camino" ->
            MaterialTheme.colorScheme.tertiaryContainer

        else ->
            MaterialTheme.colorScheme.primaryContainer
    }

    val colorTexto = when (estado) {

        "Cancelado", "Rechazado" ->
            MaterialTheme.colorScheme.onErrorContainer

        "Entregado" ->
            MaterialTheme.colorScheme.onSecondaryContainer

        "Listo", "En camino" ->
            MaterialTheme.colorScheme.onTertiaryContainer

        else ->
            MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = colorFondo
    ) {

        Text(
            text = estado,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 6.dp
            ),
            color = colorTexto,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun FilaDetallePedido(
    titulo: String,
    valor: String
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(titulo)

        Text(
            text = valor,
            fontWeight = FontWeight.Medium
        )
    }
}



@Composable
private fun DialogoAsignarRepartidor(
    pedido: Pedido,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit
) {

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.DeliveryDining,
                contentDescription = null
            )
        },
        title = {
            Text("Asignar repartidor")
        },
        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "Pedido #${pedido.idPedido}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider()

                Text(
                    text = "Cliente",
                    style = MaterialTheme.typography.labelMedium
                )

                Text(pedido.cliente.nombre)

                Text(
                    text = "Dirección de entrega",
                    style = MaterialTheme.typography.labelMedium
                )

                Text(pedido.cliente.direccion)

                Text(
                    text = "Zona de reparto",
                    style = MaterialTheme.typography.labelMedium
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = pedido.cliente.comuna.nombre,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Se asignará automáticamente un repartidor disponible en la comuna del cliente.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Si no hay repartidores disponibles en esta zona, el pedido permanecerá en estado Listo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {

            TextButton(
                onClick = onConfirmar
            ) {
                Text("Asignar")
            }
        },
        dismissButton = {

            TextButton(
                onClick = onDismiss
            ) {
                Text("Volver")
            }
        }
    )
}


/** Filtros avanzados y orden de la lista de pedidos (semana 9). */
@Composable
private fun FiltrosAvanzados(
    tamano: TamanoPizza?,
    onTamano: (TamanoPizza?) -> Unit,
    comuna: Comuna?,
    onComuna: (Comuna?) -> Unit,
    dias: Int?,
    onDias: (Int?) -> Unit,
    totalMinimo: String,
    onTotalMinimo: (String) -> Unit,
    orden: OrdenPedidos,
    onOrden: (OrdenPedidos) -> Unit,
    onLimpiar: () -> Unit
) {

    Card(modifier = Modifier.fillMaxWidth()) {

        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text("Tamaño", style = MaterialTheme.typography.labelLarge)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = tamano == null, onClick = { onTamano(null) }, label = { Text("Todos") })
                TamanoPizza.entries.forEach { opcion ->
                    FilterChip(
                        selected = tamano == opcion,
                        onClick = { onTamano(opcion) },
                        label = { Text(opcion.nombre) }
                    )
                }
            }

            Text("Fecha", style = MaterialTheme.typography.labelLarge)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(null to "Todas", 0 to "Hoy", 7 to "Últimos 7 días", 30 to "Últimos 30 días")
                    .forEach { (valor, texto) ->
                        FilterChip(
                            selected = dias == valor,
                            onClick = { onDias(valor) },
                            label = { Text(texto) },
                            modifier = Modifier.testTag("fecha_${valor ?: "todas"}")
                        )
                    }
            }

            SelectorOpcion(
                titulo = "Comuna",
                actual = comuna?.nombre ?: "Todas",
                opciones = listOf<Comuna?>(null) + Comuna.entries,
                texto = { it?.nombre ?: "Todas" },
                onElegir = onComuna,
                etiqueta = "selector_comuna"
            )

            SelectorOpcion(
                titulo = "Ordenar por",
                actual = orden.nombre,
                opciones = OrdenPedidos.entries.toList(),
                texto = { it.nombre },
                onElegir = onOrden,
                etiqueta = "selector_orden"
            )

            OutlinedTextField(
                value = totalMinimo,
                onValueChange = onTotalMinimo,
                label = { Text("Total mínimo (CLP)") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campo_total_minimo")
            )

            TextButton(onClick = onLimpiar) { Text("Limpiar filtros") }
        }
    }
}

/** Menú desplegable simple para elegir una opción. */
@Composable
fun <T> SelectorOpcion(
    titulo: String,
    actual: String,
    opciones: List<T>,
    texto: (T) -> String,
    onElegir: (T) -> Unit,
    etiqueta: String
) {

    var abierto by remember { mutableStateOf(false) }

    Box {

        OutlinedButton(
            onClick = { abierto = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(etiqueta)
        ) {
            Text("$titulo: $actual", modifier = Modifier.weight(1f))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }

        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(texto(opcion)) },
                    onClick = {
                        abierto = false
                        onElegir(opcion)
                    }
                )
            }
        }
    }
}
