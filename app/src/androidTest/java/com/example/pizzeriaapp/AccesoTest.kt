package com.example.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.AccesoActivity
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.datos.autenticacion.ServicioAutenticacion
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Semana 9: inicio de sesión del personal (correcto e incorrecto) y
 * solicitud del código para restablecer la contraseña.
 *
 * Usa solo las cuentas de demostración ficticias.
 */
@RunWith(AndroidJUnit4::class)
class AccesoTest {

    private val compose = createAndroidComposeRule<AccesoActivity>()

    @get:Rule
    val reglas = cadenaDeReglas(
        reglaPermisoNotificaciones(),
        // Las pruebas parten con sesión de administración; aquí se cierra
        // para que la app muestre el formulario de acceso.
        ReglaDatosLimpios { ContenedorPizzeria.cerrarSesion() },
        compose
    )

    @Test
    fun claveIncorrectaMuestraErrorYNoAbreSesion() {

        compose.onNodeWithTag("campo_correo").performTextInput("admin@pizzeria.example")
        compose.onNodeWithTag("campo_clave").performTextInput("ClaveEquivocada1")
        compose.onNodeWithTag("boton_ingresar").performClick()

        compose.waitUntil(10_000) {
            compose.onAllNodesExisten("acceso_error")
        }

        compose.onNodeWithTag("acceso_error").assertIsDisplayed()
        assertNull(ContenedorPizzeria.sesion.value)
    }

    @Test
    fun claveCorrectaAbreSesionDeAdministracion() {

        compose.onNodeWithTag("campo_correo").performTextInput("admin@pizzeria.example")
        compose.onNodeWithTag("campo_clave").performTextInput(ServicioAutenticacion.CLAVE_DEMO)
        compose.onNodeWithTag("boton_ingresar").performClick()

        esperarHasta(mensaje = "No se abrió la sesión.") {
            ContenedorPizzeria.sesion.value != null
        }

        assertEquals("admin@pizzeria.example", ContenedorPizzeria.sesion.value?.correo)
        assertEquals(Rol.ADMINISTRADOR, ContenedorPizzeria.sesion.value?.rol)
    }

    @Test
    fun recuperarClavePideElCodigo() {

        compose.onNodeWithTag("boton_recuperar").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesExisten("campo_correo_recuperacion") }

        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("cocina@pizzeria.example")
        compose.onNodeWithTag("boton_enviar_codigo").performClick()

        // Pasa a la etapa de restablecer: aparece el campo del código.
        compose.waitUntil(10_000) { compose.onAllNodesExisten("campo_codigo") }
        compose.onNodeWithTag("campo_codigo").assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesExisten(
    etiqueta: String
): Boolean {
    return onAllNodes(androidx.compose.ui.test.hasTestTag(etiqueta))
        .fetchSemanticsNodes().isNotEmpty()
}
