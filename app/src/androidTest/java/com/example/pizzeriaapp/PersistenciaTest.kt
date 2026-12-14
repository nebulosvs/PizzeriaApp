package com.example.pizzeriaapp

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.datos.borradores.GestorBorradores
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import com.example.pizzeriaapp.nucleo.AlmacenBorradoresSqlite
import com.example.pizzeriaapp.nucleo.AlmacenEventosSqlite
import com.example.pizzeriaapp.nucleo.AlmacenSincronizacionPreferencias
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Pruebas de la persistencia en SQLite: los pedidos, el inventario y los
 * borradores se recuperan al volver a abrir la app, la actualización de
 * la base no borra datos y los registros dañados se informan.
 */
@RunWith(AndroidJUnit4::class)
class PersistenciaTest {

    private val baseDePrueba = "pizzeria_prueba.db"
    private val preferenciasDePrueba = "sincronizacion_prueba"

    @After
    fun limpiar() {

        contextoApp.deleteDatabase(baseDePrueba)
        AlmacenSincronizacionPreferencias(contextoApp, preferenciasDePrueba).limpiar()
    }

    private fun abrirBase() = BaseDatosPizzeria(contextoApp, baseDePrueba)

    private fun pedidoDePepperoni(repositorio: PizzeriaRepository, cantidad: Int) =
        repositorio.crearPedido(
            correoCliente = DatosPrueba.ana.correo,
            productosSeleccionados = listOf(requireNotNull(repositorio.buscarProducto("Pepperoni"))),
            cantidades = listOf(cantidad),
            fechaPedido = LocalDate.now()
        )

    @Test
    fun guardaYLeeLosEventosEnOrden() {

        val base = BaseDatosPizzeria(contextoApp, null)
        val almacen = AlmacenEventosSqlite(base)

        val eventos = listOf(
            EventoPizzeria.ClienteRegistrado(
                "Ana Pérez", "912345678", "Los Leones 100", "ana@correo.cl", "PROVIDENCIA"
            ),
            EventoPizzeria.PedidoListo(1),
            EventoPizzeria.RepartidorAsignado(1, "PROVIDENCIA")
        )

        eventos.forEach(almacen::agregar)

        assertEquals(eventos, almacen.leerTodos())

        almacen.limpiar()

        assertEquals(emptyList<EventoPizzeria>(), almacen.leerTodos())
        base.close()
    }

    @Test
    fun pedidosEInventarioSeRecuperanIgualesTrasReiniciar() {

        val primeraBase = abrirBase()
        val antes = PizzeriaRepository(AlmacenEventosSqlite(primeraBase))

        antes.registrarCliente(DatosPrueba.ana)

        val listo = requireNotNull(antes.registrarPedido(pedidoDePepperoni(antes, 3)).idPedido)
        val cancelado = requireNotNull(antes.registrarPedido(pedidoDePepperoni(antes, 1)).idPedido)

        antes.marcarPedidoListo(listo)
        antes.cancelarPedido(cancelado)

        val inventarioAntes = antes.obtenerInventario()
        primeraBase.close()

        // Simula volver a abrir la app con la misma base de datos.
        val segundaBase = abrirBase()
        val despues = PizzeriaRepository(AlmacenEventosSqlite(segundaBase))
        val resultado = despues.restaurar()

        assertTrue(resultado.completa)
        assertEquals(
            listOf(listo to "Listo", cancelado to "Cancelado"),
            despues.obtenerPedidos().map { it.idPedido to it.estado }
        )
        assertEquals(listOf(3, 1), despues.obtenerPedidos().map { it.cantidades.single() })
        assertEquals(inventarioAntes, despues.obtenerInventario())
        segundaBase.close()
    }

    @Test
    fun losBorradoresSobrevivenAlCierreDeLaApp() {

        val primeraBase = abrirBase()
        val repositorio = PizzeriaRepository(AlmacenEventosSqlite(primeraBase))
        repositorio.registrarCliente(DatosPrueba.ana)

        GestorBorradores(repositorio, AlmacenBorradoresSqlite(primeraBase)).apply {
            agregar(pedidoDePepperoni(repositorio, 2))
            agregar(pedidoDePepperoni(repositorio, 4))
            quitar(1)
        }

        primeraBase.close()

        val segundaBase = abrirBase()
        val restaurado = PizzeriaRepository(AlmacenEventosSqlite(segundaBase))
        restaurado.restaurar()

        val gestor = GestorBorradores(restaurado, AlmacenBorradoresSqlite(segundaBase))

        assertEquals(emptyList<String>(), gestor.cargar())
        assertEquals(listOf(2), gestor.obtener().map { it.idTemporal })
        assertEquals(listOf(4), gestor.obtener().single().pedido.cantidades)
        segundaBase.close()
    }

    @Test
    fun actualizarLaBaseDesdeLaVersion1ConservaLosEventos() {

        // Crea una base con el esquema de la versión 1 (solo eventos).
        val archivo = contextoApp.getDatabasePath(baseDePrueba)
        archivo.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(archivo, null).use { db ->

            db.execSQL(
                "CREATE TABLE eventos (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "contenido TEXT NOT NULL, creado_en INTEGER NOT NULL)"
            )

            db.insert("eventos", null, ContentValues().apply {
                put("contenido", EventoPizzeria.PedidoListo(1).codificar())
                put("creado_en", 0L)
            })

            db.version = 1
        }

        val base = abrirBase()

        // onUpgrade (1 → 2) agrega la tabla de borradores sin borrar eventos.
        assertEquals(listOf(EventoPizzeria.PedidoListo(1)), AlmacenEventosSqlite(base).leerTodos())
        assertEquals(0, AlmacenBorradoresSqlite(base).leer().borradores.size)
        assertEquals(BaseDatosPizzeria.VERSION, base.readableDatabase.version)
        base.close()
    }

    @Test
    fun losRegistrosDanadosSeInformanYSeConservan() {

        val base = abrirBase()
        val almacen = AlmacenEventosSqlite(base)

        almacen.agregar(
            EventoPizzeria.ClienteRegistrado(
                "Ana Pérez", "912345678", "Los Leones 100", "ana@correo.cl", "PROVIDENCIA"
            )
        )

        base.writableDatabase.insert("eventos", null, ContentValues().apply {
            put("contenido", "REGISTRO|DAÑADO")
            put("creado_en", 0L)
        })

        val resultado = PizzeriaRepository(almacen).restaurar()

        assertEquals(1, resultado.aplicados)
        assertEquals(1, resultado.ilegibles.size)
        assertTrue(resultado.aviso() != null)

        // No se borró: sigue en la base para poder revisarlo.
        assertEquals(2L, almacen.contarEventos())
        base.close()
    }

    @Test
    fun recuerdaQuePedidosSeSincronizaron() {

        val almacen = AlmacenSincronizacionPreferencias(contextoApp, preferenciasDePrueba)

        assertNull(almacen.ultimaSincronizacionMs())

        almacen.guardar(mapOf(1 to "En preparación", 2 to "En camino"), fechaMs = 1_234L)

        val otraLectura = AlmacenSincronizacionPreferencias(contextoApp, preferenciasDePrueba)

        assertEquals(mapOf(1 to "En preparación", 2 to "En camino"), otraLectura.leerEstados())
        assertEquals(1_234L, otraLectura.ultimaSincronizacionMs())
    }
}
