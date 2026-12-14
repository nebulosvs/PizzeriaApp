package com.example.pizzeriaapp.ui.pantallas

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
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.Pedido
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
    onVerConfirmacion: (Int) -> Unit = {}
) {

    var filtro by rememberSaveable {
        mutableStateOf(filtroInicial)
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

    val pedidosFiltrados = pedidos
        .filter {
            filtro == "Todos" || it.estado == filtro
        }
        .sortedByDescending { it.idPedido ?: 0 }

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
                                "No hay pedidos con este estado."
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
                    modifier = Modifier.testTag("pedido_$id")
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

            if (detalleExpandido) {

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
