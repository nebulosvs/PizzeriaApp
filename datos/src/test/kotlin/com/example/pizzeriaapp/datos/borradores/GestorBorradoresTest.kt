package com.example.pizzeriaapp.datos.borradores

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.persistencia.AlmacenEventosEnMemoria
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de los borradores persistentes: se guardan en cada cambio y se
 * recuperan al reiniciar la app (repositorio y gestor nuevos).
 */
class GestorBorradoresTest {

    private val eventos = AlmacenEventosEnMemoria()
    private val almacen = AlmacenBorradoresEnMemoria()

    private val ana = Cliente(
        nombre = "Ana Pérez",
        contacto = "912345678",
        direccion = "Los Leones 100",
        correo = "ana@correo.cl",
        comuna = Comuna.PROVIDENCIA
    )

    private val repositorio = PizzeriaRepository(eventos).apply { registrarCliente(ana) }

    private val gestor = GestorBorradores(repositorio, almacen)

    private fun pedido(producto: String = "Pepperoni", cantidad: Int = 1) =
        repositorio.crearPedido(
            correoCliente = ana.correo,
            productosSeleccionados = listOf(requireNotNull(repositorio.buscarProducto(producto))),
            cantidades = listOf(cantidad),
            fechaPedido = LocalDate.of(2026, 12, 14)
        )

    /** Simula cerrar y volver a abrir la app. */
    private fun reiniciar(): GestorBorradores {

        val repositorioNuevo = PizzeriaRepository(eventos)
        repositorioNuevo.restaurar()

        return GestorBorradores(repositorioNuevo, almacen).also { it.cargar() }
    }

    @Test
    fun losBorradoresSobrevivenAlReinicio() {

        gestor.agregar(pedido("Pepperoni", 2))
        gestor.agregar(pedido("Cuatro Quesos", 1))

        val recuperados = reiniciar().obtener()

        assertEquals(listOf(1, 2), recuperados.map { it.idTemporal })
        assertEquals("Ana Pérez", recuperados.first().pedido.cliente.nombre)
        assertEquals(listOf(2), recuperados.first().pedido.cantidades)
        assertEquals("Cuatro Quesos", recuperados.last().pedido.productos.single().nombre)
    }

    @Test
    fun losNumerosContinuanTrasElReinicio() {

        gestor.agregar(pedido())
        gestor.agregar(pedido())
        gestor.quitar(1)

        val nuevo = reiniciar().agregar(pedido())

        assertEquals(3, nuevo.idTemporal)
    }

    @Test
    fun quitarYCombinarTambienSeGuardan() {

        gestor.agregar(pedido("Pepperoni", 1))
        gestor.agregar(pedido("Pepperoni", 2))
        gestor.agregar(pedido("Cuatro Quesos", 1))

        gestor.quitar(3)
        val combinado = gestor.combinar(1, 2)

        val recuperados = reiniciar().obtener()

        assertEquals(listOf(combinado.idTemporal), recuperados.map { it.idTemporal })
        assertEquals(listOf(3), recuperados.single().pedido.cantidades)
    }

    @Test
    fun siFallaGuardarLaListaNoCambia() {

        val almacenQueFalla = object : AlmacenBorradoresEnMemoria() {
            var fallar = false
            override fun guardar(borradores: List<BorradorGuardado>) {
                if (fallar) throw IllegalStateException("Disco lleno")
                super.guardar(borradores)
            }
        }

        val gestorConFallo = GestorBorradores(repositorio, almacenQueFalla)
        gestorConFallo.agregar(pedido())

        almacenQueFalla.fallar = true

        assertThrows(IllegalStateException::class.java) { gestorConFallo.agregar(pedido()) }
        assertThrows(IllegalStateException::class.java) { gestorConFallo.quitar(1) }

        assertEquals(listOf(1), gestorConFallo.obtener().map { it.idTemporal })

        almacenQueFalla.fallar = false
        assertEquals(2, gestorConFallo.agregar(pedido()).idTemporal)
    }

    @Test
    fun devolverRecuperaUnBorradorQuitado() {

        gestor.agregar(pedido())
        gestor.agregar(pedido())

        val quitado = gestor.quitar(1)
        gestor.devolver(quitado)

        assertEquals(listOf(1, 2), reiniciar().obtener().map { it.idTemporal })
    }

    @Test
    fun informaLosBorradoresQueNoSePuedenRecuperar() {

        gestor.agregar(pedido())
        almacen.agregarTexto(7, "texto dañado")

        val nuevoGestor = GestorBorradores(repositorio, almacen)
        val problemas = nuevoGestor.cargar()

        assertEquals(1, problemas.size)
        assertTrue(problemas.single().startsWith("Borrador #7"))
        assertEquals(listOf(1), nuevoGestor.obtener().map { it.idTemporal })
    }

    @Test
    fun avisaCadaCambio() {

        val avisos = mutableListOf<Int>()
        val conAviso = GestorBorradores(repositorio, almacen) { avisos.add(it.size) }

        conAviso.agregar(pedido())
        conAviso.agregar(pedido())
        conAviso.quitar(1)

        assertEquals(listOf(1, 2, 1), avisos)
    }

    @Test
    fun quitarUnBorradorInexistenteFalla() {

        assertThrows(IllegalArgumentException::class.java) { gestor.quitar(99) }
    }
}
