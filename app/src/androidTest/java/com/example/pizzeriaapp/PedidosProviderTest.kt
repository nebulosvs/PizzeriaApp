package com.example.pizzeriaapp

import android.content.ContentValues
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.database.ContentObserver
import android.os.Handler
import android.os.HandlerThread
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.proveedor.PedidosContract
import com.example.pizzeriaapp.proveedor.PedidosContract.Columnas
import com.example.pizzeriaapp.receptor.ConectividadReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Pruebas del Content Provider: consultas, permisos declarados, solo
 * lectura y aviso de cambios a quien observa los pedidos.
 */
@RunWith(AndroidJUnit4::class)
class PedidosProviderTest {

    private var idAna = 0
    private var idLuis = 0

    @get:Rule
    val datos = ReglaDatosLimpios(duracionEntregaMs = 600_000L) {
        idAna = DatosPrueba.registrarPedido(DatosPrueba.ana, "Pepperoni", 2)
        idLuis = DatosPrueba.pedidoEnCamino(DatosPrueba.luis)
    }

    private val resolver get() = contextoApp.contentResolver

    @Test
    fun consultaTodosLosPedidosConSusColumnas() {

        resolver.query(PedidosContract.URI_PEDIDOS, null, null, null, null).use { cursor ->

            assertNotNull(cursor)
            requireNotNull(cursor)

            assertEquals(2, cursor.count)
            assertTrue(cursor.columnNames.toList().containsAll(Columnas.TODAS.toList()))

            cursor.moveToFirst()

            assertEquals(idAna, cursor.getInt(cursor.getColumnIndexOrThrow(Columnas.ID)))
            assertEquals("Ana P.", cursor.getString(cursor.getColumnIndexOrThrow(Columnas.CLIENTE)))
            assertEquals("En preparación", cursor.getString(cursor.getColumnIndexOrThrow(Columnas.ESTADO)))
            assertEquals(2, cursor.getInt(cursor.getColumnIndexOrThrow(Columnas.CANTIDAD_TOTAL)))

            val totalEsperado = requireNotNull(repositorio.buscarPedidoPorId(idAna)).calcularTotal()
            assertEquals(totalEsperado, cursor.getDouble(cursor.getColumnIndexOrThrow(Columnas.TOTAL)), 0.01)
        }
    }

    @Test
    fun consultaUnPedidoPorId() {

        resolver.query(PedidosContract.uriPedido(idLuis), null, null, null, null).use { cursor ->

            requireNotNull(cursor)

            assertEquals(1, cursor.count)

            cursor.moveToFirst()

            assertEquals("Luis S.", cursor.getString(cursor.getColumnIndexOrThrow(Columnas.CLIENTE)))
            assertEquals("En camino", cursor.getString(cursor.getColumnIndexOrThrow(Columnas.ESTADO)))
            assertNotNull(cursor.getString(cursor.getColumnIndexOrThrow(Columnas.REPARTIDOR)))
        }
    }

    @Test
    fun filtraPorEstadoYRespetaLaProyeccion() {

        val proyeccion = arrayOf(Columnas.ID, Columnas.ESTADO)

        resolver.query(PedidosContract.uriPorEstado("En camino"), proyeccion, null, null, null).use { cursor ->

            requireNotNull(cursor)

            assertEquals(1, cursor.count)
            assertEquals(proyeccion.toList(), cursor.columnNames.toList())

            cursor.moveToFirst()
            assertEquals(idLuis, cursor.getInt(0))
        }
    }

    @Test
    fun rechazaColumnasDesconocidas() {

        assertThrows(IllegalArgumentException::class.java) {
            resolver.query(PedidosContract.URI_PEDIDOS, arrayOf("contrasena"), null, null, null)?.close()
        }
    }

    @Test
    fun noComparteDatosPersonalesDelCliente() {

        // Retroalimentación semana 8: correo, teléfono y dirección ya no se exponen.
        listOf("correo", "telefono", "direccion").forEach { columna ->
            assertThrows(IllegalArgumentException::class.java) {
                resolver.query(PedidosContract.URI_PEDIDOS, arrayOf(columna), null, null, null)?.close()
            }
        }

        resolver.query(PedidosContract.URI_PEDIDOS, null, null, null, null)!!.use { cursor ->
            assertTrue(cursor.columnNames.none { it in setOf("correo", "telefono", "direccion") })
        }
    }

    @Test
    fun entregaLosTiposMime() {

        assertEquals(PedidosContract.TIPO_LISTA, resolver.getType(PedidosContract.URI_PEDIDOS))
        assertEquals(PedidosContract.TIPO_PEDIDO, resolver.getType(PedidosContract.uriPedido(idAna)))
    }

    @Test
    fun esDeSoloLectura() {

        val valores = ContentValues().apply { put(Columnas.ESTADO, "Entregado") }

        assertThrows(UnsupportedOperationException::class.java) {
            resolver.insert(PedidosContract.URI_PEDIDOS, valores)
        }

        assertThrows(UnsupportedOperationException::class.java) {
            resolver.update(PedidosContract.uriPedido(idAna), valores, null, null)
        }

        assertThrows(UnsupportedOperationException::class.java) {
            resolver.delete(PedidosContract.uriPedido(idAna), null, null)
        }
    }

    @Test
    fun estaExportadoYProtegidoConPermisos() {

        val pm = contextoApp.packageManager

        val proveedor = requireNotNull(pm.resolveContentProvider(PedidosContract.AUTORIDAD, 0))

        assertTrue(proveedor.exported)
        assertEquals(PedidosContract.PERMISO_LECTURA, proveedor.readPermission)
        assertEquals(PedidosContract.PERMISO_ESCRITURA, proveedor.writePermission)

        @Suppress("DEPRECATION")
        val nivelLectura = pm.getPermissionInfo(PedidosContract.PERMISO_LECTURA, 0).protectionLevel and
                PermissionInfo.PROTECTION_MASK_BASE

        @Suppress("DEPRECATION")
        val nivelEscritura = pm.getPermissionInfo(PedidosContract.PERMISO_ESCRITURA, 0).protectionLevel and
                PermissionInfo.PROTECTION_MASK_BASE

        assertEquals(PermissionInfo.PROTECTION_DANGEROUS, nivelLectura)
        assertEquals(PermissionInfo.PROTECTION_SIGNATURE, nivelEscritura)

        // El shell de adb no tiene el permiso: su consulta será rechazada.
        assertEquals(
            PackageManager.PERMISSION_DENIED,
            pm.checkPermission(PedidosContract.PERMISO_LECTURA, "com.android.shell")
        )
    }

    @Test
    fun marcaPedidosSincronizadosDespuesDelReceptor() {

        fun sincronizadoDe(id: Int): Int {
            resolver.query(PedidosContract.uriPedido(id), arrayOf(Columnas.SINCRONIZADO), null, null, null).use { cursor ->
                requireNotNull(cursor).moveToFirst()
                return cursor.getInt(0)
            }
        }

        assertEquals(0, sincronizadoDe(idAna))

        ConectividadReceiver.sincronizar(contextoApp)

        assertEquals(1, sincronizadoDe(idAna))
        assertEquals(1, sincronizadoDe(idLuis))
    }

    @Test
    fun avisaALosObservadoresCuandoCambiaUnPedido() {

        val hilo = HandlerThread("observador").apply { start() }
        val aviso = CountDownLatch(1)

        val observador = object : ContentObserver(Handler(hilo.looper)) {
            override fun onChange(selfChange: Boolean) {
                aviso.countDown()
            }
        }

        resolver.registerContentObserver(PedidosContract.URI_PEDIDOS, true, observador)

        try {

            repositorio.marcarPedidoListo(idAna)

            assertTrue(
                "El proveedor no avisó el cambio.",
                aviso.await(5, TimeUnit.SECONDS)
            )

        } finally {
            resolver.unregisterContentObserver(observador)
            hilo.quitSafely()
        }
    }
}
