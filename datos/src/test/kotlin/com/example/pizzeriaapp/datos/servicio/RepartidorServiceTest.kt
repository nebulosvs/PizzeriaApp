package com.example.pizzeriaapp.datos.servicio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.Repartidor
import org.junit.Assert.*
import org.junit.Test
import com.example.pizzeriaapp.datos.modelo.Comuna

class RepartidorServiceTest {

    private val carlos = Repartidor(
        nombre = "Carlos Palacios",
        contacto = "912345678",
        zonaReparto = "Santiago Centro"
    )

    private val maria = Repartidor(
        nombre = "María González",
        contacto = "923456789",
        zonaReparto = "Providencia"
    )

    private val juan = Repartidor(
        nombre = "Juan Pérez",
        contacto = "934567890",
        zonaReparto = "Santiago Centro"
    )

    private val servicio = RepartidorService(
        listOf(carlos, maria, juan)
    )

    private val cliente = Cliente(
        nombre = "Pedro González",
        contacto = "945678901",
        direccion = "Santiago Centro",
        correo = "pedro@gmail.com",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private val clienteProvidencia = Cliente(
        nombre = "Ana Pérez",
        contacto = "987654321",
        direccion = "Av. Providencia 1500",
        correo = "ana@gmail.com",
        comuna = Comuna.PROVIDENCIA
    )

    private val pizza = Pizza(
        nombre = "Pepperoni",
        precio = 10000.0,
        ingredientes = mapOf("Masa" to 1)
    )

    private fun crearPedido(
        id: Int? = 1,
        estado: String = "Listo",
        cliente: Cliente = this.cliente
    ): Pedido {
        return Pedido(
            idPedido = id,
            cliente = cliente,
            productos = listOf(pizza),
            cantidades = listOf(2),
            estado = estado
        )
    }

    @Test
    fun normalizarTelefonoRepartidor() {
        assertEquals(
            "+56 (912) 345-678",
            carlos.contacto
        )
    }

    @Test
    fun obtenerTodosLosRepartidores() {
        assertEquals(
            3,
            servicio.obtenerRepartidores().size
        )
    }

    @Test
    fun obtenerRepartidoresPorZona() {
        val disponibles =
            servicio.obtenerRepartidoresDisponibles(
                "Santiago Centro"
            )

        assertEquals(2, disponibles.size)
        assertTrue(disponibles.contains(carlos))
        assertTrue(disponibles.contains(juan))
    }

    @Test
    fun normalizarZonaDeReparto() {
        val disponibles =
            servicio.obtenerRepartidoresDisponibles(
                " SANTIAGO   CENTRO "
            )

        assertEquals(2, disponibles.size)
    }

    @Test
    fun asignarRepartidorDisponible() {
        val pedido = crearPedido()

        val repartidor = servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )

        assertSame(carlos, repartidor)
        assertFalse(carlos.disponible)
        assertEquals("En camino", pedido.estado)
    }

    @Test
    fun obtenerRepartidorAsignado() {
        val pedido = crearPedido()

        servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )

        assertSame(
            carlos,
            servicio.obtenerRepartidorAsignado(1)
        )
    }

    @Test
    fun noAsignarRepartidorOcupado() {
        val pedidoA = crearPedido(id = 1)
        val pedidoB = crearPedido(id = 2)

        val repartidorA = servicio.asignarRepartidor(
            pedidoA,
            "Santiago Centro"
        )

        val repartidorB = servicio.asignarRepartidor(
            pedidoB,
            "Santiago Centro"
        )

        assertSame(carlos, repartidorA)
        assertSame(juan, repartidorB)

        assertFalse(carlos.disponible)
        assertFalse(juan.disponible)
    }

    @Test
    fun mantenerPedidoListoSinRepartidoresDisponibles() {

        val pedidoA = crearPedido(
            id = 1,
            cliente = clienteProvidencia
        )

        val pedidoB = crearPedido(
            id = 2,
            cliente = clienteProvidencia
        )

        servicio.asignarRepartidor(
            pedidoA,
            "Providencia"
        )

        val resultado = servicio.asignarRepartidor(
            pedidoB,
            "Providencia"
        )

        assertNull(resultado)
        assertEquals("Listo", pedidoB.estado)

        assertFalse(maria.disponible)

        assertTrue(carlos.disponible)
        assertTrue(juan.disponible)

        assertNull(
            servicio.obtenerRepartidorAsignado(2)
        )
    }

    @Test
    fun rechazarZonaIncompatible() {

        val pedido = crearPedido()

        assertThrows(IllegalArgumentException::class.java) {

            servicio.asignarRepartidor(
                pedido,
                "Las Condes"
            )
        }

        assertEquals("Listo", pedido.estado)

        assertTrue(carlos.disponible)
        assertTrue(maria.disponible)
        assertTrue(juan.disponible)

        assertNull(
            servicio.obtenerRepartidorAsignado(1)
        )
    }

    @Test
    fun finalizarEntregaYLiberarRepartidor() {
        val pedido = crearPedido()

        servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )

        servicio.finalizarEntrega(pedido)

        assertEquals("Entregado", pedido.estado)
        assertTrue(carlos.disponible)

        assertNull(
            servicio.obtenerRepartidorAsignado(1)
        )
    }

    @Test
    fun reutilizarRepartidorDespuesDeEntrega() {
        val pedidoA = crearPedido(id = 1)
        val pedidoB = crearPedido(id = 2)

        servicio.asignarRepartidor(
            pedidoA,
            "Santiago Centro"
        )

        servicio.finalizarEntrega(pedidoA)

        val repartidor = servicio.asignarRepartidor(
            pedidoB,
            "Santiago Centro"
        )

        assertSame(carlos, repartidor)
        assertFalse(carlos.disponible)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarPedidoSinIdentificador() {
        val pedido = crearPedido(id = null)

        servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarPedidoQueNoEstaListo() {
        val pedido = crearPedido(
            estado = "En preparación"
        )

        servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarAsignacionDuplicada() {
        val pedido = crearPedido()

        servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )

        servicio.asignarRepartidor(
            pedido,
            "Santiago Centro"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarFinalizacionSinAsignacion() {
        val pedido = crearPedido(
            estado = "En camino"
        )

        servicio.finalizarEntrega(pedido)
    }


    @Test
    fun rechazarAsignacionDeSantiagoCentroAProvidencia() {

        val pedido = crearPedido()

        assertThrows(IllegalArgumentException::class.java) {

            servicio.asignarRepartidor(
                pedido,
                "Providencia"
            )
        }

        assertEquals("Listo", pedido.estado)
        assertTrue(maria.disponible)

        assertNull(
            servicio.obtenerRepartidorAsignado(1)
        )
    }

    @Test
    fun rechazarAsignacionDeProvidenciaASantiagoCentro() {

        val pedido = crearPedido(
            cliente = clienteProvidencia
        )

        assertThrows(IllegalArgumentException::class.java) {

            servicio.asignarRepartidor(
                pedido,
                "Santiago Centro"
            )
        }

        assertEquals("Listo", pedido.estado)
        assertTrue(carlos.disponible)
        assertTrue(juan.disponible)

        assertNull(
            servicio.obtenerRepartidorAsignado(1)
        )
    }

    @Test
    fun asignarRepartidoraDeProvidencia() {

        val pedido = crearPedido(
            cliente = clienteProvidencia
        )

        val repartidor = servicio.asignarRepartidor(
            pedido,
            "Providencia"
        )

        assertSame(maria, repartidor)

        assertFalse(maria.disponible)
        assertTrue(carlos.disponible)
        assertTrue(juan.disponible)

        assertEquals("En camino", pedido.estado)
    }

    @Test
    fun aceptarZonaCompatibleNormalizada() {

        val pedido = crearPedido()

        val repartidor = servicio.asignarRepartidor(
            pedido,
            " SANTIAGO   CENTRO "
        )

        assertSame(carlos, repartidor)
        assertEquals("En camino", pedido.estado)
    }

    @Test
    fun noAsignarRepartidoresDeOtraComunaSiTodosEstanOcupados() {

        val pedidoA = crearPedido(id = 1)
        val pedidoB = crearPedido(id = 2)
        val pedidoC = crearPedido(id = 3)

        servicio.asignarRepartidor(
            pedidoA,
            "Santiago Centro"
        )

        servicio.asignarRepartidor(
            pedidoB,
            "Santiago Centro"
        )

        val resultado = servicio.asignarRepartidor(
            pedidoC,
            "Santiago Centro"
        )

        assertNull(resultado)

        assertFalse(carlos.disponible)
        assertFalse(juan.disponible)
        assertTrue(maria.disponible)

        assertEquals("Listo", pedidoC.estado)

        assertNull(
            servicio.obtenerRepartidorAsignado(3)
        )
    }

}
