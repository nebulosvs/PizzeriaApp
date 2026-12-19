package com.example.pizzeriaapp

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.MenuPrincipalScreen
import com.example.pizzeriaapp.ui.pantallas.textoResumen
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de la interfaz adaptable: el menú principal cambia de
 * distribución según el ancho disponible (teléfono, plegable, tablet).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MenuAdaptableTest {

    @get:Rule
    val compose = createComposeRule()

    private val resumen = ResumenPizzeria(
        totalClientes = 2,
        totalPedidos = 3,
        ultimoCliente = "Ana Pérez",
        pedidosPendientes = 1,
        pedidosCompletados = 1,
        pedidosCancelados = 1,
        pedidosRechazados = 0,
        totalVentas = 25_990.0
    )

    private var abierta: Pantalla? = null

    private fun mostrar(ancho: Dp, alto: Dp) {

        // ForcedSize hace que el contenido se mida con este tamaño aunque la
        // pantalla del emulador sea más pequeña: si no cabe, reduce la
        // densidad para que todo quede dentro de la ventana. Con
        // requiredSize, en un teléfono el diseño de tablet quedaba centrado
        // y su lado izquierdo (el logo) fuera de la pantalla.
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(ancho, alto))
            ) {
                PizzeriaAppTheme(darkTheme = false) {
                    MenuPrincipalScreen(
                        resumen = resumen,
                        pedidosEnCamino = 1,
                        onAbrir = { abierta = it }
                    )
                }
            }
        }
    }

    @Test
    fun enTelefonoUsaUnaColumna() {

        mostrar(400.dp, 800.dp)

        compose.onNodeWithTag("menu_compacto").assertExists()
        compose.onNodeWithTag("logo_pizzeria").assertIsDisplayed()
    }

    @Test
    fun enPantallaMedianaUsaDosColumnas() {

        mostrar(700.dp, 900.dp)

        compose.onNodeWithTag("menu_mediano").assertExists()
    }

    @Test
    fun enTabletPoneElEncabezadoAlLado() {

        mostrar(1000.dp, 700.dp)

        compose.onNodeWithTag("menu_expandido").assertExists()
        compose.onNodeWithTag("logo_pizzeria").assertIsDisplayed()
        compose.onNodeWithTag("boton_ir_PEDIDOS").assertIsDisplayed()
    }

    @Test
    fun cadaBotonAbreSuPantalla() {

        mostrar(400.dp, 800.dp)

        compose.onNodeWithTag("boton_ir_REPARTIDORES").performClick()

        assertEquals(Pantalla.REPARTIDORES, abierta)
    }

    @Test
    fun elResumenIncluyeLosNumerosDelDia() {

        val texto = textoResumen(resumen, pedidosEnCamino = 1)

        assertTrue(texto.startsWith("3 pedidos registrados, 1 pendientes y 1 en camino."))
        assertTrue(texto.contains("Clientes: 2."))
    }
}
