package com.example.pizzeriaapp.datos.persistencia

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de integración entre el repositorio y el almacén de eventos:
 * lo que se hace en una sesión debe reconstruirse igual en la siguiente.
 */
class RestauracionRepositorioTest {

    private val almacen = AlmacenEventosEnMemoria()

    private val fecha = LocalDate.of(2026, 12, 12)

    private val ana = Cliente(
        nombre = "Ana Pérez",
        contacto = "912345678",
        direccion = "Los Leones 100",
        correo = "ana@correo.cl",
        comuna = Comuna.PROVIDENCIA
    )

    private val luis = Cliente(
        nombre = "Luis Soto",
        contacto = "987654321",
        direccion = "Huérfanos 500",
        correo = "luis@correo.cl",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private fun registrarPedido(
        repositorio: PizzeriaRepository,
        cliente: Cliente,
        producto: String,
        cantidad: Int
    ): Int {

        val borrador = repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(
                requireNotNull(repositorio.buscarProducto(producto))
            ),
            cantidades = listOf(cantidad),
            fechaPedido = fecha
        )

        return requireNotNull(repositorio.registrarPedido(borrador).idPedido)
    }

    /** Crea una sesión con pedidos en todos los estados posibles. */
    private fun sesionOriginal(): PizzeriaRepository {

        val repositorio = PizzeriaRepository(almacen)

        repositorio.registrarCliente(ana)
        repositorio.registrarCliente(luis)

        val entregado = registrarPedido(repositorio, ana, "Pepperoni", 2)
        val enCamino = registrarPedido(repositorio, luis, "Cuatro Quesos", 1)
        val cancelado = registrarPedido(repositorio, ana, "Jamón y Champiñones", 1)
        registrarPedido(repositorio, luis, "Pepperoni", 1)
        // Pide más masa de la disponible: queda rechazado.
        registrarPedido(repositorio, ana, "Cuatro Quesos", 40)

        repositorio.marcarPedidoListo(entregado)
        repositorio.asignarRepartidor(entregado)
        repositorio.finalizarEntrega(entregado)

        repositorio.marcarPedidoListo(enCamino)
        repositorio.asignarRepartidor(enCamino)

        repositorio.cancelarPedido(cancelado)

        return repositorio
    }

    @Test
    fun guardaUnEventoPorCadaOperacionExitosa() {

        sesionOriginal()

        val eventos = almacen.leerTodos()

        // 2 clientes + 5 pedidos + 2 listos + 2 asignaciones + 1 entrega + 1 cancelación
        assertEquals(13, eventos.size)
        assertEquals(2, eventos.count { it is EventoPizzeria.ClienteRegistrado })
        assertEquals(5, eventos.count { it is EventoPizzeria.PedidoRegistrado })
    }

    @Test
    fun clienteRepetidoNoGeneraEventoNuevo() {

        val repositorio = PizzeriaRepository(almacen)

        repositorio.registrarCliente(ana)
        repositorio.registrarCliente(ana)

        assertEquals(1, almacen.leerTodos().size)
    }

    @Test
    fun restaurarReconstruyeElMismoEstado() {

        val original = sesionOriginal()

        val restaurado = PizzeriaRepository(almacen)
        val resultado = restaurado.restaurar()

        assertEquals(13, resultado.aplicados)
        assertTrue(resultado.completa)
        assertNull(resultado.aviso())

        assertEquals(
            original.obtenerClientes().map { it.correo },
            restaurado.obtenerClientes().map { it.correo }
        )

        assertEquals(
            original.obtenerPedidos().map { it.idPedido to it.estado },
            restaurado.obtenerPedidos().map { it.idPedido to it.estado }
        )

        assertEquals(
            original.obtenerPedidos().map { it.calcularTotal() },
            restaurado.obtenerPedidos().map { it.calcularTotal() }
        )

        assertEquals(original.obtenerInventario(), restaurado.obtenerInventario())

        assertEquals(
            original.obtenerRepartidores().map { it.nombre to it.disponible },
            restaurado.obtenerRepartidores().map { it.nombre to it.disponible }
        )

        assertEquals(
            original.obtenerRepartidorAsignado(2)?.nombre,
            restaurado.obtenerRepartidorAsignado(2)?.nombre
        )

        assertEquals(original.obtenerResumen(), restaurado.obtenerResumen())
    }

    @Test
    fun restaurarNoDuplicaEventos() {

        sesionOriginal()

        PizzeriaRepository(almacen).restaurar()

        assertEquals(13, almacen.leerTodos().size)
    }

    @Test
    fun repositorioRestauradoSigueRegistrandoConIdsCorrelativos() {

        sesionOriginal()

        val restaurado = PizzeriaRepository(almacen)
        restaurado.restaurar()

        val nuevo = registrarPedido(restaurado, luis, "Pepperoni", 1)

        assertEquals(6, nuevo)
        assertEquals(14, almacen.leerTodos().size)
    }

    @Test
    fun informaLosEventosQueNoSePuedenAplicar() {

        almacen.agregar(EventoPizzeria.PedidoListo(99))
        almacen.agregar(
            EventoPizzeria.ClienteRegistrado(
                nombre = "Ana Pérez",
                contacto = "912345678",
                direccion = "Los Leones 100",
                correo = "ana@correo.cl",
                comuna = "PROVIDENCIA"
            )
        )

        val repositorio = PizzeriaRepository(almacen)

        val resultado = repositorio.restaurar()

        assertEquals(1, resultado.aplicados)
        assertEquals(1, resultado.rechazados.size)
        assertTrue(resultado.rechazados.single().startsWith("LISTO"))
        assertEquals(1, repositorio.obtenerClientes().size)
        // El evento sigue guardado: no se borra nada.
        assertEquals(2, almacen.leerTodos().size)
    }

    @Test
    fun sinAlmacenNoRestauraNada() {
        assertEquals(0, PizzeriaRepository().restaurar().aplicados)
    }

    @Test(expected = IllegalArgumentException::class)
    fun soloRestauraRepositoriosVacios() {

        val repositorio = PizzeriaRepository(almacen)

        repositorio.registrarCliente(ana)
        repositorio.restaurar()
    }

    @Test
    fun observadoresRecibenCadaCambio() {

        val repositorio = PizzeriaRepository()
        val recibidos = mutableListOf<EventoPizzeria>()
        val observador = ObservadorRepositorio { recibidos.add(it) }

        repositorio.agregarObservador(observador)

        repositorio.registrarCliente(ana)
        val id = registrarPedido(repositorio, ana, "Pepperoni", 1)
        repositorio.marcarPedidoListo(id)

        assertEquals(3, recibidos.size)
        assertTrue(recibidos.last() is EventoPizzeria.PedidoListo)

        repositorio.quitarObservador(observador)
        repositorio.asignarRepartidor(id)

        assertEquals(3, recibidos.size)
    }

    @Test
    fun observadoresNoRecibenEventosDeLaRestauracion() {

        sesionOriginal()

        val restaurado = PizzeriaRepository(almacen)
        val recibidos = mutableListOf<EventoPizzeria>()

        restaurado.agregarObservador { recibidos.add(it) }
        restaurado.restaurar()

        assertTrue(recibidos.isEmpty())
    }

    @Test
    fun asignacionSinRepartidorDisponibleNoGeneraEvento() {

        val repositorio = PizzeriaRepository(almacen)

        repositorio.registrarCliente(ana)

        // Providencia tiene un solo repartidor.
        val primero = registrarPedido(repositorio, ana, "Pepperoni", 1)
        val segundo = registrarPedido(repositorio, ana, "Pepperoni", 1)

        repositorio.marcarPedidoListo(primero)
        repositorio.marcarPedidoListo(segundo)
        repositorio.asignarRepartidor(primero)

        val antes = almacen.leerTodos().size

        assertNull(repositorio.asignarRepartidor(segundo))
        assertEquals(antes, almacen.leerTodos().size)
    }
}
