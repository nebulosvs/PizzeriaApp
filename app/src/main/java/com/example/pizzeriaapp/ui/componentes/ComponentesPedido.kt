package com.example.pizzeriaapp.ui.componentes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.FranjaHoraria
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.utilidades.Validaciones

/** Chips para elegir el tamaño de las pizzas de un pedido (semana 9). */
@Composable
fun SelectorTamano(
    seleccionado: TamanoPizza,
    onCambio: (TamanoPizza) -> Unit,
    habilitado: Boolean = true
) {

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TamanoPizza.entries.forEach { tamano ->
            FilterChip(
                selected = tamano == seleccionado,
                onClick = { onCambio(tamano) },
                enabled = habilitado,
                label = {
                    val factor = (tamano.factorPrecio * 100).toInt()
                    Text("${tamano.nombre} ($factor%)")
                },
                modifier = Modifier.testTag("tamano_${tamano.name}")
            )
        }
    }
}

/**
 * Campos de las preferencias de entrega: franja horaria, entrega sin
 * contacto e instrucciones para el repartidor (máximo 120 caracteres).
 */
@Composable
fun EditorPreferencias(
    preferencias: PreferenciasEntrega,
    onCambio: (PreferenciasEntrega) -> Unit,
    habilitado: Boolean = true
) {

    var instrucciones by remember { mutableStateOf(preferencias.instrucciones) }

    // Si las preferencias cambian desde fuera (por ejemplo, al limpiar el
    // formulario), el campo se actualiza. Mientras se escribe coinciden.
    LaunchedEffect(preferencias.instrucciones) {
        if (Validaciones.normalizarTexto(instrucciones) != preferencias.instrucciones) {
            instrucciones = preferencias.instrucciones
        }
    }

    fun emitir(
        texto: String = instrucciones,
        sinContacto: Boolean = preferencias.sinContacto,
        franja: FranjaHoraria = preferencias.franjaHoraria
    ) {
        onCambio(PreferenciasEntrega(texto, sinContacto, franja))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        Text("Franja horaria", style = MaterialTheme.typography.labelLarge)

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FranjaHoraria.entries.forEach { franja ->
                FilterChip(
                    selected = franja == preferencias.franjaHoraria,
                    onClick = { emitir(franja = franja) },
                    enabled = habilitado,
                    label = { Text(franja.nombre) },
                    modifier = Modifier.testTag("franja_${franja.name}")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = preferencias.sinContacto,
                onCheckedChange = { emitir(sinContacto = it) },
                enabled = habilitado,
                modifier = Modifier.testTag("switch_sin_contacto")
            )
            Spacer(Modifier.width(8.dp))
            Text("Entrega sin contacto (dejar en la puerta)")
        }

        OutlinedTextField(
            value = instrucciones,
            onValueChange = { nuevo ->
                val recortado = nuevo.take(PreferenciasEntrega.MAXIMO_INSTRUCCIONES)
                instrucciones = recortado
                emitir(texto = recortado)
            },
            enabled = habilitado,
            label = { Text("Instrucciones para el repartidor") },
            supportingText = {
                Text("${instrucciones.length}/${PreferenciasEntrega.MAXIMO_INSTRUCCIONES}")
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campo_instrucciones")
        )
    }
}

/** Diálogo para cambiar las preferencias de entrega de un pedido. */
@Composable
fun DialogoPreferencias(
    idPedido: Int,
    inicial: PreferenciasEntrega,
    onDismiss: () -> Unit,
    onGuardar: (PreferenciasEntrega) -> Unit
) {

    var preferencias by remember { mutableStateOf(inicial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Entrega del pedido #$idPedido") },
        text = { EditorPreferencias(preferencias, { preferencias = it }) },
        confirmButton = {
            TextButton(
                onClick = { onGuardar(preferencias) },
                modifier = Modifier.testTag("guardar_preferencias")
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** Confirmación genérica para eliminar (pedidos y clientes). */
@Composable
fun DialogoEliminar(
    titulo: String,
    mensaje: String,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit
) {

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = { Text(mensaje) },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                modifier = Modifier.testTag("confirmar_eliminar")
            ) {
                Text("Eliminar", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Volver") }
        }
    )
}
