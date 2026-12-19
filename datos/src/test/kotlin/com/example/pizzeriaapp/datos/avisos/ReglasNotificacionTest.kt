package com.example.pizzeriaapp.datos.avisos

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.persistencia.aDatosRegistro
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReglasNotificacionTest {

    private val repositorio = PizzeriaRepository()

    private val ana = repositorio.registrarCliente(
        Cliente("Ana Pérez", "912345678", "Los Leones 100", "ana@correo.cl", Comuna.PROVIDENCIA)
    )

    private val pepperoni = requireNotNull(repositorio.buscarProducto("Pepperoni"))

    private fun registrar(cantidad: Int) = repositorio.registrarPedido(
        repositorio.crearPedido(ana.correo, listOf(pepperoni), listOf(cantidad), LocalDate.of(2026, 11, 15))
    )

    @Test
    fun avisaQueElPedidoFueRecibido() {

        val pedido = registrar(1)

        val aviso = requireNotNull(ReglasNotificacion.avisoDeEvento(pedido.aDatosRegistro(), pedido))

        assertEquals(TipoAviso.ESTADO_PEDIDO, aviso.tipo)
        assertEquals("Recibimos el pedido #1", aviso.titulo)
        assertTrue(aviso.texto.startsWith("Ana,"))
        assertEquals(1, aviso.idPedido)
    }

    @Test
    fun avisaQueElPedidoFueRechazado() {

        // El stock inicial de pepperoni (40) no alcanza para 14 pizzas (42).
        val pedido = registrar(14)

        val aviso = requireNotNull(ReglasNotificacion.avisoDeEvento(pedido.aDatosRegistro(), pedido))

        assertEquals("Rechazado", pedido.estado)
        assertEquals("No pudimos aceptar el pedido #1", aviso.titulo)
    }

    @Test
    fun avisaListoYCanceladoPeroNoRepiteLoDelServicio() {

        val pedido = registrar(1)
        val id = requireNotNull(pedido.idPedido)

        assertEquals(
            "El pedido #1 está listo",
            ReglasNotificacion.avisoDeEvento(EventoPizzeria.PedidoListo(id), pedido)?.titulo
        )
        assertEquals(
            "El pedido #1 fue cancelado",
            ReglasNotificacion.avisoDeEvento(EventoPizzeria.PedidoCancelado(id), pedido)?.titulo
        )
        assertNull(ReglasNotificacion.avisoDeEvento(EventoPizzeria.RepartidorAsignado(id, "Providencia"), pedido))
        assertNull(ReglasNotificacion.avisoDeEvento(EventoPizzeria.EntregaFinalizada(id), pedido))
    }

    @Test
    fun avisaStockBajoSoloSiHayIngredientesBajoElUmbral() {

        assertNull(ReglasNotificacion.avisoStockBajo(mapOf("Masa" to 20, "Queso" to 30)))

        val aviso = requireNotNull(ReglasNotificacion.avisoStockBajo(mapOf("Masa" to 3, "Queso" to 30, "Jamón" to 5)))

        assertEquals(TipoAviso.STOCK_BAJO, aviso.tipo)
        assertEquals("Revisa el inventario: Jamón (5), Masa (3).", aviso.texto)
    }

    @Test
    fun avisaLaPromocionUnaVezAlDiaMientrasEstaVigente() {

        val hoy = ConfiguracionPromocional.fechaInicio

        assertNotNull(ReglasNotificacion.avisoPromocion(hoy, null))
        assertNotNull(ReglasNotificacion.avisoPromocion(hoy, hoy.minusDays(1)))
        assertNull(ReglasNotificacion.avisoPromocion(hoy, hoy))
        assertNull(ReglasNotificacion.avisoPromocion(ConfiguracionPromocional.fechaFin.plusDays(1), null))
    }
}
