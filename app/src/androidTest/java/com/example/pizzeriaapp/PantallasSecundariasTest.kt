package com.example.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.ClientesActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de la barra superior de las Activities secundarias: la flecha
 * vuelve atrás y el menú abre otra pantalla con un intent explícito.
 */
@RunWith(AndroidJUnit4::class)
class PantallasSecundariasTest {

    private val compose = createEmptyComposeRule()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios(),
        IntentsRule(),
        compose
    )

    @Test
    fun laFlechaVolverCierraLaActivity() {

        val escenario = ActivityScenario.launch(ClientesActivity::class.java)

        compose.esperarCarga()

        compose.onNodeWithTag("pantalla_CLIENTES").assertIsDisplayed()
        compose.onNodeWithTag("boton_volver").performClick()

        esperarHasta(5_000, "La Activity no se cerró.") {
            escenario.state == Lifecycle.State.DESTROYED
        }
    }

    @Test
    fun elMenuDeLaBarraAbreOtraActivity() {

        ActivityScenario.launch(ClientesActivity::class.java).use {

            compose.esperarCarga()

            compose.onNodeWithTag("boton_menu").performClick()
            compose.onNodeWithTag("menu_PEDIDOS").performClick()

            intended(hasComponent(PedidosActivity::class.java.name))
        }
    }
}
