package com.example.pizzeriaapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.actividades.ActividadPizzeria
import com.example.pizzeriaapp.datos.seguimiento.SimuladorEntregas
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.MenuPrincipalScreen
import com.example.pizzeriaapp.viewmodel.MainViewModel

/**
 * Menú principal del personal. Desde la semana 9 la app se abre en
 * [com.example.pizzeriaapp.actividades.AccesoActivity], que trae aquí
 * después de iniciar sesión.
 *
 * Muestra el menú principal; cada botón abre otra Activity con un intent
 * explícito. En Android 13 o superior pide el permiso de notificaciones,
 * que necesitan el servicio de entregas y el receptor de Wi-Fi.
 */
class MainActivity : ActividadPizzeria<MainViewModel>() {

    override val viewModel: MainViewModel by viewModels()

    override val pantalla = Pantalla.INICIO

    override val muestraVolver = false

    private val solicitudNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Si se rechaza, la app funciona igual pero sin avisos. */ }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        // Sin sesión, la base ya redirigió al acceso.
        if (isFinishing) return

        pedirPermisoNotificaciones()
    }

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        MenuPrincipalScreen(
            resumen = estado.resumen,
            pedidosEnCamino = estado.pedidos.count {
                it.estado == SimuladorEntregas.ESTADO_EN_CAMINO
            },
            onAbrir = { destino ->
                startActivity(Navegador.intentPara(this@MainActivity, destino))
            }
        )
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
}
