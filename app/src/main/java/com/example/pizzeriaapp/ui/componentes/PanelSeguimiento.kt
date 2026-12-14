package com.example.pizzeriaapp.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.sincronizacion.ResultadoSincronizacion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Panel de la pantalla de repartidores que muestra:
 * - si el servicio de seguimiento está activo, con botones para iniciarlo
 *   o detenerlo;
 * - el avance de cada pedido en camino;
 * - la última sincronización por Wi-Fi y un botón para sincronizar ahora
 *   (envía un broadcast al receptor).
 */
@Composable
fun PanelSeguimiento(
    pedidosEnCamino: List<Pedido>,
    asignaciones: Map<Int, String>,
    progreso: Map<Int, Float>,
    servicioActivo: Boolean,
    ultimaSincronizacion: ResultadoSincronizacion?,
    onIniciarSeguimiento: () -> Unit,
    onDetenerSeguimiento: () -> Unit,
    onSincronizar: () -> Unit,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("panel_seguimiento")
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
                    Icons.Default.DeliveryDining,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Seguimiento de entregas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (servicioActivo) {
                    "Servicio activo: notificará cuando los pedidos lleguen, aunque cierres la app."
                } else {
                    "Servicio detenido."
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("estado_servicio")
            )

            if (pedidosEnCamino.isEmpty()) {

                Text(
                    text = "No hay pedidos en camino. Asigna un repartidor a un pedido listo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

            } else {

                pedidosEnCamino.forEach { pedido ->

                    val id = pedido.idPedido ?: return@forEach

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("entrega_$id")
                    ) {

                        Text(
                            text = "Pedido #$id · ${pedido.cliente.nombre}" +
                                    (asignaciones[id]?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        LinearProgressIndicator(
                            progress = { (progreso[id] ?: 0f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                Button(
                    onClick = onIniciarSeguimiento,
                    enabled = !servicioActivo && pedidosEnCamino.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("boton_iniciar_servicio")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Iniciar")
                }

                OutlinedButton(
                    onClick = onDetenerSeguimiento,
                    enabled = servicioActivo,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("boton_detener_servicio")
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Detener")
                }
            }

            HorizontalDivider()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(Icons.Default.Wifi, contentDescription = null)

                Text(
                    text = textoSincronizacion(ultimaSincronizacion),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("texto_sincronizacion")
                )
            }

            OutlinedButton(
                onClick = onSincronizar,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boton_sincronizar")
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sincronizar ahora")
            }
        }
    }
}

private fun textoSincronizacion(resultado: ResultadoSincronizacion?): String {

    if (resultado == null) {
        return "Los pedidos se sincronizan al conectarse a una red Wi-Fi."
    }

    val hora = SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("es-CL"))
        .format(Date(resultado.fechaMs))

    return "Última sincronización $hora: ${resultado.sincronizados} de " +
            "${resultado.totalPedidos} pedidos actualizados."
}
