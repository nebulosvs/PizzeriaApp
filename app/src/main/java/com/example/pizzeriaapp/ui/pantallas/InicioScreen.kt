package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria
import com.example.pizzeriaapp.ui.theme.gradientePrincipal
import com.example.pizzeriaapp.ui.theme.gradienteVentas
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.Dp

@Composable
fun InicioScreen(
    resumen: ResumenPizzeria,
    modifier: Modifier = Modifier
) {

    val formatoMoneda = NumberFormat.getCurrencyInstance(
        Locale.forLanguageTag("es-CL")
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {

        val pantallaAmplia = maxWidth >= 600.dp

        val formatoHorizontal =
            maxWidth > maxHeight

        val tabletVertical =
            pantallaAmplia && !formatoHorizontal

        val espacio = if (tabletVertical) {
            24.dp
        } else {
            16.dp
        }

        val margen = if (pantallaAmplia) {
            24.dp
        } else {
            16.dp
        }

        val alturaDisponible = maxHeight

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 1200.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = alturaDisponible)
                .padding(margen),
            verticalArrangement = if (tabletVertical) {
                Arrangement.spacedBy(
                    espacio,
                    Alignment.CenterVertically
                )
            } else {
                Arrangement.spacedBy(espacio)
            }
        ) {

            EncabezadoBienvenida(
                ampliado = tabletVertical
            )

            if (pantallaAmplia && formatoHorizontal) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {

                    SeccionResumenGeneral(
                        resumen = resumen,
                        ampliado = false,
                        modifier = Modifier.weight(1f)
                    )

                    SeccionEstadosPedidos(
                        resumen = resumen,
                        modifier = Modifier.weight(1f)
                    )
                }

            } else {

                SeccionResumenGeneral(
                    resumen = resumen,
                    ampliado = tabletVertical
                )

                SeccionEstadosPedidos(
                    resumen = resumen
                )
            }

            TarjetaVentas(
                total = formatoMoneda.format(resumen.totalVentas)
            )

            Spacer(
                modifier = Modifier.height(4.dp)
            )
        }
    }
}

@Composable
private fun SeccionResumenGeneral(
    resumen: ResumenPizzeria,
    ampliado: Boolean = false,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(
            if (ampliado) 24.dp else 16.dp
        )
    ) {

        Text(
            text = "Resumen general",
            style = MaterialTheme.typography.titleLarge
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            TarjetaIndicador(
                titulo = "Clientes",
                valor = resumen.totalClientes.toString(),
                icono = Icons.Default.People,
                modifier = Modifier.weight(1f),
                ampliado = ampliado
            )

            TarjetaIndicador(
                titulo = "Pedidos",
                valor = resumen.totalPedidos.toString(),
                icono = Icons.Default.ReceiptLong,
                modifier = Modifier.weight(1f),
                ampliado = ampliado
            )
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {

                    Text(
                        text = "Último cliente registrado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = resumen.ultimoCliente
                            ?: "Sin clientes registrados",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SeccionEstadosPedidos(
    resumen: ResumenPizzeria,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = "Estado de los pedidos",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                FilaEstado(
                    titulo = "Pendientes",
                    cantidad = resumen.pedidosPendientes,
                    color = MaterialTheme.colorScheme.tertiary
                )

                HorizontalDivider()

                FilaEstado(
                    titulo = "Completados",
                    cantidad = resumen.pedidosCompletados,
                    color = MaterialTheme.colorScheme.secondary
                )

                HorizontalDivider()

                FilaEstado(
                    titulo = "Cancelados",
                    cantidad = resumen.pedidosCancelados,
                    color = MaterialTheme.colorScheme.error
                )

                HorizontalDivider()

                FilaEstado(
                    titulo = "Rechazados",
                    cantidad = resumen.pedidosRechazados,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EncabezadoBienvenida(
    ampliado: Boolean = false
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradientePrincipal())
            .padding(
                horizontal = if (ampliado) 32.dp else 20.dp,
                vertical = if (ampliado) 40.dp else 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Box(
            modifier = Modifier
                .size(if (ampliado) 96.dp else 76.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = Icons.Default.LocalPizza,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(
                    if (ampliado) 60.dp else 48.dp
                )
            )
        }

        Text(
            text = "Bienvenidos a la mejor pizzería de la ciudad",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Panel de administración",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFFFE3E7),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TarjetaIndicador(
    titulo: String,
    valor: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    ampliado: Boolean = false
) {

    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (ampliado) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(
                if (ampliado) 12.dp else 8.dp
            )
        ) {

            Box(
                modifier = Modifier
                    .size(if (ampliado) 56.dp else 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = valor,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilaEstado(
    titulo: String,
    cantidad: Int,
    color: Color
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )

        Text(
            text = titulo,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = cantidad.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun TarjetaVentas(
    total: String
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradienteVentas())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "Total de ventas",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )

            Icon(
                imageVector = Icons.Default.TrendingUp,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = total,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            text = "Pedidos entregados",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFE2F4E9)
        )
    }
}