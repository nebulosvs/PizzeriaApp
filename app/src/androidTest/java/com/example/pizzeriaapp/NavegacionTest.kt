package com.example.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.ClientesActivity
import com.example.pizzeriaapp.actividades.NuevoPedidoActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.actividades.RepartidoresActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de la pantalla principal y de los intents explícitos que abren
 * cada Activity.
 */
@RunWith(AndroidJUnit4::class)
class NavegacionTest {

    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios { DatosPrueba.registrarPedido() },
        IntentsRule(),
        compose
    )

    @Test
    fun muestraElLogoYElResumen() {

        compose.esperarCarga()

        compose.onNodeWithTag("logo_pizzeria").assertIsDisplayed()
        compose.onNodeWithTag("texto_resumen").assertIsDisplayed()
    }

    @Test
    fun elBotonPedidosAbrePedidosActivity() {

        abrir("PEDIDOS")

        intended(hasComponent(PedidosActivity::class.java.name))
    }

    @Test
    fun elBotonNuevoPedidoAbreElFormulario() {

        abrir("NUEVO_PEDIDO")

        intended(hasComponent(NuevoPedidoActivity::class.java.name))
    }

    @Test
    fun elBotonClientesAbreClientesActivity() {

        abrir("CLIENTES")

        intended(hasComponent(ClientesActivity::class.java.name))
    }

    @Test
    fun elBotonRepartidoresAbreRepartidoresActivity() {

        abrir("REPARTIDORES")

        intended(hasComponent(RepartidoresActivity::class.java.name))
    }

    private fun abrir(opcion: String) {

        compose.esperarCarga()

        compose.onNodeWithTag("boton_ir_$opcion")
            .performScrollTo()
            .performClick()
    }
}
