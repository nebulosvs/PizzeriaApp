package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.bitacora.RegistroActividad
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.seguimiento.SimuladorEntregas
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import java.time.LocalDate

/**
 * Portal del cliente (semana 9): sus pedidos con el avance de la entrega en
 * tiempo real, el historial de sus actividades y las promociones vigentes.
 * Las pestañas cambian con Fade In / Fade Out.
 */
@Composable
fun PortalClienteScreen(
    nombreCliente: String,
    pedidos: List<Pedido>,
    asignaciones: Map<Int, String>,
    progreso: Map<Int, Float>,
    actividades: List<RegistroActividad>,
    onVerPedido: (Int) -> Unit
) {

    var pestana by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {

        Text(
            text = "Hola, $nombreCliente",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )

        TabRow(selectedTabIndex = pestana) {
            Tab(
                selected = pestana == 0,
                onClick = { pestana = 0 },
                text = { Text("Mis pedidos") },
                icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                modifier = Modifier.testTag("pestana_pedidos")
            )
            Tab(
                selected = pestana == 1,
                onClick = { pestana = 1 },
                text = { Text("Historial") },
                icon = { Icon(Icons.Default.History, contentDescription = null) },
                modifier = Modifier.testTag("pestana_historial")
            )
            Tab(
                selected = pestana == 2,
                onClick = { pestana = 2 },
                text = { Text("Promociones") },
                icon = { Icon(Icons.Default.LocalOffer, contentDescription = null) },
                modifier = Modifier.testTag("pestana_promociones")
            )
        }

        AnimatedContent(
            targetState = pestana,
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
            label = "pestana_portal"
        ) { seleccion ->

            when (seleccion) {
                0 -> MisPedidos(pedidos, asignaciones, progreso, onVerPedido)
                1 -> MiHistorial(actividades)
                else -> Promociones()
            }
        }
    }
}

@Composable
private fun MisPedidos(
    pedidos: List<Pedido>,
    asignaciones: Map<Int, String>,
    progreso: Map<Int, Float>,
    onVerPedido: (Int) -> Unit
) {

    if (pedidos.isEmpty()) {
        Text(
            text = "Todavía no tienes pedidos.",
            modifier = Modifier.padding(16.dp)
        )
        return
    }

    val ordenados = pedidos.sortedByDescending { it.idPedido ?: 0 }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("lista_mis_pedidos")
    ) {
        items(ordenados, key = { it.idPedido ?: 0 }) { pedido ->

            val id = pedido.idPedido ?: return@items

            Card(
                onClick = { onVerPedido(id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(fadeInSpec = tween(400), fadeOutSpec = tween(250))
            ) {
                Column(Modifier.padding(12.dp)) {

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pedido #$id", fontWeight = FontWeight.Bold)
                        Text(pedido.estado, color = MaterialTheme.colorScheme.primary)
                    }

                    Text(
                        text = "${pedido.tamano.nombre} · ${pedido.fechaPedido} · " +
                                ExportadorPedidos.formatearMoneda(pedido.calcularTotal()),
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "Entrega: ${pedido.preferencias.descripcion()}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (pedido.estado == SimuladorEntregas.ESTADO_EN_CAMINO) {

                        val avance by animateFloatAsState(
                            targetValue = progreso[id] ?: 0f,
                            animationSpec = tween(500),
                            label = "avance_$id"
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "En camino con ${asignaciones[id] ?: "un repartidor"} " +
                                    "(${(avance * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall
                        )

                        LinearProgressIndicator(
                            progress = { avance },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiHistorial(actividades: List<RegistroActividad>) {

    if (actividades.isEmpty()) {
        Text("Aún no hay actividad en tu cuenta.", modifier = Modifier.padding(16.dp))
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(actividades, key = { it.id }) { registro ->
            TarjetaActividad(registro)
        }
    }
}

@Composable
private fun Promociones() {

    val hoy = LocalDate.now()
    val activa = ConfiguracionPromocional.estaActiva(hoy)
    val inicio = ConfiguracionPromocional.fechaInicio
    val fin = ConfiguracionPromocional.fechaFin

    Column(Modifier.padding(16.dp)) {

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {

                Text(
                    text = if (activa) "Promoción vigente" else "Sin promociones hoy",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Del ${inicio.dayOfMonth}/${inicio.monthValue} al " +
                            "${fin.dayOfMonth}/${fin.monthValue}: descuento en pizzas " +
                            "seleccionadas y 10% adicional llevando más de 3 pizzas.",
                    style = MaterialTheme.typography.bodyMedium
                )

                if (activa) {
                    Text(
                        text = "Te avisaremos con una notificación una vez al día mientras dure.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}
