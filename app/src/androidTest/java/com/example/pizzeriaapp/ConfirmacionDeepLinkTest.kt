package com.example.pizzeriaapp

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.ConfirmacionPedidoActivity
import com.example.pizzeriaapp.utilidades.EnlacesPedido
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas del intent filter: un enlace externo de confirmación abre la
 * app directamente en el pedido.
 */
@RunWith(AndroidJUnit4::class)
class ConfirmacionDeepLinkTest {

    private var idPedido = 0

    private val compose = createEmptyComposeRule()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios { idPedido = DatosPrueba.registrarPedido(DatosPrueba.ana) },
        compose
    )

    @Test
    fun elEnlaceDeLaAppAbreLaConfirmacion() {

        abrirEnlace(EnlacesPedido.crearEnlace(idPedido)).use {

            compose.esperarCarga()

            compose.onNodeWithTag("titulo_confirmacion").assertTextEquals("Pedido #$idPedido")
            compose.onNodeWithTag("estado_confirmacion").assertIsDisplayed()
        }
    }

    @Test
    fun elEnlaceWebTambienAbreLaConfirmacion() {

        abrirEnlace(EnlacesPedido.crearEnlaceWeb(idPedido)).use {

            compose.esperarCarga()

            compose.onNodeWithTag("titulo_confirmacion").assertTextEquals("Pedido #$idPedido")
        }
    }

    @Test
    fun unPedidoQueNoExisteMuestraUnAviso() {

        abrirEnlace(EnlacesPedido.crearEnlace(99)).use {

            compose.esperarCarga()

            compose.onNodeWithTag("mensaje_sin_pedido")
                .assertTextContains("No encontramos el pedido #99.")
        }
    }

    @Test
    fun unEnlaceMalFormadoMuestraUnAviso() {

        abrirEnlace("pizzeriaapp://pedido/abc").use {

            compose.esperarCarga()

            compose.onNodeWithTag("mensaje_sin_pedido")
                .assertTextContains("El enlace no corresponde a un pedido válido.")
        }
    }

    @Test
    fun elSistemaResuelveElEnlaceHaciaLaApp() {

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(EnlacesPedido.crearEnlace(1)))
            .addCategory(Intent.CATEGORY_BROWSABLE)

        val actividades = contextoApp.packageManager
            .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)

        assertTrue(
            actividades.any {
                it.activityInfo.name == ConfirmacionPedidoActivity::class.java.name
            }
        )
    }

    private fun abrirEnlace(enlace: String): ActivityScenario<ConfirmacionPedidoActivity> {

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(enlace))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(contextoApp.packageName)

        return ActivityScenario.launch(intent)
    }
}
