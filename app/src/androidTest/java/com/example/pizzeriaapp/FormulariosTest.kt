package com.example.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.ClientesActivity
import com.example.pizzeriaapp.actividades.NuevoPedidoActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas del formulario de pedido: validación en tiempo real y botón de
 * confirmación que registra el pedido.
 */
@RunWith(AndroidJUnit4::class)
class NuevoPedidoFormularioTest {

    private val compose = createAndroidComposeRule<NuevoPedidoActivity>()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios { repositorio.registrarCliente(DatosPrueba.ana) },
        compose
    )

    @Test
    fun validaLaCantidadMientrasSeEscribeYConfirmaElPedido() {

        compose.esperarCarga()

        compose.onNodeWithTag("boton_confirmar_pedido").performScrollTo().assertIsNotEnabled()

        // 1. Cliente
        compose.onNodeWithTag("campo_cliente").performScrollTo().performClick()
        compose.onNodeWithText("Ana Pérez").performClick()

        // 2. Producto y cantidad inválida: el error aparece sin tocar el botón
        compose.onNodeWithTag("check_Pepperoni").performScrollTo().performClick()
        compose.onNodeWithTag("campo_cantidad_Pepperoni").performScrollTo().performTextReplacement("0")

        compose.onNodeWithTag("error_cantidad").assertIsDisplayed()
        compose.onNodeWithTag("boton_confirmar_pedido").performScrollTo().assertIsNotEnabled()

        // 3. Cantidad válida: el error desaparece y se habilita el botón
        compose.onNodeWithTag("campo_cantidad_Pepperoni").performScrollTo().performTextReplacement("2")

        compose.onNodeWithTag("error_cantidad").assertDoesNotExist()
        compose.onNodeWithTag("boton_confirmar_pedido").performScrollTo().assertIsEnabled().performClick()

        esperarHasta(mensaje = "El pedido no se registró.") {
            repositorio.obtenerPedidos().isNotEmpty()
        }

        val pedido = repositorio.obtenerPedidos().single()

        assertEquals("Ana Pérez", pedido.cliente.nombre)
        assertEquals(listOf(2), pedido.cantidades)
    }
}

/** Prueba de la validación en tiempo real del formulario de clientes. */
@RunWith(AndroidJUnit4::class)
class ClientesFormularioTest {

    private val compose = createAndroidComposeRule<ClientesActivity>()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        ReglaDatosLimpios(),
        compose
    )

    @Test
    fun elCorreoInvalidoMuestraErrorSinPulsarElBoton() {

        compose.esperarCarga()

        compose.onNodeWithTag("campo_correo_cliente").performScrollTo().performTextInput("ana@")

        compose.onNodeWithText("Ingresa un correo electrónico válido.", useUnmergedTree = true)
            .assertExists()

        compose.onNodeWithTag("campo_correo_cliente").performTextInput("correo.cl")

        compose.onNodeWithText("Ingresa un correo electrónico válido.", useUnmergedTree = true)
            .assertDoesNotExist()
    }
}
