package com.example.pizzeriaapp.ui.componentes

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.ui.estado.BorradorPedidoUi
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SeccionBorradores(
    borradores: List<BorradorPedidoUi>,
    cargando: Boolean,
    onCombinar: (Int, Int) -> Unit,
    onEliminar: (Int) -> Unit,
    onRegistrar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {

    var seleccionados by remember {
        mutableStateOf(setOf<Int>())
    }

    var borradorEliminar by remember {
        mutableStateOf<BorradorPedidoUi?>(null)
    }

    var borradorRegistrar by remember {
        mutableStateOf<BorradorPedidoUi?>(null)
    }

    val formatoMoneda = remember {
        NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CL")
        )
    }

    LaunchedEffect(borradores) {

        val idsDisponibles = borradores.map {
            it.idTemporal
        }.toSet()

        seleccionados = seleccionados.intersect(
            idsDisponibles
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        HorizontalDivider()

        Text(
            text = "Borradores guardados (${borradores.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Los borradores no reservan ingredientes " +
                    "ni generan pedidos hasta su confirmación.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (borradores.isEmpty()) {

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment =
                        Alignment.CenterHorizontally,
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )

                    Text("No hay borradores guardados.")

                    Text(
                        text = "Guarda un pedido para combinarlo " +
                                "o registrarlo posteriormente.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

        } else {

            Text(
                text = "Selecciona dos borradores del mismo " +
                        "cliente para combinarlos.",
                style = MaterialTheme.typography.bodyMedium
            )

            borradores.forEach { borrador ->

                TarjetaBorrador(
                    borrador = borrador,
                    seleccionado =
                        borrador.idTemporal in seleccionados,
                    seleccionHabilitada =
                        !cargando &&
                                (
                                        seleccionados.size < 2 ||
                                                borrador.idTemporal in seleccionados
                                        ),
                    cargando = cargando,
                    formatoMoneda = formatoMoneda,
                    onSeleccionar = { seleccionado ->

                        seleccionados = if (seleccionado) {

                            seleccionados + borrador.idTemporal

                        } else {

                            seleccionados - borrador.idTemporal
                        }
                    },
                    onEliminar = {
                        borradorEliminar = borrador
                    },
                    onRegistrar = {
                        borradorRegistrar = borrador
                    }
                )
            }

            Button(
                onClick = {

                    val ids = seleccionados.toList()

                    if (ids.size == 2) {

                        onCombinar(
                            ids[0],
                            ids[1]
                        )
                    }
                },
                enabled =
                    !cargando && seleccionados.size == 2,
                modifier = Modifier.fillMaxWidth()
            ) {

                Icon(
                    Icons.Default.MergeType,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    "Combinar borradores (${seleccionados.size}/2)"
                )
            }

            if (seleccionados.isNotEmpty()) {

                OutlinedButton(
                    onClick = {
                        seleccionados = emptySet()
                    },
                    enabled = !cargando,
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Text("Limpiar selección")
                }
            }
        }
    }

    // Confirmación de eliminación

    borradorEliminar?.let { borrador ->

        AlertDialog(
            onDismissRequest = {
                borradorEliminar = null
            },
            icon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null
                )
            },
            title = {
                Text("Eliminar borrador")
            },
            text = {

                Text(
                    "¿Deseas eliminar el borrador " +
                            "#${borrador.idTemporal}? " +
                            "Esta acción no modifica el inventario."
                )
            },
            confirmButton = {

                TextButton(
                    onClick = {

                        borradorEliminar = null

                        onEliminar(borrador.idTemporal)
                    }
                ) {

                    Text("Eliminar")
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        borradorEliminar = null
                    }
                ) {

                    Text("Volver")
                }
            }
        )
    }

    // Confirmación de registro definitivo

    borradorRegistrar?.let { borrador ->

        AlertDialog(
            onDismissRequest = {
                borradorRegistrar = null
            },
            icon = {

                Icon(
                    Icons.Default.ShoppingCart,
                    contentDescription = null
                )
            },
            title = {
                Text("Registrar pedido")
            },
            text = {

                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        "Cliente: ${borrador.pedido.cliente.nombre}"
                    )

                    Text(
                        "Total estimado: ${
                            formatoMoneda.format(
                                borrador.pedido.calcularTotal()
                            )
                        }",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Se comprobará nuevamente el inventario " +
                                "y la vigencia de los descuentos."
                    )

                    Text(
                        "Si no hay stock suficiente, el pedido " +
                                "quedará registrado como rechazado.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {

                TextButton(
                    onClick = {

                        borradorRegistrar = null

                        onRegistrar(borrador.idTemporal)
                    }
                ) {

                    Text("Registrar")
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        borradorRegistrar = null
                    }
                ) {

                    Text("Volver")
                }
            }
        )
    }
}

@Composable
private fun TarjetaBorrador(
    borrador: BorradorPedidoUi,
    seleccionado: Boolean,
    seleccionHabilitada: Boolean,
    cargando: Boolean,
    formatoMoneda: NumberFormat,
    onSeleccionar: (Boolean) -> Unit,
    onEliminar: () -> Unit,
    onRegistrar: () -> Unit
) {

    val pedido = borrador.pedido

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Checkbox(
                    checked = seleccionado,
                    onCheckedChange = onSeleccionar,
                    enabled = seleccionHabilitada
                )

                Text(
                    text = "Borrador #${borrador.idTemporal}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onEliminar,
                    enabled = !cargando
                ) {

                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar borrador",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.Person,
                    contentDescription = null
                )

                Text(pedido.cliente.nombre)
            }

            Text(
                text = pedido.cliente.comuna.nombre,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            pedido.productos.forEachIndexed { indice, producto ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = producto.nombre,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "× ${pedido.cantidades[indice]}",
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider()

            FilaImporteBorrador(
                titulo = "Subtotal",
                valor = formatoMoneda.format(
                    pedido.calcularSubtotal()
                )
            )

            FilaImporteBorrador(
                titulo = "Descuento",
                valor = "-${formatoMoneda.format(
                    pedido.calcularDescuento()
                )}"
            )

            FilaImporteBorrador(
                titulo = "IVA (19%)",
                valor = formatoMoneda.format(
                    pedido.calcularImpuesto()
                )
            )

            HorizontalDivider()

            FilaImporteBorrador(
                titulo = "Total estimado",
                valor = formatoMoneda.format(
                    pedido.calcularTotal()
                ),
                destacado = true
            )

            OutlinedButton(
                onClick = onRegistrar,
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {

                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text("Registrar este borrador")
            }
        }
    }
}

@Composable
private fun FilaImporteBorrador(
    titulo: String,
    valor: String,
    destacado: Boolean = false
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = titulo,
            fontWeight = if (destacado) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            }
        )

        Text(
            text = valor,
            fontWeight = if (destacado) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            color = if (destacado) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
