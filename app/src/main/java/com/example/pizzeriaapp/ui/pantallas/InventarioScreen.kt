package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.pizzeriaapp.datos.utils.ConfiguracionInventario

@Composable
fun InventarioScreen(
    inventario: Map<String, Int>,
    modifier: Modifier = Modifier
) {

    val totalIngredientes = inventario.size

    val totalUnidades = inventario.values.sum()

    val ingredientesStockBajo = inventario.values.count {
        it <= ConfiguracionInventario.UMBRAL_STOCK_BAJO
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {

            Text(
                text = "Inventario de ingredientes",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Consulta las existencias y el estado del stock.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                IndicadorInventario(
                    titulo = "Ingredientes",
                    valor = totalIngredientes.toString(),
                    icono = Icons.Default.Inventory2,
                    modifier = Modifier.weight(1f)
                )

                IndicadorInventario(
                    titulo = "Unidades",
                    valor = totalUnidades.toString(),
                    icono = Icons.Default.Warehouse,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (ingredientesStockBajo > 0) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                )
            ) {

                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Icon(
                        imageVector = if (ingredientesStockBajo > 0) {
                            Icons.Default.Warning
                        } else {
                            Icons.Default.CheckCircle
                        },
                        contentDescription = null
                    )

                    Column {

                        Text(
                            text = "Estado del inventario",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = if (ingredientesStockBajo > 0) {
                                "$ingredientesStockBajo ingrediente(s) con stock bajo o agotado."
                            } else {
                                "Todos los ingredientes tienen stock suficiente."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        item {

            Text(
                text = "Detalle de existencias",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (inventario.isEmpty()) {

            item {
                Text("No hay ingredientes registrados.")
            }

        } else {

            items(
                items = inventario.entries.toList(),
                key = { it.key }
            ) { ingrediente ->

                TarjetaIngrediente(
                    nombre = ingrediente.key,
                    cantidad = ingrediente.value,
                    cantidadInicial = ConfiguracionInventario
                        .obtenerCantidadInicial(ingrediente.key)
                        ?: ingrediente.value.coerceAtLeast(1)
                )
            }
        }

        item {

            Text(
                text = "Se considera stock bajo cuando quedan " +
                        "${ConfiguracionInventario.UMBRAL_STOCK_BAJO} unidades o menos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IndicadorInventario(
    titulo: String,
    valor: String,
    icono: ImageVector,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun TarjetaIngrediente(
    nombre: String,
    cantidad: Int,
    cantidadInicial: Int
) {

    val progreso = (
            cantidad.toFloat() /
                    cantidadInicial.coerceAtLeast(1)
            ).coerceIn(0f, 1f)

    val estado = when {

        cantidad == 0 -> "Agotado"

        cantidad <= ConfiguracionInventario.UMBRAL_STOCK_BAJO -> "Stock bajo"

        else -> "Disponible"
    }

    val colorEstado = when {

        cantidad == 0 ->
            MaterialTheme.colorScheme.error

        cantidad <= ConfiguracionInventario.UMBRAL_STOCK_BAJO ->
            Color(0xFFD97706)

        else ->
            MaterialTheme.colorScheme.primary
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "$cantidad u.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = colorEstado,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = estado,
                    color = colorEstado,
                    style = MaterialTheme.typography.labelMedium
                )

                Text(
                    text = "${(progreso * 100).roundToInt()}% del stock inicial",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
