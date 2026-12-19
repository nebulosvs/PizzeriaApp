package com.example.pizzeriaapp.proveedor

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.BaseColumns

/**
 * Contrato público del Content Provider de pedidos.
 *
 * Otras aplicaciones usan estas constantes para leer los pedidos:
 *
 * ```
 * contentResolver.query(PedidosContract.URI_PEDIDOS, null, null, null, null)
 * ```
 *
 * URIs disponibles:
 * - `content://com.example.pizzeriaapp.pedidos/pedidos` → todos los pedidos.
 * - `content://com.example.pizzeriaapp.pedidos/pedidos/{id}` → un pedido.
 * - `content://com.example.pizzeriaapp.pedidos/pedidos/estado/{estado}` →
 *   pedidos en un estado (por ejemplo `En%20camino`).
 *
 * Para leer se necesita el permiso [PERMISO_LECTURA]. Escribir no está
 * permitido: el proveedor es de solo lectura.
 *
 * Datos personales (semana 9, retroalimentación semana 8): el proveedor
 * comparte solo lo necesario para seguir un pedido. El correo, el teléfono
 * y la dirección del cliente ya no se exponen, y el nombre se entrega
 * abreviado (por ejemplo "Ana P.").
 */
object PedidosContract {

    /** Autoridad declarada en el manifest. */
    const val AUTORIDAD = "com.example.pizzeriaapp.pedidos"

    /** Permiso que debe pedir otra app para leer pedidos. */
    const val PERMISO_LECTURA = "com.example.pizzeriaapp.permission.LEER_PEDIDOS"

    /** Permiso de escritura (nivel firma: ninguna app externa lo obtiene). */
    const val PERMISO_ESCRITURA = "com.example.pizzeriaapp.permission.ESCRIBIR_PEDIDOS"

    const val RUTA_PEDIDOS = "pedidos"
    const val RUTA_ESTADO = "estado"

    /** `content://com.example.pizzeriaapp.pedidos` */
    val URI_BASE: Uri = Uri.parse("${ContentResolver.SCHEME_CONTENT}://$AUTORIDAD")

    /** `content://com.example.pizzeriaapp.pedidos/pedidos` */
    val URI_PEDIDOS: Uri = Uri.withAppendedPath(URI_BASE, RUTA_PEDIDOS)

    /** Tipo MIME de una lista de pedidos. */
    const val TIPO_LISTA =
        "${ContentResolver.CURSOR_DIR_BASE_TYPE}/vnd.$AUTORIDAD.pedido"

    /** Tipo MIME de un pedido. */
    const val TIPO_PEDIDO =
        "${ContentResolver.CURSOR_ITEM_BASE_TYPE}/vnd.$AUTORIDAD.pedido"

    /** URI de un pedido concreto. */
    fun uriPedido(idPedido: Int): Uri =
        ContentUris.withAppendedId(URI_PEDIDOS, idPedido.toLong())

    /** URI de los pedidos que están en [estado]. */
    fun uriPorEstado(estado: String): Uri =
        URI_PEDIDOS.buildUpon()
            .appendPath(RUTA_ESTADO)
            .appendPath(estado)
            .build()

    /** Columnas del cursor que entrega el proveedor. */
    object Columnas {

        const val ID = BaseColumns._ID
        /** Nombre abreviado del cliente: nombre e inicial del apellido. */
        const val CLIENTE = "cliente"
        const val COMUNA = "comuna"
        const val PRODUCTOS = "productos"
        const val CANTIDAD_TOTAL = "cantidad_total"
        const val TOTAL = "total"
        const val ESTADO = "estado"
        const val DESCRIPCION_ESTADO = "descripcion_estado"
        const val FECHA = "fecha"
        const val REPARTIDOR = "repartidor"

        /** 1 si el estado actual ya se sincronizó al conectarse al Wi-Fi. */
        const val SINCRONIZADO = "sincronizado"

        /** Todas las columnas, en el orden por defecto. */
        val TODAS = arrayOf(
            ID,
            CLIENTE,
            COMUNA,
            PRODUCTOS,
            CANTIDAD_TOTAL,
            TOTAL,
            ESTADO,
            DESCRIPCION_ESTADO,
            FECHA,
            REPARTIDOR,
            SINCRONIZADO
        )
    }
}
