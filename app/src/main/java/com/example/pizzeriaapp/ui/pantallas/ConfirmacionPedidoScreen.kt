package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.Pedido

/**
 * Confirmación de un pedido. Se abre desde la lista (intent explícito),
 * desde una notificación o desde un enlace externo
 * (`pizzeriaapp://pedido/{id}` o `https://pizzeria.example.com/pedido/{id}`).
 *
 * @param idPedido id leído del intent; `null` si el enlace no es válido.
 * @param pedido pedido encontrado, o `null` si no existe.
 * @param cargando `true` mientras se cargan los datos.
 */
@Composable
fun ConfirmacionPedidoScreen(
    idPedido: Int?,
    pedido: Pedido?,
    repartidor: String?,
    cargando: Boolean,
    onVerPedidos: () -> Unit,
    onCompartir: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        when {

            cargando -> Unit

            idPedido == null -> MensajeSinPedido(
                texto = "El enlace no corresponde a un pedido válido.",
                onVerPedidos = onVerPedidos
            )

            pedido == null -> MensajeSinPedido(
                texto = "No encontramos el pedido #$idPedido.",
                onVerPedidos = onVerPedidos
            )

            else -> DetalleConfirmacion(
                pedido = pedido,
                repartidor = repartidor,
                onVerPedidos = onVerPedidos,
                onCompartir = onCompartir
            )
        }
    }
}

@Composable
private fun DetalleConfirmacion(
    pedido: Pedido,
    repartidor: String?,
    onVerPedidos: () -> Unit,
    onCompartir: () -> Unit
) {

    Icon(
        Icons.Default.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(64.dp)
    )

    Text(
        text = "Pedido #${pedido.idPedido}",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("titulo_confirmacion")
    )

    Text(
        text = ExportadorPedidos.descripcionEstado(pedido.estado),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.testTag("estado_confirmacion")
    )

    Card(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Fila("Cliente", pedido.cliente.nombre)
            Fila("Dirección", "${pedido.cliente.direccion}, ${pedido.cliente.comuna.nombre}")
            Fila("Estado", pedido.estado)
            repartidor?.let { Fila("Repartidor", it) }

            HorizontalDivider()

            Text(
                text = ExportadorPedidos.describirProductos(pedido),
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider()

            Fila("Total", ExportadorPedidos.formatearMoneda(pedido.calcularTotal()))
        }
    }

    Button(
        onClick = onCompartir,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .testTag("boton_compartir_confirmacion")
    ) {
        Icon(Icons.Default.Share, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Compartir pedido")
    }

    OutlinedButton(
        onClick = onVerPedidos,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .testTag("boton_ver_pedidos")
    ) {
        Icon(Icons.Default.ReceiptLong, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Ver todos los pedidos")
    }
}

@Composable
private fun MensajeSinPedido(
    texto: String,
    onVerPedidos: () -> Unit
) {

    Icon(
        Icons.Default.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(64.dp)
    )

    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.testTag("mensaje_sin_pedido")
    )

    OutlinedButton(
        onClick = onVerPedidos,
        modifier = Modifier.testTag("boton_ver_pedidos")
    ) {
        Text("Ver todos los pedidos")
    }
}

@Composable
private fun Fila(titulo: String, valor: String) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(
            text = titulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.width(16.dp))

        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
