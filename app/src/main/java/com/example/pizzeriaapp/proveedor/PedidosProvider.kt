package com.example.pizzeriaapp.proveedor

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.example.pizzeriaapp.datos.exportacion.ExportadorPedidos
import com.example.pizzeriaapp.datos.exportacion.PedidoExportado
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.proveedor.PedidosContract.Columnas

/**
 * Content Provider que comparte los pedidos con otras aplicaciones.
 *
 * - Exportado en el manifest, protegido con el permiso
 *   [PedidosContract.PERMISO_LECTURA] (nivel `dangerous`: la otra app debe
 *   declararlo y el usuario debe aceptarlo).
 * - La escritura exige [PedidosContract.PERMISO_ESCRITURA] (nivel
 *   `signature`) y, aun así, se rechaza: el proveedor es de solo lectura.
 * - Las filas se arman con [ExportadorPedidos] a partir del repositorio
 *   compartido, así que siempre muestran el estado actual.
 * - Cuando un pedido cambia, [ContenedorPizzeria] llama a `notifyChange`
 *   y los cursores abiertos se enteran.
 */
class PedidosProvider : ContentProvider() {

    override fun onCreate(): Boolean {

        val contexto = context ?: return false

        // El proveedor se crea antes que la Application: se inicializa aquí.
        ContenedorPizzeria.inicializar(contexto)

        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {

        val pedidos = when (COINCIDENCIAS.match(uri)) {

            CODIGO_PEDIDOS -> exportarPedidos()

            CODIGO_PEDIDO_ID -> {
                val id = ContentUris.parseId(uri).toInt()
                exportarPedidos().filter { it.idPedido == id }
            }

            CODIGO_PEDIDOS_ESTADO -> {
                val estado = uri.lastPathSegment.orEmpty()
                exportarPedidos().filter {
                    it.estado.equals(estado, ignoreCase = true)
                }
            }

            else -> throw IllegalArgumentException("URI no soportada: $uri")
        }

        val columnas = validarProyeccion(projection)

        val cursor = MatrixCursor(columnas, pedidos.size)

        val sincronizador = ContenedorPizzeria.sincronizador

        val sincronizados = ContenedorPizzeria.repositorio
            .obtenerPedidos()
            .filter { sincronizador.estaSincronizado(it) }
            .mapNotNull { it.idPedido }
            .toSet()

        pedidos.forEach { pedido ->

            val fila = columnas.map { columna ->
                valorDeColumna(pedido, columna, pedido.idPedido in sincronizados)
            }

            cursor.addRow(fila)
        }

        context?.let {
            cursor.setNotificationUri(it.contentResolver, PedidosContract.URI_PEDIDOS)
        }

        return cursor
    }

    override fun getType(uri: Uri): String {

        return when (COINCIDENCIAS.match(uri)) {
            CODIGO_PEDIDOS, CODIGO_PEDIDOS_ESTADO -> PedidosContract.TIPO_LISTA
            CODIGO_PEDIDO_ID -> PedidosContract.TIPO_PEDIDO
            else -> throw IllegalArgumentException("URI no soportada: $uri")
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        throw UnsupportedOperationException(MENSAJE_SOLO_LECTURA)
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        throw UnsupportedOperationException(MENSAJE_SOLO_LECTURA)
    }

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        throw UnsupportedOperationException(MENSAJE_SOLO_LECTURA)
    }

    private fun exportarPedidos(): List<PedidoExportado> {

        val repositorio = ContenedorPizzeria.repositorio

        val pedidos = repositorio.obtenerPedidos()

        val asignaciones = pedidos.mapNotNull { pedido ->
            val id = pedido.idPedido ?: return@mapNotNull null
            repositorio.obtenerRepartidorAsignado(id)?.let { id to it.nombre }
        }.toMap()

        return ExportadorPedidos.exportarTodos(pedidos, asignaciones)
    }

    private fun validarProyeccion(projection: Array<out String>?): Array<String> {

        if (projection.isNullOrEmpty()) return Columnas.TODAS

        val desconocidas = projection.filterNot { it in Columnas.TODAS }

        require(desconocidas.isEmpty()) {
            "Columnas no válidas: ${desconocidas.joinToString()}"
        }

        return projection.map { it }.toTypedArray()
    }

    private fun valorDeColumna(
        pedido: PedidoExportado,
        columna: String,
        sincronizado: Boolean
    ): Any? {

        return when (columna) {
            Columnas.ID -> pedido.idPedido
            // Solo el nombre abreviado: el correo, el teléfono y la
            // dirección no salen de la app (retroalimentación semana 8).
            Columnas.CLIENTE -> ExportadorPedidos.nombreAbreviado(pedido.cliente)
            Columnas.COMUNA -> pedido.comuna
            Columnas.PRODUCTOS -> pedido.productos
            Columnas.CANTIDAD_TOTAL -> pedido.cantidadTotal
            Columnas.TOTAL -> pedido.total
            Columnas.ESTADO -> pedido.estado
            Columnas.DESCRIPCION_ESTADO -> pedido.descripcionEstado
            Columnas.FECHA -> pedido.fecha
            Columnas.REPARTIDOR -> pedido.repartidor
            Columnas.SINCRONIZADO -> if (sincronizado) 1 else 0
            else -> null
        }
    }

    companion object {

        private const val CODIGO_PEDIDOS = 1
        private const val CODIGO_PEDIDO_ID = 2
        private const val CODIGO_PEDIDOS_ESTADO = 3

        private const val MENSAJE_SOLO_LECTURA =
            "El proveedor de pedidos es de solo lectura."

        private val COINCIDENCIAS = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(PedidosContract.AUTORIDAD, PedidosContract.RUTA_PEDIDOS, CODIGO_PEDIDOS)
            addURI(PedidosContract.AUTORIDAD, "${PedidosContract.RUTA_PEDIDOS}/#", CODIGO_PEDIDO_ID)
            addURI(
                PedidosContract.AUTORIDAD,
                "${PedidosContract.RUTA_PEDIDOS}/${PedidosContract.RUTA_ESTADO}/*",
                CODIGO_PEDIDOS_ESTADO
            )
        }
    }
}
