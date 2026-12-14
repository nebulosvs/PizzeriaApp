package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.Repartidor

/**
 * Equipo de reparto.
 *
 * @param panelSuperior contenido que se muestra al inicio de la lista;
 * la Activity lo usa para el panel de seguimiento de entregas.
 */
@Composable
fun RepartidoresScreen(
    repartidores: List<Repartidor>,
    asignaciones: Map<Int, String>,
    modifier: Modifier = Modifier,
    panelSuperior: @Composable () -> Unit = {}
) {

    var soloDisponibles by rememberSaveable {
        mutableStateOf(false)
    }

    val disponibles = repartidores.count {
        it.disponible
    }

    val ocupados = repartidores.size - disponibles

    val repartidoresFiltrados = repartidores.filter {

        !soloDisponibles || it.disponible
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {
            panelSuperior()
        }

        item {

            Text(
                text = "Equipo de reparto",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Consulta la disponibilidad y las zonas de nuestros repartidores.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null
                        )

                        Text(
                            text = disponibles.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text("Disponibles")
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Icon(
                            Icons.Default.DeliveryDining,
                            contentDescription = null
                        )

                        Text(
                            text = ocupados.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text("Ocupados")
                    }
                }
            }
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Solo disponibles",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = soloDisponibles,
                    onCheckedChange = {
                        soloDisponibles = it
                    }
                )
            }
        }

        item {

            Text(
                text = "Repartidores (${repartidoresFiltrados.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (repartidoresFiltrados.isEmpty()) {

            item {

                Text(
                    text = "No hay repartidores disponibles para mostrar."
                )
            }

        } else {

            items(
                items = repartidoresFiltrados,
                key = { it.contacto }
            ) { repartidor ->

                val pedidosAsignados = asignaciones
                    .filterValues {
                        it == repartidor.nombre
                    }
                    .keys
                    .toList()

                TarjetaRepartidor(
                    repartidor = repartidor,
                    pedidosAsignados = pedidosAsignados
                )
            }
        }

        item {

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.Info,
                        contentDescription = null
                    )

                    Text(
                        text = "La asignación de repartidores se realiza desde los pedidos que se encuentran en estado Listo.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaRepartidor(
    repartidor: Repartidor,
    pedidosAsignados: List<Int>
) {

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {

                    Icon(
                        Icons.Default.DeliveryDining,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(32.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = repartidor.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Repartidor",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (repartidor.disponible) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                }
            ) {

                Text(
                    text = if (repartidor.disponible) {
                        "Disponible"
                    } else {
                        "Ocupado"
                    },
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            HorizontalDivider()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(repartidor.zonaReparto)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    Icons.Default.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Text(repartidor.contacto)
            }

            if (pedidosAsignados.isNotEmpty()) {

                HorizontalDivider()

                pedidosAsignados.forEach { id ->

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )

                        Text(
                            text = "Entregando pedido #$id",
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
