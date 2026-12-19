package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.FranjaHoraria
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.datos.persistencia.AlmacenEventosEnMemoria
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Operaciones agregadas en la semana 9: tamaño, preferencias y eliminar. */
class CrudSemana9Test {

    private val almacen = AlmacenEventosEnMemoria()

    private val repositorio = PizzeriaRepository(almacen)

    private val fecha = LocalDate.of(2026, 11, 15)

    private val ana = Cliente(
        nombre = "Ana Pérez",
        contacto = "912345678",
        direccion = "Los Leones 100",
        correo = "ana@correo.cl",
        comuna = Comuna.PROVIDENCIA,
        preferencias = "Sin cebolla"
    )

    private val pepperoni = requireNotNull(repositorio.buscarProducto("Pepperoni"))

    private val preferencias = PreferenciasEntrega(
        instrucciones = "Tocar el timbre",
        sinContacto = true,
        franjaHoraria = FranjaHoraria.NOCHE
    )

    private fun registrarPedido(
        tamano: TamanoPizza = TamanoPizza.FAMILIAR,
        cantidad: Int = 1
    ): Pedido {

        repositorio.registrarCliente(ana)

        return repositorio.registrarPedido(
            repositorio.crearPedido(
                correoCliente = ana.correo,
                productosSeleccionados = listOf(pepperoni),
                cantidades = listOf(cantidad),
                fechaPedido = fecha,
                tamano = tamano,
                preferencias = preferencias
            )
        )
    }

    // Pedidos

    @Test
    fun elTamanoCambiaElPrecio() {

        repositorio.registrarCliente(ana)

        fun subtotal(tamano: TamanoPizza) = repositorio.crearPedido(
            ana.correo, listOf(pepperoni), listOf(1), fecha, tamano = tamano
        ).calcularSubtotal()

        assertEquals(7_000.0, subtotal(TamanoPizza.PERSONAL), 0.001)
        assertEquals(10_000.0, subtotal(TamanoPizza.MEDIANA), 0.001)
        assertEquals(14_000.0, subtotal(TamanoPizza.FAMILIAR), 0.001)
    }

    @Test
    fun elPedidoGuardaTamanoYPreferencias() {

        val pedido = registrarPedido()

        assertEquals(TamanoPizza.FAMILIAR, pedido.tamano)
        assertEquals(preferencias, pedido.preferencias)
        assertTrue(pedido.mostrarResumen().contains("Tamaño: Familiar"))
    }

    @Test
    fun actualizaPreferenciasAntesDeSalir() {

        val id = requireNotNull(registrarPedido().idPedido)

        val nuevas = PreferenciasEntrega("Dejar en conserjería", false, FranjaHoraria.TARDE)

        repositorio.actualizarPreferenciasEntrega(id, nuevas)

        assertEquals(nuevas, repositorio.buscarPedidoPorId(id)?.preferencias)
    }

    @Test
    fun noActualizaPreferenciasDeUnPedidoEnCamino() {

        val id = requireNotNull(registrarPedido().idPedido)

        repositorio.marcarPedidoListo(id)
        repositorio.asignarRepartidor(id)

        assertThrows(IllegalArgumentException::class.java) {
            repositorio.actualizarPreferenciasEntrega(id, PreferenciasEntrega())
        }
    }

    @Test
    fun instruccionesDemasiadoLargasSeRechazan() {

        assertThrows(IllegalArgumentException::class.java) {
            PreferenciasEntrega("x".repeat(PreferenciasEntrega.MAXIMO_INSTRUCCIONES + 1))
        }
    }

    @Test
    fun eliminarPedidoEnPreparacionDevuelveLosIngredientes() {

        val inicial = repositorio.obtenerInventario()

        val id = requireNotNull(registrarPedido(cantidad = 2).idPedido)

        repositorio.eliminarPedido(id)

        assertNull(repositorio.buscarPedidoPorId(id))
        assertEquals(inicial, repositorio.obtenerInventario())
    }

    @Test
    fun eliminarPedidoEntregadoNoDevuelveIngredientes() {

        val id = requireNotNull(registrarPedido().idPedido)

        repositorio.marcarPedidoListo(id)
        repositorio.asignarRepartidor(id)
        repositorio.finalizarEntrega(id)

        val antes = repositorio.obtenerInventario()

        repositorio.eliminarPedido(id)

        assertEquals(antes, repositorio.obtenerInventario())
        assertTrue(repositorio.obtenerPedidos().isEmpty())
    }

    @Test
    fun noSeEliminaUnPedidoListoNiEnCamino() {

        val id = requireNotNull(registrarPedido().idPedido)

        repositorio.marcarPedidoListo(id)

        assertThrows(IllegalStateException::class.java) { repositorio.eliminarPedido(id) }

        repositorio.asignarRepartidor(id)

        assertThrows(IllegalStateException::class.java) { repositorio.eliminarPedido(id) }
    }

    @Test
    fun eliminarPedidoInexistenteFalla() {

        assertThrows(IllegalArgumentException::class.java) { repositorio.eliminarPedido(99) }
    }

    @Test
    fun losIdsNoSeReutilizanTrasEliminar() {

        val primero = requireNotNull(registrarPedido().idPedido)

        repositorio.eliminarPedido(primero)

        val segundo = requireNotNull(registrarPedido().idPedido)

        assertEquals(primero + 1, segundo)
    }

    // Clientes

    @Test
    fun elClienteGuardaSusPreferencias() {

        repositorio.registrarCliente(ana)

        assertEquals("Sin cebolla", repositorio.buscarClientePorCorreo(ana.correo)?.preferencias)
    }

    @Test
    fun actualizaLosDatosDelCliente() {

        repositorio.registrarCliente(ana)

        repositorio.actualizarCliente(
            Cliente("Ana María Pérez", "987654321", "Av. Italia 20", ana.correo, Comuna.SANTIAGO_CENTRO, "Paga con tarjeta")
        )

        val actualizado = requireNotNull(repositorio.buscarClientePorCorreo(ana.correo))

        assertEquals("Ana María Pérez", actualizado.nombre)
        assertEquals(Comuna.SANTIAGO_CENTRO, actualizado.comuna)
        assertEquals("Paga con tarjeta", actualizado.preferencias)
        assertEquals(1, repositorio.obtenerClientes().size)
    }

    @Test
    fun actualizarClienteInexistenteFalla() {

        assertThrows(IllegalArgumentException::class.java) { repositorio.actualizarCliente(ana) }
    }

    @Test
    fun noSeEliminaUnClienteConPedidosEnCurso() {

        registrarPedido()

        val error = assertThrows(IllegalStateException::class.java) {
            repositorio.eliminarCliente(ana.correo)
        }

        assertTrue(error.message!!.contains("1 pedido(s) en curso"))
    }

    @Test
    fun eliminaUnClienteSinPedidosEnCurso() {

        val id = requireNotNull(registrarPedido().idPedido)

        repositorio.cancelarPedido(id)

        repositorio.eliminarCliente(" ANA@correo.cl ")

        assertNull(repositorio.buscarClientePorCorreo(ana.correo))
        // El historial de pedidos se conserva.
        assertEquals(1, repositorio.obtenerPedidos().size)
    }

    // Persistencia

    @Test
    fun restauraTodasLasOperacionesNuevas() {

        val id = requireNotNull(registrarPedido().idPedido)
        val segundo = requireNotNull(registrarPedido(tamano = TamanoPizza.PERSONAL).idPedido)

        repositorio.actualizarPreferenciasEntrega(id, PreferenciasEntrega("Portón verde"))
        repositorio.eliminarPedido(segundo)
        repositorio.actualizarCliente(
            Cliente("Ana Pérez", "912345678", "Los Leones 200", ana.correo, Comuna.PROVIDENCIA, "Vegetariana")
        )

        val restaurado = PizzeriaRepository(almacen)
        val resultado = restaurado.restaurar()

        assertTrue(resultado.rechazados.isEmpty())

        val pedido = requireNotNull(restaurado.buscarPedidoPorId(id))

        assertEquals(TamanoPizza.FAMILIAR, pedido.tamano)
        assertEquals("Portón verde", pedido.preferencias.instrucciones)
        assertNull(restaurado.buscarPedidoPorId(segundo))
        assertEquals("Vegetariana", restaurado.buscarClientePorCorreo(ana.correo)?.preferencias)
        assertEquals(repositorio.obtenerInventario(), restaurado.obtenerInventario())
    }

    @Test
    fun restauraLaEliminacionDeUnCliente() {

        repositorio.registrarCliente(ana)
        repositorio.eliminarCliente(ana.correo)

        val restaurado = PizzeriaRepository(almacen)
        restaurado.restaurar()

        assertTrue(restaurado.obtenerClientes().isEmpty())
    }

    @Test
    fun losEventosNuevosSeCodificanYDecodifican() {

        val eventos = listOf(
            EventoPizzeria.ClienteRegistrado("Ana", "1", "x", "a@b.cl", "PROVIDENCIA", "sin|cebolla"),
            EventoPizzeria.ClienteActualizado("a@b.cl", "Ana", "1", "x", "PROVIDENCIA", ""),
            EventoPizzeria.ClienteEliminado("a@b.cl"),
            EventoPizzeria.PreferenciasActualizadas(3, "Timbre, 2 veces", true, "NOCHE"),
            EventoPizzeria.PedidoEliminado(3),
            EventoPizzeria.PedidoRegistrado(
                "a@b.cl", listOf("Pepperoni"), listOf("Pizza"), listOf(2), "2026-11-15",
                null, null, "FAMILIAR", "Portón", true, "TARDE"
            )
        )

        eventos.forEach { evento ->
            assertEquals(evento, EventoPizzeria.decodificar(evento.codificar()))
        }
    }

    @Test
    fun unPedidoDeSemanasAnterioresSeLeeConValoresPorDefecto() {

        // Línea con el formato de la semana 8 (sin tamaño ni preferencias).
        val antiguo = EventoPizzeria.PedidoRegistrado(
            "a@b.cl", listOf("Pepperoni"), listOf("Pizza"), listOf(1), "2026-11-15", null, null
        )

        val linea = antiguo.codificar()

        assertEquals(8, linea.split("|").size)

        val leido = EventoPizzeria.decodificar(linea) as EventoPizzeria.PedidoRegistrado

        assertEquals("MEDIANA", leido.tamano)
        assertEquals("", leido.instrucciones)
    }
}
