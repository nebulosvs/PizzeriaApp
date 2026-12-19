package com.example.pizzeriaapp.ui.navegacion

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.example.pizzeriaapp.MainActivity
import com.example.pizzeriaapp.actividades.ClientesActivity
import com.example.pizzeriaapp.actividades.ConfirmacionPedidoActivity
import com.example.pizzeriaapp.actividades.HistorialActivity
import com.example.pizzeriaapp.actividades.InventarioActivity
import com.example.pizzeriaapp.actividades.NuevoPedidoActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.actividades.ProductosActivity
import com.example.pizzeriaapp.actividades.RepartidoresActivity
import com.example.pizzeriaapp.actividades.ResumenActivity

/**
 * Navegación entre Activities con intents explícitos.
 *
 * Un intent explícito nombra la clase de la Activity de destino, por
 * ejemplo `Intent(context, PedidosActivity::class.java)`. Algunos llevan
 * extras: el filtro de estado de la lista o el id del pedido a confirmar.
 */
object Navegador {

    /** Extra: estado con el que se abre la lista de pedidos. */
    const val EXTRA_FILTRO_ESTADO = "com.example.pizzeriaapp.extra.FILTRO_ESTADO"

    /** Extra: id del pedido que muestra la confirmación. */
    const val EXTRA_ID_PEDIDO = "com.example.pizzeriaapp.extra.ID_PEDIDO"

    /** Clase de la Activity que muestra [pantalla]. */
    fun claseDe(pantalla: Pantalla): Class<out Activity> {

        return when (pantalla) {
            Pantalla.INICIO -> MainActivity::class.java
            Pantalla.RESUMEN -> ResumenActivity::class.java
            Pantalla.CLIENTES -> ClientesActivity::class.java
            Pantalla.PRODUCTOS -> ProductosActivity::class.java
            Pantalla.NUEVO_PEDIDO -> NuevoPedidoActivity::class.java
            Pantalla.PEDIDOS -> PedidosActivity::class.java
            Pantalla.INVENTARIO -> InventarioActivity::class.java
            Pantalla.REPARTIDORES -> RepartidoresActivity::class.java
            Pantalla.HISTORIAL -> HistorialActivity::class.java
        }
    }

    /** Intent explícito hacia [pantalla]. */
    fun intentPara(context: Context, pantalla: Pantalla): Intent {

        val intent = Intent(context, claseDe(pantalla))

        if (pantalla == Pantalla.INICIO) {
            // Vuelve al menú principal existente en lugar de crear otro.
            intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

        return intent
    }

    /** Extra: abre el historial filtrado por un pedido. */
    const val EXTRA_HISTORIAL_PEDIDO = "com.example.pizzeriaapp.extra.HISTORIAL_PEDIDO"

    /** Extra: abre el historial filtrado por un cliente (correo). */
    const val EXTRA_HISTORIAL_CLIENTE = "com.example.pizzeriaapp.extra.HISTORIAL_CLIENTE"

    /** Menú principal como inicio de una tarea nueva (tras iniciar sesión). */
    fun intentInicio(context: Context): Intent {
        return Intent(context, MainActivity::class.java)
    }

    /** Intent explícito al historial, filtrado por pedido o por cliente. */
    fun intentHistorial(
        context: Context,
        idPedido: Int? = null,
        correoCliente: String? = null
    ): Intent {

        return Intent(context, HistorialActivity::class.java).apply {
            if (idPedido != null) putExtra(EXTRA_HISTORIAL_PEDIDO, idPedido)
            if (correoCliente != null) putExtra(EXTRA_HISTORIAL_CLIENTE, correoCliente)
        }
    }

    /** Intent explícito a la lista de pedidos, opcionalmente filtrada. */
    fun intentPedidos(context: Context, filtroEstado: String? = null): Intent {

        return Intent(context, PedidosActivity::class.java).apply {
            if (filtroEstado != null) {
                putExtra(EXTRA_FILTRO_ESTADO, filtroEstado)
            }
        }
    }

    /** Intent explícito a la confirmación de un pedido. */
    fun intentConfirmacion(context: Context, idPedido: Int): Intent {

        return Intent(context, ConfirmacionPedidoActivity::class.java)
            .putExtra(EXTRA_ID_PEDIDO, idPedido)
    }

    /**
     * Navega desde el menú de la barra superior.
     *
     * Las pantallas secundarias se cierran al saltar a otra, así el botón
     * "atrás" siempre vuelve al menú principal.
     */
    fun navegar(actividad: Activity, actual: Pantalla, destino: Pantalla) {

        if (destino == actual) return

        actividad.startActivity(intentPara(actividad, destino))

        if (actual != Pantalla.INICIO) {
            actividad.finish()
        }
    }
}
