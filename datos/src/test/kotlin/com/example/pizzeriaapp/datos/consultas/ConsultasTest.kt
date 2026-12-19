package com.example.pizzeriaapp.datos.consultas

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class ConsultasTest {

    private val repositorio = PizzeriaRepository()

    private val ana = repositorio.registrarCliente(
        Cliente("Ana Pérez", "912345678", "Los Leones 100", "ana@correo.cl", Comuna.PROVIDENCIA)
    )

    private val luis = repositorio.registrarCliente(
        Cliente("Luis Soto", "923456789", "Alameda 200", "luis@correo.cl", Comuna.SANTIAGO_CENTRO)
    )

    private val pepperoni = requireNotNull(repositorio.buscarProducto("Pepperoni"))
    private val quesos = requireNotNull(repositorio.buscarProducto("Cuatro Quesos"))
    private val jamon = requireNotNull(repositorio.buscarProducto("Jamón y Champiñones"))

    private fun registrar(
        cliente: Cliente,
        producto: com.example.pizzeriaapp.datos.modelo.Producto,
        cantidad: Int,
        dia: Int,
        tamano: TamanoPizza = TamanoPizza.MEDIANA
    ): Pedido = repositorio.registrarPedido(
        repositorio.crearPedido(
            cliente.correo, listOf(producto), listOf(cantidad), LocalDate.of(2026, 11, dia), tamano = tamano
        )
    )

    private val p1 = registrar(ana, pepperoni, 1, 10)
    private val p2 = registrar(luis, quesos, 2, 12, TamanoPizza.FAMILIAR)
    private val p3 = registrar(ana, jamon, 1, 14, TamanoPizza.PERSONAL)

    private fun ids(pedidos: List<Pedido>) = pedidos.map { it.idPedido }

    @Test
    fun porDefectoMuestraLosMasRecientesPrimero() {

        assertEquals(listOf(3, 2, 1), ids(ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), FiltroPedidos())))
    }

    @Test
    fun buscaSinDistinguirMayusculasNiTildes() {

        val porProducto = ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), FiltroPedidos(texto = "JAMON"))
        val porCliente = ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), FiltroPedidos(texto = "perez"))
        val porNumero = ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), FiltroPedidos(texto = "#2"))

        assertEquals(listOf(3), ids(porProducto))
        assertEquals(listOf(3, 1), ids(porCliente))
        assertEquals(listOf(2), ids(porNumero))
    }

    @Test
    fun combinaFiltrosAvanzados() {

        repositorio.marcarPedidoListo(1)

        val filtro = FiltroPedidos(
            estados = setOf("En preparación"),
            comuna = Comuna.PROVIDENCIA,
            desde = LocalDate.of(2026, 11, 11)
        )

        assertEquals(listOf(3), ids(ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), filtro)))
        assertEquals(3, filtro.criteriosActivos)
    }

    @Test
    fun filtraPorTamanoYTotalMinimo() {

        val familiar = FiltroPedidos(tamano = TamanoPizza.FAMILIAR)
        val caros = FiltroPedidos(totalMinimo = 20_000.0)

        assertEquals(listOf(2), ids(ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), familiar)))
        assertEquals(listOf(2), ids(ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), caros)))
    }

    @Test
    fun rangoDeFechasInvertidoFalla() {

        val filtro = FiltroPedidos(desde = LocalDate.of(2026, 11, 20), hasta = LocalDate.of(2026, 11, 1))

        assertThrows(IllegalArgumentException::class.java) {
            ConsultasPedidos.aplicar(repositorio.obtenerPedidos(), filtro)
        }
    }

    @Test
    fun ordenaPorTotalClienteYEstado() {

        repositorio.marcarPedidoListo(3)

        val pedidos = repositorio.obtenerPedidos()

        assertEquals(listOf(2, 1, 3), ids(ConsultasPedidos.ordenar(pedidos, OrdenPedidos.MAYOR_TOTAL)))
        assertEquals(listOf(3, 1, 2), ids(ConsultasPedidos.ordenar(pedidos, OrdenPedidos.MENOR_TOTAL)))
        assertEquals(listOf(1, 3, 2), ids(ConsultasPedidos.ordenar(pedidos, OrdenPedidos.CLIENTE_A_Z)))
        assertEquals(listOf(1, 2, 3), ids(ConsultasPedidos.ordenar(pedidos, OrdenPedidos.ESTADO)))
        assertEquals(listOf(1, 2, 3), ids(ConsultasPedidos.ordenar(pedidos, OrdenPedidos.MAS_ANTIGUOS)))
    }

    @Test
    fun cuentaPedidosPorEstado() {

        repositorio.cancelarPedido(2)

        val conteo = ConsultasPedidos.contarPorEstado(repositorio.obtenerPedidos())

        assertEquals(2, conteo["En preparación"])
        assertEquals(1, conteo["Cancelado"])
        assertEquals(0, conteo["Entregado"])
    }

    @Test
    fun clientesConHistorialYFiltros() {

        val lista = ConsultasClientes.conHistorial(repositorio.obtenerClientes(), repositorio.obtenerPedidos())

        val anaConHistorial = lista.first { it.cliente == ana }
        assertEquals(2, anaConHistorial.totalPedidos)
        assertEquals(2, anaConHistorial.pedidosEnCurso)

        val porComuna = ConsultasClientes.aplicar(lista, FiltroClientes(comuna = Comuna.SANTIAGO_CENTRO))
        assertEquals(listOf(luis), porComuna.map { it.cliente })

        val porTexto = ConsultasClientes.aplicar(lista, FiltroClientes(texto = "leones"))
        assertEquals(listOf(ana), porTexto.map { it.cliente })

        val masPedidos = ConsultasClientes.aplicar(lista, FiltroClientes(orden = OrdenClientes.MAS_PEDIDOS))
        assertEquals(listOf(ana, luis), masPedidos.map { it.cliente })

        val zA = ConsultasClientes.aplicar(lista, FiltroClientes(orden = OrdenClientes.NOMBRE_Z_A))
        assertEquals(listOf(luis, ana), zA.map { it.cliente })
    }

    @Test
    fun totalGastadoSoloCuentaPedidosEntregados() {

        repositorio.marcarPedidoListo(1)
        repositorio.asignarRepartidor(1)
        repositorio.finalizarEntrega(1)

        val lista = ConsultasClientes.conHistorial(repositorio.obtenerClientes(), repositorio.obtenerPedidos())
        val anaConHistorial = lista.first { it.cliente == ana }

        assertEquals(p1.calcularTotal(), anaConHistorial.totalGastado, 0.001)
        assertEquals(1, anaConHistorial.pedidosEnCurso)

        val conPedidosEnCurso = ConsultasClientes.aplicar(lista, FiltroClientes(soloConPedidosEnCurso = true))
        assertEquals(2, conPedidosEnCurso.size)
    }
}
