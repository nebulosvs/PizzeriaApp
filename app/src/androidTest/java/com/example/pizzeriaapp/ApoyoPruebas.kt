package com.example.pizzeriaapp

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import java.time.LocalDate

/** Contexto de la app que se está probando. */
val contextoApp: Context
    get() = InstrumentationRegistry.getInstrumentation().targetContext

/** Repositorio compartido de la app. */
val repositorio: RepositorioPizzeria
    get() = ContenedorPizzeria.repositorio

/**
 * Deja la app sin datos antes de cada prueba y, opcionalmente, carga datos
 * de ejemplo. Acorta la entrega simulada (por defecto, 3 segundos) para
 * que el servicio termine pronto; las pruebas que necesitan que un pedido
 * siga "En camino" usan una duración larga.
 *
 * Debe ir antes que la regla que abre la Activity (ver [cadenaDeReglas]).
 */
class ReglaDatosLimpios(
    private val duracionEntregaMs: Long = 3_000L,
    private val habilitarServicio: Boolean = false,
    private val preparar: () -> Unit = {}
) : ExternalResource() {

    override fun before() {

        SeguimientoPedidosService.inicioHabilitado = false

        SeguimientoPedidosService.duracionEntregaMs =
            duracionEntregaMs

        SeguimientoPedidosService.intervaloMs = 250L

        ContenedorPizzeria.reiniciarParaPruebas(contextoApp)

        SeguimientoPedidosService.inicioHabilitado =
            habilitarServicio

        preparar()
    }

    override fun after() {

        SeguimientoPedidosService.inicioHabilitado = false

        try {

            SeguimientoPedidosService.detener(contextoApp)

            esperarHasta(
                timeoutMs = 5_000L,
                mensaje = "El servicio no se detuvo correctamente."
            ) {
                !SeguimientoPedidosService.enEjecucion
            }

        } finally {

            SeguimientoPedidosService.duracionEntregaMs = 30_000L
            SeguimientoPedidosService.intervaloMs = 1_000L
            SeguimientoPedidosService.inicioHabilitado = true
        }
    }
}

/**
 * Concede el permiso de notificaciones en Android 13+ para que el diálogo
 * del sistema no tape la app durante las pruebas.
 */
fun reglaPermisoNotificaciones(): TestRule {

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        RuleChain.emptyRuleChain()
    }
}

/** Encadena las reglas en el orden indicado (la primera es la exterior). */
fun cadenaDeReglas(vararg reglas: TestRule): RuleChain {

    return reglas.fold(RuleChain.emptyRuleChain()) { cadena, regla ->
        cadena.around(regla)
    }
}

/** Espera a que desaparezca la capa de carga. */
fun ComposeTestRule.esperarCarga(timeoutMs: Long = 10_000) {

    waitUntil(timeoutMs) {
        onAllNodesWithTag("capa_carga").fetchSemanticsNodes().isEmpty()
    }
}

/** Espera hasta que [condicion] se cumpla o falla al pasar [timeoutMs]. */
fun esperarHasta(
    timeoutMs: Long = 10_000,
    mensaje: String = "La condición no se cumplió a tiempo.",
    condicion: () -> Boolean
) {

    val limite = System.currentTimeMillis() + timeoutMs

    while (System.currentTimeMillis() < limite) {

        if (condicion()) return

        Thread.sleep(100)
    }

    throw AssertionError(mensaje)
}

/** Datos de ejemplo para las pruebas. */
object DatosPrueba {

    val ana = Cliente(
        nombre = "Ana Pérez",
        contacto = "912345678",
        direccion = "Los Leones 100",
        correo = "ana@correo.cl",
        comuna = Comuna.PROVIDENCIA
    )

    val luis = Cliente(
        nombre = "Luis Soto",
        contacto = "987654321",
        direccion = "Huérfanos 500",
        correo = "luis@correo.cl",
        comuna = Comuna.SANTIAGO_CENTRO
    )

    /** Registra el cliente (si falta) y un pedido; devuelve su id. */
    fun registrarPedido(
        cliente: Cliente = ana,
        producto: String = "Pepperoni",
        cantidad: Int = 1
    ): Int {

        repositorio.registrarCliente(cliente)

        val borrador = repositorio.crearPedido(
            correoCliente = cliente.correo,
            productosSeleccionados = listOf(
                requireNotNull(repositorio.buscarProducto(producto))
            ),
            cantidades = listOf(cantidad),
            fechaPedido = LocalDate.now()
        )

        return requireNotNull(repositorio.registrarPedido(borrador).idPedido)
    }

    /** Registra un pedido y lo deja "En camino" con un repartidor. */
    fun pedidoEnCamino(cliente: Cliente = luis): Int {

        val id = registrarPedido(cliente)

        repositorio.marcarPedidoListo(id)

        requireNotNull(repositorio.asignarRepartidor(id)) {
            "No hay repartidores disponibles para la prueba."
        }

        return id
    }
}
