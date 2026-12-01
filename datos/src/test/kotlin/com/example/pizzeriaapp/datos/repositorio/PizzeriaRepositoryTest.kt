package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.Comuna
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PizzeriaRepositoryTest {

    private val repositorio = PizzeriaRepository()

    private val cliente = Cliente(
        nombre = "Pedro González",
        contacto = "912345678",
        direccion = "Santiago Centro",
        correo = "pedro@gmail.com",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private val pepperoni =
        requireNotNull(repositorio.buscarProducto("Pepperoni"))

    private val fecha = LocalDate.of(2026, 11, 15)

    private fun crearBorrador(
        cantidad: Int = 2
    ): Pedido {

        repositorio.registrarCliente(cliente)

        return repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(pepperoni),
            cantidades = listOf(cantidad),
            fechaPedido = fecha
        )
    }

    // Gestión de clientes

    @Test
    fun registrarClienteNuevo() {
        repositorio.registrarCliente(cliente)

        assertEquals(
            1,
            repositorio.obtenerClientes().size
        )
    }

    @Test
    fun reutilizarClienteConDatosEquivalentes() {
        val original =
            repositorio.registrarCliente(cliente)

        val equivalente = Cliente(
            nombre = " PEDRO   GONZÁLEZ ",
            contacto = "+56912345678",
            direccion = " SANTIAGO CENTRO ",
            correo = " PEDRO@GMAIL.COM ",
            comuna = Comuna.SANTIAGO_CENTRO
        )

        val resultado =
            repositorio.registrarCliente(equivalente)

        assertSame(original, resultado)

        assertEquals(
            1,
            repositorio.obtenerClientes().size
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarClienteConNombreConflictivo() {
        repositorio.registrarCliente(cliente)

        val conflictivo = Cliente(
            nombre = "Juan Pérez",
            contacto = cliente.contacto,
            direccion = cliente.direccion,
            correo = cliente.correo,
            comuna = cliente.comuna
        )

        repositorio.registrarCliente(conflictivo)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarClienteConTelefonoConflictivo() {
        repositorio.registrarCliente(cliente)

        val conflictivo = Cliente(
            nombre = cliente.nombre,
            contacto = "987654321",
            direccion = cliente.direccion,
            correo = cliente.correo,
            comuna = cliente.comuna
        )

        repositorio.registrarCliente(conflictivo)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarClienteConDireccionConflictiva() {
        repositorio.registrarCliente(cliente)

        val conflictivo = Cliente(
            nombre = cliente.nombre,
            contacto = cliente.contacto,
            direccion = "Providencia",
            correo = cliente.correo,
            comuna = cliente.comuna
        )

        repositorio.registrarCliente(conflictivo)
    }

    @Test
    fun buscarClienteConCorreoNormalizado() {
        repositorio.registrarCliente(cliente)

        val encontrado = repositorio.buscarClientePorCorreo(
            " PEDRO@GMAIL.COM "
        )

        assertEquals(cliente, encontrado)
    }

    @Test
    fun rechazarClienteConComunaConflictiva() {

        repositorio.registrarCliente(cliente)

        val conflictivo = Cliente(
            nombre = cliente.nombre,
            contacto = cliente.contacto,
            direccion = cliente.direccion,
            correo = cliente.correo,
            comuna = Comuna.PROVIDENCIA
        )

        assertThrows(IllegalArgumentException::class.java) {

            repositorio.registrarCliente(conflictivo)
        }

        assertEquals(
            1,
            repositorio.obtenerClientes().size
        )

        assertEquals(
            Comuna.SANTIAGO_CENTRO,
            repositorio.buscarClientePorCorreo(
                cliente.correo
            )?.comuna
        )
    }

    // Gestión del catálogo

    @Test
    fun obtenerCatalogoInicial() {
        assertEquals(
            3,
            repositorio.obtenerProductos().size
        )
    }

    @Test
    fun buscarProductoNormalizado() {
        val producto = repositorio.buscarProducto(
            nombre = " CUATRO   QUESOS ",
            categoria = " PIZZA "
        )

        assertNotNull(producto)
        assertEquals("Cuatro Quesos", producto?.nombre)
    }

    @Test
    fun buscarProductoInexistente() {
        assertNull(
            repositorio.buscarProducto("Margarita")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarProductoFueraDelCatalogo() {
        repositorio.registrarCliente(cliente)

        val producto = Pizza(
            nombre = "Margarita",
            precio = 9000.0,
            ingredientes = mapOf("Masa" to 1)
        )

        repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(producto),
            cantidades = listOf(1)
        )
    }

    @Test
    fun utilizarPrecioOficialDelCatalogo() {
        repositorio.registrarCliente(cliente)

        val productoModificado = Pizza(
            nombre = "Pepperoni",
            precio = 1.0,
            ingredientes = mapOf("Masa" to 1)
        )

        val pedido = repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(productoModificado),
            cantidades = listOf(2)
        )

        assertEquals(
            20000.0,
            pedido.calcularSubtotal(),
            0.01
        )

        assertEquals(
            pepperoni.ingredientes,
            pedido.productos.first().ingredientes
        )
    }

    // Gestión de pedidos

    @Test(expected = IllegalArgumentException::class)
    fun rechazarPedidoDeClienteNoRegistrado() {
        repositorio.crearPedido(
            correoCliente = "desconocido@gmail.com",
            productosSeleccionados = listOf(pepperoni),
            cantidades = listOf(2)
        )
    }

    @Test
    fun crearBorradorNoModificaInventario() {
        val inventarioInicial =
            repositorio.obtenerInventario()

        val borrador = crearBorrador()

        assertNull(borrador.idPedido)

        assertEquals(
            inventarioInicial,
            repositorio.obtenerInventario()
        )

        assertTrue(
            repositorio.obtenerPedidos().isEmpty()
        )
    }

    @Test
    fun registrarPedidoConStockSuficiente() {
        val pedido =
            repositorio.registrarPedido(crearBorrador(3))

        assertEquals(1, pedido.idPedido)
        assertEquals("En preparación", pedido.estado)
        assertEquals(35700.0, pedido.calcularTotal(), 0.01)

        val inventario = repositorio.obtenerInventario()

        assertEquals(27, inventario["Masa"])
        assertEquals(54, inventario["Queso"])
        assertEquals(31, inventario["Pepperoni"])
    }

    @Test
    fun registrarPedidoRechazadoSinModificarStock() {
        val inventarioInicial =
            repositorio.obtenerInventario()

        val pedido =
            repositorio.registrarPedido(crearBorrador(100))

        assertEquals("Rechazado", pedido.estado)
        assertEquals(0.0, pedido.calcularTotal(), 0.01)

        assertEquals(
            inventarioInicial,
            repositorio.obtenerInventario()
        )

        assertEquals(
            1,
            repositorio.obtenerPedidos().size
        )
    }

    @Test
    fun generarIdentificadoresUnicos() {
        val pedidoA =
            repositorio.registrarPedido(crearBorrador())

        val pedidoB =
            repositorio.registrarPedido(crearBorrador())

        assertEquals(1, pedidoA.idPedido)
        assertEquals(2, pedidoB.idPedido)
    }

    @Test
    fun impedirRegistroDuplicadoDelMismoBorrador() {
        val borrador = crearBorrador()

        repositorio.registrarPedido(borrador)

        val inventario =
            repositorio.obtenerInventario()

        assertThrows(IllegalArgumentException::class.java) {
            repositorio.registrarPedido(borrador)
        }

        assertEquals(
            inventario,
            repositorio.obtenerInventario()
        )

        assertEquals(
            1,
            repositorio.obtenerPedidos().size
        )
    }

    @Test
    fun buscarPedidoPorIdentificador() {
        val pedido =
            repositorio.registrarPedido(crearBorrador())

        assertSame(
            pedido,
            repositorio.buscarPedidoPorId(1)
        )
    }

    // Combinación de pedidos

    @Test
    fun combinarBorradoresSinModificarStock() {
        val inventarioInicial =
            repositorio.obtenerInventario()

        val primero = crearBorrador(2)
        val segundo = crearBorrador(3)

        val combinado = repositorio.combinarPedidos(
            primero,
            segundo
        )

        assertNull(combinado.idPedido)
        assertEquals(1, combinado.productos.size)
        assertEquals(listOf(5), combinado.cantidades)

        assertEquals(
            inventarioInicial,
            repositorio.obtenerInventario()
        )
    }

    @Test
    fun registrarCombinadoDescuentaStockUnaSolaVez() {
        val combinado = repositorio.combinarPedidos(
            crearBorrador(2),
            crearBorrador(3)
        )

        val pedido =
            repositorio.registrarPedido(combinado)

        assertEquals(1, pedido.idPedido)
        assertEquals(53550.0, pedido.calcularTotal(), 0.01)

        val inventario =
            repositorio.obtenerInventario()

        assertEquals(25, inventario["Masa"])
        assertEquals(50, inventario["Queso"])
        assertEquals(25, inventario["Pepperoni"])

        assertEquals(
            1,
            repositorio.obtenerPedidos().size
        )
    }

    @Test
    fun impedirRegistroDeBorradoresYaCombinados() {
        val primero = crearBorrador(2)
        val segundo = crearBorrador(3)

        repositorio.combinarPedidos(
            primero,
            segundo
        )

        assertThrows(IllegalArgumentException::class.java) {
            repositorio.registrarPedido(primero)
        }

        assertThrows(IllegalArgumentException::class.java) {
            repositorio.registrarPedido(segundo)
        }

        assertTrue(
            repositorio.obtenerPedidos().isEmpty()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionDePedidosRegistrados() {
        val primero =
            repositorio.registrarPedido(crearBorrador())

        val segundo =
            repositorio.registrarPedido(crearBorrador())

        repositorio.combinarPedidos(
            primero,
            segundo
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionConsigoMismo() {
        val borrador = crearBorrador()

        repositorio.combinarPedidos(
            borrador,
            borrador
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionSuperiorAlMaximo() {
        repositorio.combinarPedidos(
            crearBorrador(60),
            crearBorrador(50)
        )
    }

    // Cancelaciones

    @Test
    fun cancelarPedidoDevuelveIngredientes() {
        val inventarioInicial =
            repositorio.obtenerInventario()

        val pedido =
            repositorio.registrarPedido(crearBorrador(3))

        val cancelado = repositorio.cancelarPedido(
            requireNotNull(pedido.idPedido)
        )

        assertEquals("Cancelado", cancelado.estado)
        assertEquals(0.0, cancelado.calcularTotal(), 0.01)

        assertEquals(
            inventarioInicial,
            repositorio.obtenerInventario()
        )
    }

    @Test
    fun impedirDobleDevolucionDeIngredientes() {
        val inventarioInicial =
            repositorio.obtenerInventario()

        val pedido =
            repositorio.registrarPedido(crearBorrador())

        val id = requireNotNull(pedido.idPedido)

        repositorio.cancelarPedido(id)

        assertThrows(IllegalArgumentException::class.java) {
            repositorio.cancelarPedido(id)
        }

        assertEquals(
            inventarioInicial,
            repositorio.obtenerInventario()
        )
    }

    @Test
    fun impedirCancelacionDePedidoRechazado() {
        val inventarioInicial =
            repositorio.obtenerInventario()

        val pedido =
            repositorio.registrarPedido(crearBorrador(100))

        assertThrows(IllegalArgumentException::class.java) {
            repositorio.cancelarPedido(
                requireNotNull(pedido.idPedido)
            )
        }

        assertEquals(
            inventarioInicial,
            repositorio.obtenerInventario()
        )
    }

    // Gestión de repartidores

    @Test
    fun obtenerZonasSinDuplicados() {
        assertEquals(
            listOf("Santiago Centro", "Providencia"),
            repositorio.obtenerZonasDeReparto()
        )
    }

    @Test
    fun completarFlujoDeEntrega() {
        val pedido =
            repositorio.registrarPedido(crearBorrador())

        val id = requireNotNull(pedido.idPedido)

        repositorio.marcarPedidoListo(id)

        assertEquals("Listo", pedido.estado)

        val repartidor = requireNotNull(
            repositorio.asignarRepartidor(
                id,
                "Santiago Centro"
            )
        )

        assertEquals("En camino", pedido.estado)
        assertFalse(repartidor.disponible)

        repositorio.finalizarEntrega(id)

        assertEquals("Entregado", pedido.estado)
        assertTrue(repartidor.disponible)

        assertNull(
            repositorio.obtenerRepartidorAsignado(id)
        )
    }


    @Test
    fun rechazarAsignacionFueraDeCobertura() {

        val pedido =
            repositorio.registrarPedido(crearBorrador())

        val id = requireNotNull(pedido.idPedido)

        repositorio.marcarPedidoListo(id)

        val excepcion = assertThrows(
            IllegalArgumentException::class.java
        ) {
            repositorio.asignarRepartidor(
                id,
                "Las Condes"
            )
        }

        assertEquals(
            "La zona de reparto debe corresponder a la comuna del cliente: Santiago Centro.",
            excepcion.message
        )

        assertEquals("Listo", pedido.estado)

        assertNull(
            repositorio.obtenerRepartidorAsignado(id)
        )

        assertTrue(
            repositorio.obtenerRepartidores()
                .all { it.disponible }
        )
    }



    @Test
    fun rechazarAsignacionDeZonaIncompatibleDesdeRepositorio() {

        val pedido =
            repositorio.registrarPedido(crearBorrador())

        val id = requireNotNull(pedido.idPedido)

        repositorio.marcarPedidoListo(id)

        val inventarioAntes =
            repositorio.obtenerInventario()

        assertThrows(IllegalArgumentException::class.java) {

            repositorio.asignarRepartidor(
                id,
                "Providencia"
            )
        }

        assertEquals("Listo", pedido.estado)

        assertNull(
            repositorio.obtenerRepartidorAsignado(id)
        )

        assertTrue(
            repositorio.obtenerRepartidores()
                .all { it.disponible }
        )

        assertEquals(
            inventarioAntes,
            repositorio.obtenerInventario()
        )
    }

    @Test
    fun asignarAutomaticamenteSegunComunaDelCliente() {

        val pedido =
            repositorio.registrarPedido(crearBorrador())

        val id = requireNotNull(pedido.idPedido)

        repositorio.marcarPedidoListo(id)

        val repartidor = requireNotNull(
            repositorio.asignarRepartidor(id)
        )

        assertEquals(
            "Santiago Centro",
            repartidor.zonaReparto
        )

        assertEquals("Carlos Palacios", repartidor.nombre)
        assertEquals("En camino", pedido.estado)
        assertFalse(repartidor.disponible)
    }

    @Test
    fun asignarAutomaticamenteClienteDeProvidencia() {

        val clienteProvidencia = Cliente(
            nombre = "Ana Pérez",
            contacto = "987654321",
            direccion = "Av. Providencia 1500",
            correo = "ana@gmail.com",
            comuna = Comuna.PROVIDENCIA
        )

        repositorio.registrarCliente(clienteProvidencia)

        val borrador = repositorio.crearPedido(
            correoCliente = clienteProvidencia.correo,
            productosSeleccionados = listOf(pepperoni),
            cantidades = listOf(1),
            fechaPedido = fecha
        )

        val pedido = repositorio.registrarPedido(borrador)

        val id = requireNotNull(pedido.idPedido)

        repositorio.marcarPedidoListo(id)

        val repartidor = requireNotNull(
            repositorio.asignarRepartidor(id)
        )

        assertEquals("Providencia", repartidor.zonaReparto)
        assertEquals("María González", repartidor.nombre)
        assertEquals("En camino", pedido.estado)
        assertFalse(repartidor.disponible)
    }

    @Test
    fun mantenerPedidoListoSiNoHayRepartidoresEnSuComuna() {

        val pedidoA = repositorio.registrarPedido(
            crearBorrador(cantidad = 1)
        )

        val pedidoB = repositorio.registrarPedido(
            crearBorrador(cantidad = 1)
        )

        val pedidoC = repositorio.registrarPedido(
            crearBorrador(cantidad = 1)
        )

        val idA = requireNotNull(pedidoA.idPedido)
        val idB = requireNotNull(pedidoB.idPedido)
        val idC = requireNotNull(pedidoC.idPedido)

        repositorio.marcarPedidoListo(idA)
        repositorio.marcarPedidoListo(idB)
        repositorio.marcarPedidoListo(idC)

        assertNotNull(
            repositorio.asignarRepartidor(idA)
        )

        assertNotNull(
            repositorio.asignarRepartidor(idB)
        )

        assertNull(
            repositorio.asignarRepartidor(idC)
        )

        assertEquals("Listo", pedidoC.estado)

        assertNull(
            repositorio.obtenerRepartidorAsignado(idC)
        )

        val maria = repositorio.obtenerRepartidores()
            .first { it.nombre == "María González" }

        assertTrue(maria.disponible)

        // Liberar un repartidor de Santiago Centro.

        repositorio.finalizarEntrega(idA)

        val repartidor = requireNotNull(
            repositorio.asignarRepartidor(idC)
        )

        assertEquals("Carlos Palacios", repartidor.nombre)
        assertEquals("En camino", pedidoC.estado)
    }


    // Resumen dinámico

    @Test
    fun obtenerResumenInicial() {
        val resumen = repositorio.obtenerResumen()

        assertEquals(0, resumen.totalClientes)
        assertEquals(0, resumen.totalPedidos)
        assertNull(resumen.ultimoCliente)
        assertEquals(0.0, resumen.totalVentas, 0.01)
    }

    @Test
    fun actualizarResumenAlRegistrarClientes() {
        repositorio.registrarCliente(cliente)

        repositorio.registrarCliente(
            Cliente(
                nombre = "Ana Pérez",
                contacto = "987654321",
                direccion = "Providencia",
                correo = "ana@gmail.com",
                comuna = Comuna.PROVIDENCIA
            )
        )

        val resumen = repositorio.obtenerResumen()

        assertEquals(2, resumen.totalClientes)
        assertEquals("Ana Pérez", resumen.ultimoCliente)
    }

    @Test
    fun actualizarResumenAlRegistrarPedidos() {
        repositorio.registrarPedido(crearBorrador())

        val resumen = repositorio.obtenerResumen()

        assertEquals(1, resumen.totalClientes)
        assertEquals(1, resumen.totalPedidos)
        assertEquals(1, resumen.pedidosPendientes)
        assertEquals("Pedro González", resumen.ultimoCliente)
    }

    @Test
    fun actualizarResumenAlCancelarPedido() {
        val pedido =
            repositorio.registrarPedido(crearBorrador())

        repositorio.cancelarPedido(
            requireNotNull(pedido.idPedido)
        )

        val resumen = repositorio.obtenerResumen()

        assertEquals(1, resumen.totalPedidos)
        assertEquals(0, resumen.pedidosPendientes)
        assertEquals(1, resumen.pedidosCancelados)
        assertEquals(0.0, resumen.totalVentas, 0.01)
    }

    @Test
    fun actualizarResumenAlRechazarPedido() {
        repositorio.registrarPedido(crearBorrador(100))

        val resumen = repositorio.obtenerResumen()

        assertEquals(1, resumen.totalPedidos)
        assertEquals(0, resumen.pedidosPendientes)
        assertEquals(1, resumen.pedidosRechazados)
    }

    @Test
    fun actualizarResumenYVentasAlCompletarEntrega() {
        val pedido =
            repositorio.registrarPedido(crearBorrador())

        val id = requireNotNull(pedido.idPedido)

        repositorio.marcarPedidoListo(id)

        repositorio.asignarRepartidor(
            id,
            "Santiago Centro"
        )

        repositorio.finalizarEntrega(id)

        val resumen = repositorio.obtenerResumen()

        assertEquals(1, resumen.totalPedidos)
        assertEquals(0, resumen.pedidosPendientes)
        assertEquals(1, resumen.pedidosCompletados)
        assertEquals(23800.0, resumen.totalVentas, 0.01)
    }

}
