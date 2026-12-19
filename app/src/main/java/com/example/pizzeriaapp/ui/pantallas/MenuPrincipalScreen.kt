package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.theme.gradientePrincipal
import com.example.pizzeriaapp.utilidades.ClaseAnchoPantalla

/** Opciones del menú principal, en el orden en que se muestran. */
val OPCIONES_MENU_PRINCIPAL = listOf(
    Pantalla.PEDIDOS,
    Pantalla.NUEVO_PEDIDO,
    Pantalla.CLIENTES,
    Pantalla.REPARTIDORES,
    Pantalla.PRODUCTOS,
    Pantalla.INVENTARIO,
    Pantalla.RESUMEN,
    Pantalla.HISTORIAL
)

/**
 * Pantalla principal (semana 8, paso 2).
 *
 * Muestra el logo como imagen, un texto con el resumen del día y botones
 * para ir a pedidos, clientes, repartidores y el resto de las secciones.
 * Usa Column, Row y Box, y se adapta al ancho disponible:
 * - compacta (teléfono vertical): todo en una columna, un botón por fila;
 * - mediana: botones en dos columnas;
 * - expandida (tablet u horizontal): encabezado a la izquierda y botones
 *   en tres columnas a la derecha.
 *
 * @param pedidosEnCamino pedidos que el servicio está siguiendo.
 * @param onAbrir abre la pantalla elegida (intent explícito).
 */
@Composable
fun MenuPrincipalScreen(
    resumen: ResumenPizzeria,
    pedidosEnCamino: Int,
    onAbrir: (Pantalla) -> Unit,
    modifier: Modifier = Modifier
) {

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {

        val claseAncho = ClaseAnchoPantalla.desde(maxWidth.value)

        val etiqueta = when (claseAncho) {
            ClaseAnchoPantalla.COMPACTA -> "menu_compacto"
            ClaseAnchoPantalla.MEDIANA -> "menu_mediano"
            ClaseAnchoPantalla.EXPANDIDA -> "menu_expandido"
        }

        if (claseAncho == ClaseAnchoPantalla.EXPANDIDA) {

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(etiqueta)
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    EncabezadoMenu(
                        resumen = resumen,
                        pedidosEnCamino = pedidosEnCamino
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1.4f)
                        .verticalScroll(rememberScrollState())
                ) {

                    CuadriculaOpciones(
                        columnas = claseAncho.columnasMenu,
                        onAbrir = onAbrir
                    )
                }
            }

        } else {

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .testTag(etiqueta)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                EncabezadoMenu(
                    resumen = resumen,
                    pedidosEnCamino = pedidosEnCamino
                )

                CuadriculaOpciones(
                    columnas = claseAncho.columnasMenu,
                    onAbrir = onAbrir
                )
            }
        }
    }
}

/** Logo, nombre de la pizzería y texto de resumen. */
@Composable
private fun EncabezadoMenu(
    resumen: ResumenPizzeria,
    pedidosEnCamino: Int
) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradientePrincipal())
            .padding(20.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Image(
                painter = painterResource(id = R.drawable.logo_pizzeria),
                contentDescription = "Logo de PizzeriaApp",
                modifier = Modifier
                    .size(88.dp)
                    .testTag("logo_pizzeria")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {

                Text(
                    text = "PizzeriaApp",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = "Pedidos, clientes y repartos en un solo lugar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                text = "Resumen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = textoResumen(resumen, pedidosEnCamino),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("texto_resumen")
            )
        }
    }
}

/** Botones de navegación repartidos en [columnas] columnas. */
@Composable
private fun CuadriculaOpciones(
    columnas: Int,
    onAbrir: (Pantalla) -> Unit
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        OPCIONES_MENU_PRINCIPAL.chunked(columnas).forEach { fila ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                fila.forEach { opcion ->

                    ElevatedButton(
                        onClick = { onAbrir(opcion) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .testTag("boton_ir_${opcion.name}")
                    ) {

                        Icon(
                            imageVector = opcion.icono,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )

                        Spacer(Modifier.width(12.dp))

                        Text(
                            text = opcion.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Completa la última fila para que los botones midan lo mismo.
                repeat(columnas - fila.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

/** Texto breve con los números del día. */
fun textoResumen(resumen: ResumenPizzeria, pedidosEnCamino: Int): String {

    val pedidos = when (resumen.totalPedidos) {
        0 -> "Aún no hay pedidos registrados"
        1 -> "1 pedido registrado"
        else -> "${resumen.totalPedidos} pedidos registrados"
    }

    return "$pedidos, ${resumen.pedidosPendientes} pendientes y " +
            "$pedidosEnCamino en camino. " +
            "Clientes: ${resumen.totalClientes}. " +
            "Ventas: ${ExportadorPedidos.formatearMoneda(resumen.totalVentas)}."
}
