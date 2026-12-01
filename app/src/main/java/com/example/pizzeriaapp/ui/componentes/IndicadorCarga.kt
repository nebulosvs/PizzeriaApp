package com.example.pizzeriaapp.ui.componentes

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun IndicadorCarga(
    progreso: Float,
    mensaje: String,
    modifier: Modifier = Modifier
) {

    val progresoSeguro = progreso.coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        CircularProgressIndicator(
            modifier = Modifier.size(48.dp)
        )

        Text(
            text = mensaje.ifBlank {
                "Procesando información..."
            },
            style = MaterialTheme.typography.bodyLarge
        )

        LinearProgressIndicator(
            progress = { progresoSeguro },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "${(progresoSeguro * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge
        )
    }
}
