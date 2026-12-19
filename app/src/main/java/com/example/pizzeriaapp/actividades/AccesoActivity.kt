package com.example.pizzeriaapp.actividades

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.datos.autenticacion.Sesion
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.pantallas.AccesoScreen
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.AutenticacionViewModel

/**
 * Pantalla de acceso (semana 9): es la Activity lanzadora.
 *
 * - Si ya hay una sesión vigente, pasa directo al menú (o al portal del
 *   cliente) sin mostrarse.
 * - El personal entra al menú principal; un cliente entra a su portal.
 * - Pide el permiso de notificaciones (Android 13+), que se usa para
 *   enviar el código de recuperación.
 */
class AccesoActivity : ComponentActivity() {

    private val viewModel: AutenticacionViewModel by viewModels()

    private val solicitudNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Sin permiso, el código se muestra en un diálogo. */ }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        ContenedorPizzeria.sesionVigente()?.let { sesion ->
            abrirInicio(sesion)
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        pedirPermisoNotificaciones()

        setContent {

            PizzeriaAppTheme {

                val estado by viewModel.estado.collectAsState()

                LaunchedEffect(estado.sesionAbierta) {
                    estado.sesionAbierta?.let { sesion ->
                        viewModel.sesionConsumida()
                        abrirInicio(sesion)
                    }
                }

                AccesoScreen(
                    estado = estado,
                    onIniciarSesion = viewModel::iniciarSesion,
                    onSolicitarCodigo = viewModel::solicitarCodigo,
                    onRestablecer = viewModel::restablecerClave,
                    onIrA = viewModel::irA,
                    onOcultarCodigo = viewModel::ocultarCodigo
                )
            }
        }
    }

    /** Abre la pantalla que corresponde al rol y cierra el acceso. */
    private fun abrirInicio(sesion: Sesion) {

        val destino = if (sesion.rol == Rol.CLIENTE) {
            Intent(this, PortalClienteActivity::class.java)
        } else {
            Navegador.intentInicio(this)
        }

        startActivity(destino)

        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overridePendingTransition(R.anim.pantalla_entrar, R.anim.pantalla_salir)
        }

        finish()
    }

    private fun pedirPermisoNotificaciones() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val concedido = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (!concedido) {
            solicitudNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {

        /**
         * Vuelve al acceso limpiando todas las pantallas abiertas (al cerrar
         * sesión o cuando la sesión venció).
         */
        fun intentLimpio(context: Context): Intent {
            return Intent(context, AccesoActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            )
        }
    }
}
