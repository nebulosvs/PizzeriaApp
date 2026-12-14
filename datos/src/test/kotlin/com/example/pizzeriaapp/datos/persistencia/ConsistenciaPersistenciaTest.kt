package com.example.pizzeriaapp.datos.persistencia

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de consistencia de la persistencia: si guardar un cambio falla,
 * la memoria no queda distinta de lo guardado, y los registros dañados se
 * informan en vez de omitirse en silencio.
 */
class ConsistenciaPersistenciaTest {

    /** Almacén que falla a pedido, para simular un disco lleno o similar. */
    private class AlmacenQueFalla : AlmacenEventosEnMemoria() {

        var fallar = false

        override fun agregar(evento: EventoPizzeria) {
            if (fallar) throw IllegalStateException("Disco lleno")
            super.agregar(evento)
        }
    }

    private val almacen = AlmacenQueFalla()

    private val repositorio = PizzeriaRepository(almacen)

    private val ana = Cliente(
        nombre = "Ana Pérez",
        contacto = "912345678",
        direccion = "Los Leones 100",
        correo = "ana@correo.cl",
        comuna = Comuna.PROVIDENCIA
    )

    private fun borrador(cantidad: Int = 2) = repositorio.crearPedido(
        correoCliente = ana.correo,
        productosSeleccionados = listOf(requireNotNull(repositorio.buscarProducto("Pepperoni"))),
        cantidades = listOf(cantidad),
        fechaPedido = LocalDate.of(2026, 12, 14)
    )

    private fun estado(repo: PizzeriaRepository) = Triple(
        repo.obtenerClientes().map { it.correo },
        repo.obtenerPedidos().map { it.idPedido to it.estado },
        repo.obtenerInventario()
    )

    @Test
    fun siFallaGuardarUnClienteNoQuedaRegistrado() {

        almacen.fallar = true

        assertThrows(ErrorPersistencia::class.java) {
            repositorio.registrarCliente(ana)
        }

        assertTrue(repositorio.obtenerClientes().isEmpty())
    }

    @Test
    fun siFallaGuardarUnPedidoElInventarioNoCambia() {

        repositorio.registrarCliente(ana)
        val inventarioAntes = repositorio.obtenerInventario()
        val pedido = borrador()

        almacen.fallar = true

        assertThrows(ErrorPersistencia::class.java) {
            repositorio.registrarPedido(pedido)
        }

        assertEquals(inventarioAntes, repositorio.obtenerInventario())
        assertTrue(repositorio.obtenerPedidos().isEmpty())

        // El mismo borrador se puede registrar cuando el almacén vuelve a funcionar.
        almacen.fallar = false

        assertEquals(1, repositorio.registrarPedido(pedido).idPedido)
    }

    @Test
    fun siFallaGuardarUnCambioDeEstadoElPedidoNoCambia() {

        repositorio.registrarCliente(ana)
        val id = requireNotNull(repositorio.registrarPedido(borrador()).idPedido)

        almacen.fallar = true

        assertThrows(ErrorPersistencia::class.java) {
            repositorio.marcarPedidoListo(id)
        }

        assertEquals("En preparación", repositorio.buscarPedidoPorId(id)?.estado)
    }

    @Test
    fun siFallaGuardarUnaCancelacionElStockSigueReservado() {

        repositorio.registrarCliente(ana)
        val id = requireNotNull(repositorio.registrarPedido(borrador()).idPedido)
        val inventarioConReserva = repositorio.obtenerInventario()

        almacen.fallar = true

        assertThrows(ErrorPersistencia::class.java) {
            repositorio.cancelarPedido(id)
        }

        assertEquals("En preparación", repositorio.buscarPedidoPorId(id)?.estado)
        assertEquals(inventarioConReserva, repositorio.obtenerInventario())

        // Y se puede cancelar después.
        almacen.fallar = false
        repositorio.cancelarPedido(id)
        assertEquals("Cancelado", repositorio.buscarPedidoPorId(id)?.estado)
    }

    @Test
    fun siFallaGuardarUnaAsignacionElRepartidorSigueLibre() {

        repositorio.registrarCliente(ana)
        val id = requireNotNull(repositorio.registrarPedido(borrador()).idPedido)
        repositorio.marcarPedidoListo(id)

        almacen.fallar = true

        assertThrows(ErrorPersistencia::class.java) {
            repositorio.asignarRepartidor(id)
        }

        assertNull(repositorio.obtenerRepartidorAsignado(id))
        assertEquals(1, repositorio.obtenerRepartidoresDisponibles("Providencia").size)
    }

    @Test
    fun losObservadoresNoRecibenCambiosQueNoSeGuardaron() {

        val recibidos = mutableListOf<EventoPizzeria>()
        repositorio.agregarObservador { recibidos.add(it) }

        almacen.fallar = true

        runCatching { repositorio.registrarCliente(ana) }

        assertTrue(recibidos.isEmpty())
    }

    @Test
    fun trasUnFalloLaMemoriaCoincideConLoGuardado() {

        repositorio.registrarCliente(ana)
        val primero = requireNotNull(repositorio.registrarPedido(borrador(2)).idPedido)
        val segundo = requireNotNull(repositorio.registrarPedido(borrador(1)).idPedido)
        repositorio.cancelarPedido(segundo)

        almacen.fallar = true
        runCatching { repositorio.marcarPedidoListo(primero) }
        runCatching { repositorio.registrarPedido(borrador(3)) }
        almacen.fallar = false

        // Simula reiniciar la app: un repositorio nuevo lee lo guardado.
        val reiniciado = PizzeriaRepository(almacen)
        reiniciado.restaurar()

        assertEquals(estado(reiniciado), estado(repositorio))
    }

    @Test
    fun losIdsSiguenCorrelativosTrasUnFallo() {

        repositorio.registrarCliente(ana)
        repositorio.registrarPedido(borrador())

        almacen.fallar = true
        runCatching { repositorio.registrarPedido(borrador()) }
        almacen.fallar = false

        assertEquals(2, repositorio.registrarPedido(borrador()).idPedido)
    }

    @Test
    fun losRegistrosIlegiblesSeInformanYNoSeBorran() {

        repositorio.registrarCliente(ana)
        almacen.agregarTexto("TIPO_INVENTADO|dato")
        almacen.agregarTexto("")

        val restaurado = PizzeriaRepository(almacen)
        val resultado = restaurado.restaurar()

        assertEquals(1, resultado.aplicados)
        assertEquals(2, resultado.ilegibles.size)
        assertEquals(listOf(2L, 3L), resultado.ilegibles.map { it.posicion })
        assertNotNull(resultado.aviso())
        assertEquals(1, restaurado.obtenerClientes().size)

        // Siguen guardados para poder revisarlos.
        assertEquals(2, almacen.leer().ilegibles.size)
    }

    @Test
    fun elAvisoCuentaLosCambiosNoRecuperados() {

        val resultado = ResultadoRestauracion(
            aplicados = 8,
            ilegibles = listOf(RegistroIlegible(3, "x", "formato")),
            rechazados = listOf("LISTO: no existe")
        )

        assertEquals(
            "No se pudieron recuperar 2 de 10 cambios guardados. " +
                    "Revisa los pedidos y el inventario.",
            resultado.aviso()
        )
    }

    @Test
    fun siElAlmacenNoSePuedeLeerLaRestauracionLoInforma() {

        val almacenRoto = object : AlmacenEventos {
            override fun agregar(evento: EventoPizzeria) = Unit
            override fun leer(): LecturaEventos = throw IllegalStateException("Base dañada")
            override fun limpiar() = Unit
        }

        assertThrows(IllegalStateException::class.java) {
            PizzeriaRepository(almacenRoto).restaurar()
        }
    }
}
