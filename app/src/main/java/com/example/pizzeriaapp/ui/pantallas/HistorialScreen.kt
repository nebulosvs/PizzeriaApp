package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.bitacora.Bitacora
import com.example.pizzeriaapp.datos.bitacora.CategoriaActividad
import com.example.pizzeriaapp.datos.bitacora.FiltroActividades
import com.example.pizzeriaapp.datos.bitacora.RegistroActividad
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val FORMATO_FECHA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/** Fecha y hora local de un registro. */
fun formatearInstante(instanteMs: Long): String =
    FORMATO_FECHA.format(Instant.ofEpochMilli(instanteMs).atZone(ZoneId.systemDefault()))

/**
 * Historial de actividades (semana 9, pasos 2 y 3).
 *
 * Busca por texto, filtra por categoría y, si se abre desde un pedido o un
 * cliente, muestra solo su línea de tiempo. Las tarjetas aparecen con un
 * Fade In al filtrar ([androidx.compose.foundation.lazy.LazyItemScope.animateItem]).
 *
 * @param idPedido si no es `null`, muestra el historial de ese pedido (del
 * más antiguo al más nuevo).
 * @param correoCliente si no es `null`, solo las actividades de ese cliente.
 */
@Composable
fun HistorialScreen(
    actividades: List<RegistroActividad>,
    error: String?,
    idPedido: Int?,
    correoCliente: String?,
    onQuitarFiltroFijo: () -> Unit
) {

    var texto by rememberSaveable { mutableStateOf("") }
    var categorias by remember { mutableStateOf(emptySet<CategoriaActividad>()) }

    val filtro = FiltroActividades(
        texto = texto,
        categorias = categorias,
        idPedido = idPedido,
        correoCliente = correoCliente
    )

    val visibles = remember(actividades, filtro) {
        val filtradas = Bitacora.filtrar(actividades, filtro)
        if (idPedido != null) Bitacora.historialDePedido(filtradas, idPedido) else filtradas
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        if (idPedido != null || correoCliente != null) {

            AssistChip(
                onClick = onQuitarFiltroFijo,
                label = {
                    Text(
                        if (idPedido != null) "Línea de tiempo del pedido #$idPedido"
                        else "Actividades del cliente $correoCliente"
                    )
                },
                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Ver todo") },
                modifier = Modifier.testTag("filtro_fijo")
            )
        }

        OutlinedTextField(
            value = texto,
            onValueChange = { texto = it },
            label = { Text("Buscar en el historial") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("buscar_historial")
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CategoriaActividad.entries) { categoria ->
                FilterChip(
                    selected = categoria in categorias,
                    onClick = {
                        categorias = if (categoria in categorias) categorias - categoria
                        else categorias + categoria
                    },
                    label = { Text(categoria.nombre) },
                    modifier = Modifier.testTag("categoria_${categoria.name}")
                )
            }
        }

        Text(
            text = "${visibles.size} de ${actividades.size} actividades",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
        }

        if (visibles.isEmpty()) {
            Text(
                text = "No hay actividades con estos filtros.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("lista_historial")
        ) {
            items(visibles, key = { it.id }) { registro ->
                TarjetaActividad(
                    registro = registro,
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(400),
                        fadeOutSpec = tween(250)
                    )
                )
            }
        }
    }
}

@Composable
fun TarjetaActividad(registro: RegistroActividad, modifier: Modifier = Modifier) {

    val esError = registro.categoria == CategoriaActividad.ERROR

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = if (esError) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Column(Modifier.padding(12.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = registro.categoria.nombre,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatearInstante(registro.instanteMs),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Text(registro.descripcion, style = MaterialTheme.typography.bodyMedium)

            if (registro.usuario.isNotBlank()) {
                Text(
                    text = "Por: ${registro.usuario}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
