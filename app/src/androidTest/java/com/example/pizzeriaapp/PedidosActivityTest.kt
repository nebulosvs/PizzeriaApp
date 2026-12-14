package com.example.pizzeriaapp

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.ConfirmacionPedidoActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.ui.navegacion.Navegador
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de la lista de pedidos (LazyColumn): título con el cliente,
 * estado como descripción, botones de actualizar y cancelar, y los
 * intents implícitos para compartir.
 */
@RunWith(AndroidJUnit4::class)
class PedidosActivityTest {

    private var idPedido = 0

    private val compose = createAndroidComposeRule<PedidosActivity>()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios { idPedido = DatosPrueba.registrarPedido(DatosPrueba.ana) },
        IntentsRule(),
        compose
    )

    @Test
    fun laTarjetaMuestraElClienteComoTituloYElEstadoComoDescripcion() {

        compose.esperarCarga()

        compose.onNodeWithTag("lista_pedidos").assertIsDisplayed()
        compose.onNodeWithTag("titulo_pedido").assertTextEquals("Ana Pérez")
        compose.onNodeWithTag("descripcion_estado").assertIsDisplayed()
    }

    @Test
    fun marcarComoListoActualizaElEstado() {

        compose.esperarCarga()

        compose.onNodeWithText("Marcar como listo").performScrollTo().performClick()

        esperarHasta(mensaje = "El pedido no pasó a Listo.") {
            repositorio.buscarPedidoPorId(idPedido)?.estado == "Listo"
        }

        compose.onNodeWithText("Asignar repartidor").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cancelarPideConfirmacionYCancelaElPedido() {

        compose.esperarCarga()

        compose.onNodeWithText("Cancelar pedido").performScrollTo().performClick()
        compose.onNodeWithTag("confirmar_cancelacion").performClick()

        esperarHasta(mensaje = "El pedido no se canceló.") {
            repositorio.buscarPedidoPorId(idPedido)?.estado == "Cancelado"
        }
    }

    @Test
    fun compartirAbreElSelectorConUnIntentImplicitoDeTexto() {

        intending(hasAction(Intent.ACTION_CHOOSER))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        compose.esperarCarga()

        compose.onNodeWithTag("boton_compartir").performScrollTo().performClick()

        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(
                    `is`(Intent.EXTRA_INTENT),
                    allOf(
                        hasAction(Intent.ACTION_SEND),
                        hasType("text/plain"),
                        hasExtra(`is`(Intent.EXTRA_TEXT), containsString("Ana Pérez"))
                    )
                )
            )
        )
    }

    @Test
    fun correoAbreUnIntentImplicitoMailto() {

        intending(hasAction(Intent.ACTION_SENDTO))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        compose.esperarCarga()

        compose.onNodeWithTag("boton_correo").performScrollTo().performClick()

        intended(
            allOf(
                hasAction(Intent.ACTION_SENDTO),
                hasData("mailto:")
            )
        )
    }

    @Test
    fun verConfirmacionAbreLaActivityConElIdDelPedido() {

        compose.esperarCarga()

        compose.onNodeWithTag("boton_ver_confirmacion").performScrollTo().performClick()

        intended(
            allOf(
                hasComponent(ConfirmacionPedidoActivity::class.java.name),
                hasExtra(Navegador.EXTRA_ID_PEDIDO, idPedido)
            )
        )
    }

    private fun <T> `is`(valor: T) = org.hamcrest.Matchers.equalTo(valor)
}

/**
 * Prueba de integración: con un pedido en camino, al abrir la lista el
 * servicio se inicia y la tarjeta muestra la barra de progreso.
 */
@RunWith(AndroidJUnit4::class)
class ProgresoEntregaTest {

    private var idPedido = 0

    private val compose = createAndroidComposeRule<PedidosActivity>()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios(
            duracionEntregaMs = 600_000L,
            habilitarServicio = true
        ) {
            idPedido = DatosPrueba.pedidoEnCamino()
        },
        compose
    )

    @Test
    fun laTarjetaMuestraElAvanceDeLaEntrega() {

        compose.esperarCarga()

        compose.waitUntil(10_000) {
            compose.onAllNodesWithTagExiste("progreso_entrega")
        }

        compose.onNodeWithTag("pedido_$idPedido").assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTagExiste(
    etiqueta: String
): Boolean {

    return onAllNodes(androidx.compose.ui.test.hasTestTag(etiqueta))
        .fetchSemanticsNodes()
        .isNotEmpty()
}
