package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.calcularCapacidad
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import com.example.pizzeriaapp.datos.utils.ReflectionUtils
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProductosScreen(
    productos: List<Producto>,
    inventario: Map<String, Int>,
    modifier: Modifier = Modifier
) {

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {

        val columnas = when {
            maxWidth >= 1000.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        val margen = if (maxWidth >= 600.dp) {
            24.dp
        } else {
            20.dp
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnas),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 1200.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
            contentPadding = PaddingValues(margen),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item(
                span = { GridItemSpan(maxLineSpan) }
            ) {

                Column {

                    Text(
                        text = "Catálogo de productos",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Consulta nuestras pizzas, precios e ingredientes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(
                span = { GridItemSpan(maxLineSpan) }
            ) {
                TarjetaPromocion()
            }

            item(
                span = { GridItemSpan(maxLineSpan) }
            ) {

                Text(
                    text = "Productos disponibles (${productos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (productos.isEmpty()) {

                item(
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Text("No hay productos en el catálogo.")
                }

            } else {

                items(
                    items = productos,
                    key = { "${it.nombre}-${it.categoria}" }
                ) { producto ->

                    TarjetaProducto(
                        producto = producto,
                        inventario = inventario
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaProducto(
    producto: Producto,
    inventario: Map<String, Int>
) {

    val formatoMoneda = NumberFormat.getCurrencyInstance(
        Locale.forLanguageTag("es-CL")
    )

    // Cálculo centralizado en el módulo datos (ProductoExtensions.kt).
    val unidadesDisponibles = producto.calcularCapacidad(inventario)

    val disponible = unidadesDisponibles > 0

    val promocionable =
        ReflectionUtils.esPromocionable(producto)

    val porcentaje =
        ReflectionUtils.obtenerPorcentajePromocion(producto)

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {

                    Icon(
                        imageVector = Icons.Default.LocalPizza,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(16.dp)
                            .size(40.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {

                    Text(
                        text = producto.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = producto.categoria,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = formatoMoneda.format(producto.precio),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (disponible) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                }
            ) {

                Text(
                    text = if (disponible) {
                        "Disponible"
                    } else {
                        "Sin stock"
                    },
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    ),
                    color = if (disponible) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Text(
                text = "Capacidad de preparación: $unidadesDisponibles",
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider()

            Text(
                text = "Ingredientes por unidad",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            producto.ingredientes.forEach { (ingrediente, cantidad) ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(ingrediente)

                    Text(
                        text = "$cantidad u.",
                        fontWeight = FontWeight.Medium
                    )
                }
            }


            if (promocionable) {

                val promocionActiva =
                    ConfiguracionPromocional.estaActiva()

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = if (promocionActiva) {
                            "$porcentaje% de descuento promocional vigente"
                        } else {
                            "Elegible para promoción del $porcentaje%"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (promocionActiva) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Text(
                    text = if (promocionActiva) {
                        "El descuento se aplicará automáticamente al pedido."
                    } else {
                        "Actualmente fuera del período promocional."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
private fun TarjetaPromocion() {

    val promocionActiva =
        ConfiguracionPromocional.estaActiva()

    val formatoFecha = DateTimeFormatter.ofPattern(
        "dd/MM/yyyy"
    )

    val inicio = ConfiguracionPromocional.fechaInicio
        .format(formatoFecha)

    val fin = ConfiguracionPromocional.fechaFin
        .format(formatoFecha)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (promocionActiva) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    imageVector = Icons.Default.LocalOffer,
                    contentDescription = null
                )

                Text(
                    text = if (promocionActiva) {
                        "¡Promoción vigente!"
                    } else {
                        "Promoción no vigente"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "15% de descuento en pizzas promocionables.",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Período: $inicio al $fin",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Descuento no acumulable con otras promociones.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

