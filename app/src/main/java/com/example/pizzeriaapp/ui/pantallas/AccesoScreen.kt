package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.autenticacion.ServicioAutenticacion
import com.example.pizzeriaapp.ui.theme.gradientePrincipal
import com.example.pizzeriaapp.viewmodel.AccesoUiState
import com.example.pizzeriaapp.viewmodel.EtapaAcceso

/**
 * Inicio de sesión y recuperación de contraseña (semana 9, paso 1).
 *
 * Las tres etapas (ingresar, pedir código, crear contraseña nueva) cambian
 * con un Fade In / Fade Out de [AnimatedContent].
 */
@Composable
fun AccesoScreen(
    estado: AccesoUiState,
    onIniciarSesion: (correo: String, clave: String) -> Unit,
    onSolicitarCodigo: (correo: String) -> Unit,
    onRestablecer: (codigo: String, clave: String, confirmacion: String) -> Unit,
    onIrA: (EtapaAcceso) -> Unit,
    onOcultarCodigo: () -> Unit
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientePrincipal())
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .systemBarsPadding()
                .imePadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Icon(
                imageVector = Icons.Default.LocalPizza,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(72.dp)
            )

            Text(
                text = "Pizzería",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {

                Column(Modifier.padding(20.dp)) {

                    AnimatedContent(
                        targetState = estado.etapa,
                        transitionSpec = {
                            fadeIn(tween(400)) togetherWith fadeOut(tween(250))
                        },
                        label = "etapa_acceso"
                    ) { etapa ->

                        when (etapa) {

                            EtapaAcceso.INICIAR_SESION -> FormularioIngreso(
                                procesando = estado.procesando,
                                onIniciarSesion = onIniciarSesion,
                                onRecuperar = { onIrA(EtapaAcceso.SOLICITAR_CODIGO) }
                            )

                            EtapaAcceso.SOLICITAR_CODIGO -> FormularioSolicitud(
                                procesando = estado.procesando,
                                onSolicitar = onSolicitarCodigo,
                                onVolver = { onIrA(EtapaAcceso.INICIAR_SESION) }
                            )

                            EtapaAcceso.RESTABLECER_CLAVE -> FormularioRestablecer(
                                correo = estado.correoRecuperacion,
                                procesando = estado.procesando,
                                onRestablecer = onRestablecer,
                                onPedirOtro = { onIrA(EtapaAcceso.SOLICITAR_CODIGO) },
                                onVolver = { onIrA(EtapaAcceso.INICIAR_SESION) }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = estado.mensajeError != null,
                        enter = fadeIn(tween(300)),
                        exit = fadeOut(tween(200))
                    ) {
                        Text(
                            text = estado.mensajeError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .testTag("acceso_error")
                        )
                    }

                    AnimatedVisibility(
                        visible = estado.mensajeInfo != null,
                        enter = fadeIn(tween(300)),
                        exit = fadeOut(tween(200))
                    ) {
                        Text(
                            text = estado.mensajeInfo.orEmpty(),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .testTag("acceso_info")
                        )
                    }

                    if (estado.procesando) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Cuentas de prueba (ficticias): admin@pizzeria.example o " +
                        "cocina@pizzeria.example, contraseña ${ServicioAutenticacion.CLAVE_DEMO}.",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }

    // Respaldo: sin permiso de notificaciones el código se muestra aquí.
    estado.codigoEnPantalla?.let { codigo ->
        AlertDialog(
            onDismissRequest = onOcultarCodigo,
            confirmButton = {
                TextButton(onClick = onOcultarCodigo) { Text("Entendido") }
            },
            title = { Text("Código de recuperación") },
            text = {
                Text(
                    "Las notificaciones están desactivadas, así que te mostramos el " +
                            "código aquí: $codigo"
                )
            },
            modifier = Modifier.testTag("dialogo_codigo")
        )
    }
}

@Composable
private fun FormularioIngreso(
    procesando: Boolean,
    onIniciarSesion: (String, String) -> Unit,
    onRecuperar: () -> Unit
) {

    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }

    Column {

        Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(12.dp))

        CampoCorreo(correo, { correo = it }, "campo_correo")

        Spacer(Modifier.height(8.dp))

        CampoClave(clave, { clave = it }, "Contraseña", "campo_clave")

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { onIniciarSesion(correo, clave) },
            enabled = !procesando,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boton_ingresar")
        ) {
            Text("Ingresar")
        }

        TextButton(
            onClick = onRecuperar,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boton_recuperar")
        ) {
            Text("¿Olvidaste tu contraseña? / Crear contraseña")
        }

        Text(
            text = "Si eres cliente y es tu primera vez, crea tu contraseña con el " +
                    "correo que diste en la pizzería.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FormularioSolicitud(
    procesando: Boolean,
    onSolicitar: (String) -> Unit,
    onVolver: () -> Unit
) {

    var correo by rememberSaveable { mutableStateOf("") }

    Column {

        Text("Recuperar contraseña", style = MaterialTheme.typography.titleLarge)

        Text(
            text = "Te enviaremos un código de 6 dígitos como notificación.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(12.dp))

        CampoCorreo(correo, { correo = it }, "campo_correo_recuperacion")

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { onSolicitar(correo) },
            enabled = !procesando,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boton_enviar_codigo")
        ) {
            Text("Enviar código")
        }

        TextButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver a iniciar sesión")
        }
    }
}

@Composable
private fun FormularioRestablecer(
    correo: String,
    procesando: Boolean,
    onRestablecer: (String, String, String) -> Unit,
    onPedirOtro: () -> Unit,
    onVolver: () -> Unit
) {

    var codigo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }

    Column {

        Text("Nueva contraseña", style = MaterialTheme.typography.titleLarge)

        Text(text = "Cuenta: $correo", style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = codigo,
            onValueChange = { nuevo -> codigo = nuevo.filter(Char::isDigit).take(6) },
            label = { Text("Código de 6 dígitos") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campo_codigo")
        )

        Spacer(Modifier.height(8.dp))

        CampoClave(clave, { clave = it }, "Contraseña nueva", "campo_clave_nueva")

        Text(
            text = "Mínimo ${ServicioAutenticacion.LARGO_MINIMO_CLAVE} caracteres, con letras y números.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))

        CampoClave(confirmacion, { confirmacion = it }, "Repite la contraseña", "campo_confirmacion")

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { onRestablecer(codigo, clave, confirmacion) },
            enabled = !procesando,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boton_restablecer")
        ) {
            Text("Guardar contraseña")
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onPedirOtro) { Text("Pedir otro código") }
            TextButton(onClick = onVolver) { Text("Cancelar") }
        }
    }
}

@Composable
private fun CampoCorreo(valor: String, onCambio: (String) -> Unit, etiqueta: String) {

    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text("Correo") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(etiqueta)
    )
}

@Composable
private fun CampoClave(
    valor: String,
    onCambio: (String) -> Unit,
    titulo: String,
    etiqueta: String
) {

    var visible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(titulo) },
        singleLine = true,
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(etiqueta)
    )
}
