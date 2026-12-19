package com.example.pizzeriaapp.actividades

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.intents.CompartirPedido
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.pantallas.ConfirmacionPedidoScreen
import com.example.pizzeriaapp.utilidades.EnlacesPedido
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel

/**
 * Confirmación de un pedido (semana 8, paso 3).
 *
 * Se abre de tres formas:
 * 1. Intent explícito desde la lista, con el extra [Navegador.EXTRA_ID_PEDIDO].
 * 2. Enlace externo gracias a su intent filter en el manifest
 *    (`ACTION_VIEW` + categorías `DEFAULT` y `BROWSABLE`):
 *    `pizzeriaapp://pedido/{id}` o `https://pizzeria.example.com/pedido/{id}`.
 * 3. Toque en la notificación de "pedido en camino" o "entregado".
 */
class ConfirmacionPedidoActivity : ActividadPizzeria<ConsultaViewModel>() {

    override val viewModel: ConsultaViewModel by viewModels()

    override val pantalla = Pantalla.PEDIDOS

    override val titulo = "Confirmación del pedido"

    /** Un cliente también puede ver la confirmación, pero solo de sus pedidos. */
    override val rolesPermitidos = setOf(Rol.ADMINISTRADOR, Rol.PERSONAL, Rol.CLIENTE)

    override val muestraMenuPersonal: Boolean
        get() = sesion?.rol != Rol.CLIENTE

    private val esCliente: Boolean
        get() = sesion?.rol == Rol.CLIENTE

    /** Id del pedido que se muestra; `null` si el enlace no es válido. */
    private var idPedido by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        idPedido = leerIdPedido(intent)
    }

    override fun onNewIntent(intent: Intent) {

        super.onNewIntent(intent)

        setIntent(intent)

        idPedido = leerIdPedido(intent)
    }

    @Composable
    override fun BoxScope.Contenido(estado: PizzeriaUiState) {

        val id = idPedido

        val pedido = id?.let { buscado ->
            estado.pedidos.find { it.idPedido == buscado }
        }?.takeIf { !esCliente || it.cliente.correo == sesion?.correo }

        ConfirmacionPedidoScreen(
            idPedido = id,
            pedido = pedido,
            repartidor = id?.let { estado.asignaciones[it] },
            cargando = estado.cargando,
            onVerPedidos = {
                if (esCliente) {
                    startActivity(Intent(this@ConfirmacionPedidoActivity, PortalClienteActivity::class.java))
                } else {
                    startActivity(Navegador.intentPedidos(this@ConfirmacionPedidoActivity))
                }
                finish()
            },
            onCompartir = {
                if (pedido != null && id != null) {
                    CompartirPedido.compartir(
                        this@ConfirmacionPedidoActivity,
                        pedido,
                        estado.asignaciones[id]
                    )
                }
            }
        )
    }

    /**
     * Si se llegó desde un enlace externo, la app no tiene otra pantalla
     * debajo: "volver" abre el menú principal en lugar de salir.
     */
    override fun volver() {

        if (isTaskRoot) {
            if (esCliente) {
                startActivity(Intent(this, PortalClienteActivity::class.java))
            } else {
                startActivity(Navegador.intentPara(this, Pantalla.INICIO))
            }
        }

        finish()
    }

    companion object {

        /**
         * Obtiene el id del pedido desde el extra (intent explícito) o
         * desde la URI del enlace (intent filter).
         */
        fun leerIdPedido(intent: Intent?): Int? {

            if (intent == null) return null

            if (intent.hasExtra(Navegador.EXTRA_ID_PEDIDO)) {
                return intent.getIntExtra(Navegador.EXTRA_ID_PEDIDO, -1)
                    .takeIf { it > 0 }
            }

            val datos = intent.data ?: return null

            return EnlacesPedido.extraerIdPedido(
                esquema = datos.scheme,
                host = datos.host,
                segmentosRuta = datos.pathSegments
            )
        }
    }
}
