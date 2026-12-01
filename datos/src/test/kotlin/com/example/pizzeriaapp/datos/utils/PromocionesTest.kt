package com.example.pizzeriaapp.datos.utils

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Comuna
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PromocionesTest {

    private val fechaInicio =
        LocalDate.of(2026, 11, 10)

    private val fechaFin =
        LocalDate.of(2026, 11, 20)

    private val fechaActiva =
        LocalDate.of(2026, 11, 15)

    private val fechaInactiva =
        LocalDate.of(2026, 11, 25)

    private val cliente = Cliente(
        nombre = "Pedro González",
        contacto = "912345678",
        direccion = "Santiago Centro",
        correo = "pedro@gmail.com",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    private val pepperoni = Pizza(
        nombre = "Pepperoni",
        precio = 10000.0,
        ingredientes = mapOf("Masa" to 1)
    )

    private val cuatroQuesos = Pizza(
        nombre = "Cuatro Quesos",
        precio = 12000.0,
        ingredientes = mapOf("Masa" to 1)
    )

    private val bebida = Producto(
        nombre = "Bebida",
        precio = 2000.0,
        categoria = "Bebestible"
    )

    private fun crearPedido(
        fecha: LocalDate = fechaActiva,
        cantidad: Int = 2,
        producto: Producto = pepperoni
    ): Pedido {
        return Pedido(
            cliente = cliente,
            productos = listOf(producto),
            cantidades = listOf(cantidad),
            fechaPedido = fecha,
            fechaInicioPromocion = fechaInicio,
            fechaFinPromocion = fechaFin
        )
    }

    @Test
    fun promocionActiva() {
        assertTrue(
            Promociones.estaEnPeriodoPromocional(
                fechaActiva,
                fechaInicio,
                fechaFin
            )
        )
    }

    @Test
    fun promocionInactiva() {
        assertFalse(
            Promociones.estaEnPeriodoPromocional(
                fechaInactiva,
                fechaInicio,
                fechaFin
            )
        )
    }

    @Test
    fun promocionIncluyeFechaDeInicio() {
        assertTrue(
            Promociones.estaEnPeriodoPromocional(
                fechaInicio,
                fechaInicio,
                fechaFin
            )
        )
    }

    @Test
    fun promocionIncluyeFechaDeTermino() {
        assertTrue(
            Promociones.estaEnPeriodoPromocional(
                fechaFin,
                fechaInicio,
                fechaFin
            )
        )
    }

    @Test
    fun promocionAntesDelPeriodo() {
        assertFalse(
            Promociones.estaEnPeriodoPromocional(
                fechaInicio.minusDays(1),
                fechaInicio,
                fechaFin
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarRangoDeFechasInvalido() {
        Promociones.estaEnPeriodoPromocional(
            fechaActiva,
            fechaFin,
            fechaInicio
        )
    }

    @Test
    fun identificarProductoPromocionable() {
        assertTrue(
            ReflectionUtils.esPromocionable(pepperoni)
        )

        assertEquals(
            15,
            ReflectionUtils.obtenerPorcentajePromocion(pepperoni)
        )
    }

    @Test
    fun identificarProductoNoPromocionable() {
        assertFalse(
            ReflectionUtils.esPromocionable(bebida)
        )

        assertEquals(
            0,
            ReflectionUtils.obtenerPorcentajePromocion(bebida)
        )
    }

    @Test
    fun aplicarDescuentoPromocional() {
        val pedido = crearPedido()

        assertEquals(3000.0, pedido.calcularDescuento(), 0.01)
        assertEquals(3230.0, pedido.calcularImpuesto(), 0.01)
        assertEquals(20230.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun noAplicarDescuentoFueraDelPeriodo() {
        val pedido = crearPedido(fecha = fechaInactiva)

        assertEquals(0.0, pedido.calcularDescuento(), 0.01)
        assertEquals(23800.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun descuentoSoloSobreProductosElegibles() {
        val pedido = Pedido(
            cliente = cliente,
            productos = listOf(pepperoni, bebida),
            cantidades = listOf(2, 1),
            fechaPedido = fechaActiva,
            fechaInicioPromocion = fechaInicio,
            fechaFinPromocion = fechaFin
        )

        assertEquals(22000.0, pedido.calcularSubtotal(), 0.01)
        assertEquals(3000.0, pedido.calcularDescuento(), 0.01)
        assertEquals(22610.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun aplicarMayorDescuentoSinAcumularlos() {
        val pedido = crearPedido(cantidad = 5)

        assertEquals(50000.0, pedido.calcularSubtotal(), 0.01)
        assertEquals(7500.0, pedido.calcularDescuento(), 0.01)
        assertEquals(50575.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun aplicarDescuentoPorCantidadFueraDePromocion() {
        val pedido = crearPedido(
            fecha = fechaInactiva,
            cantidad = 5
        )

        assertEquals(5000.0, pedido.calcularDescuento(), 0.01)
        assertEquals(53550.0, pedido.calcularTotal(), 0.01)
    }

    @Test
    fun combinarPedidosConPromocion() {
        val pedidoA = crearPedido(cantidad = 2)

        val pedidoB = crearPedido(
            cantidad = 1,
            producto = cuatroQuesos
        )

        val combinado = pedidoA + pedidoB

        assertEquals(32000.0, combinado.calcularSubtotal(), 0.01)
        assertEquals(4800.0, combinado.calcularDescuento(), 0.01)
        assertEquals(5168.0, combinado.calcularImpuesto(), 0.01)
        assertEquals(32368.0, combinado.calcularTotal(), 0.01)

        assertEquals(fechaInicio, combinado.fechaInicioPromocion)
        assertEquals(fechaFin, combinado.fechaFinPromocion)
        assertEquals(fechaActiva, combinado.fechaPedido)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCombinacionConFechasDiferentes() {
        val pedidoA = crearPedido(fecha = fechaActiva)
        val pedidoB = crearPedido(fecha = fechaInactiva)

        pedidoA + pedidoB
    }

    @Test
    fun inspeccionarClaseCliente() {
        val informacion =
            ReflectionUtils.mostrarEstructuraClase(cliente)

        assertTrue(informacion.contains("Clase: Cliente"))
        assertTrue(informacion.contains("Propiedades:"))
        assertTrue(informacion.contains("Métodos:"))
        assertTrue(informacion.contains("equals()"))
        assertTrue(informacion.contains("hashCode()"))
    }

    @Test
    fun inspeccionarClasePedido() {
        val pedido = crearPedido()

        val informacion =
            ReflectionUtils.mostrarEstructuraClase(pedido)

        assertTrue(informacion.contains("Clase: Pedido"))
        assertTrue(informacion.contains("Propiedades:"))
        assertTrue(informacion.contains("Métodos:"))
        assertTrue(informacion.contains("plus()"))
        assertTrue(informacion.contains("component6()"))
    }
}
