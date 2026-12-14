package com.example.pizzeriaapp.nucleo

import android.content.Context
import android.util.Log
import com.example.pizzeriaapp.datos.borradores.GestorBorradores
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.datos.sincronizacion.ResultadoSincronizacion
import com.example.pizzeriaapp.datos.sincronizacion.SincronizadorPedidos
import com.example.pizzeriaapp.proveedor.PedidosContract
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Punto único de acceso a los datos de la app.
 *
 * Desde la semana 8 la app tiene varias Activities, un Service, un
 * Content Provider y un Broadcast Receiver. Todos deben ver los mismos
 * pedidos, así que comparten un único repositorio guardado aquí. Se
 * expone como la interfaz [RepositorioPizzeria] para que nadie dependa de
 * la implementación concreta.
 *
 * Además:
 * - persiste cada cambio en SQLite ([AlmacenEventosSqlite]) y lo restaura
 *   al iniciar; si algún registro no se puede recuperar, deja un aviso en
 *   [avisoPersistencia] en vez de omitirlo en silencio;
 * - guarda los borradores de pedido en SQLite ([AlmacenBorradoresSqlite])
 *   para que sobrevivan al cierre total de la app;
 * - publica [cambios] para que cada pantalla se actualice cuando el
 *   servicio o el receptor modifican datos;
 * - avisa al Content Provider ([PedidosContract.URI_PEDIDOS]) para que las
 *   apps que leen pedidos reciban la actualización;
 * - inicia [SeguimientoPedidosService] cuando un pedido sale a reparto.
 */
object ContenedorPizzeria {

    private const val ETIQUETA_LOG = "ContenedorPizzeria"

    @Volatile
    private var repositorioActual: RepositorioPizzeria? = null

    @Volatile
    private var gestorBorradoresActual: GestorBorradores? = null

    @Volatile
    private var sincronizadorActual: SincronizadorPedidos? = null

    private var baseDatos: BaseDatosPizzeria? = null

    private var almacenSincronizacion: AlmacenSincronizacionPreferencias? = null

    private val cargaInicialRealizada = AtomicBoolean(false)

    private val _cambios = MutableStateFlow(0L)

    /** Contador que aumenta cada vez que cambian los datos. */
    val cambios: StateFlow<Long> = _cambios.asStateFlow()

    private val _ultimaSincronizacion =
        MutableStateFlow<ResultadoSincronizacion?>(null)

    /** Resultado de la última sincronización hecha por el receptor. */
    val ultimaSincronizacion: StateFlow<ResultadoSincronizacion?> =
        _ultimaSincronizacion.asStateFlow()

    private val _avisoPersistencia = MutableStateFlow<String?>(null)

    /**
     * Aviso para el usuario cuando al abrir la app no se pudo recuperar
     * todo lo guardado. Lo muestra la pantalla de inicio una vez.
     */
    val avisoPersistencia: StateFlow<String?> = _avisoPersistencia.asStateFlow()

    /** Repositorio compartido. Requiere llamar antes a [inicializar]. */
    val repositorio: RepositorioPizzeria
        get() = checkNotNull(repositorioActual) {
            "ContenedorPizzeria no está inicializado."
        }

    /**
     * Borradores de pedido, guardados en SQLite. Viven aquí (y no en un
     * ViewModel) para conservarse entre Activities y entre aperturas de la app.
     */
    val borradores: GestorBorradores
        get() = checkNotNull(gestorBorradoresActual) {
            "ContenedorPizzeria no está inicializado."
        }

    /** Sincronizador de pedidos que usa el Broadcast Receiver. */
    val sincronizador: SincronizadorPedidos
        get() = checkNotNull(sincronizadorActual) {
            "ContenedorPizzeria no está inicializado."
        }

    /** Indica si ya se creó el repositorio. */
    val estaInicializado: Boolean
        get() = repositorioActual != null

    /**
     * Crea el repositorio y restaura los datos guardados.
     *
     * Se puede llamar varias veces: solo la primera tiene efecto. La llaman
     * la Application, el Content Provider (que se crea antes que la
     * Application) y el Broadcast Receiver.
     */
    @Synchronized
    fun inicializar(context: Context) {

        if (repositorioActual != null) return

        val app = context.applicationContext

        val base = BaseDatosPizzeria(app)
        val avisos = mutableListOf<String>()

        val repositorio = restaurarRepositorio(base, avisos)

        repositorio.agregarObservador { evento ->
            alCambiarRepositorio(app, evento)
        }

        // Los borradores se cargan después de restaurar: necesitan sus
        // clientes y productos. Durante la carga no se avisa a nadie,
        // porque todavía no hay pantallas abiertas.
        var avisarBorradores = false

        val gestor = GestorBorradores(
            repositorio = repositorio,
            almacen = AlmacenBorradoresSqlite(base),
            alCambiar = { if (avisarBorradores) avisarCambio(app) }
        )

        cargarBorradores(gestor, avisos)
        avisarBorradores = true

        val preferencias = AlmacenSincronizacionPreferencias(app)

        baseDatos = base
        almacenSincronizacion = preferencias
        sincronizadorActual = SincronizadorPedidos(preferencias)
        gestorBorradoresActual = gestor
        repositorioActual = repositorio

        _avisoPersistencia.value = avisos.takeIf { it.isNotEmpty() }
            ?.joinToString(separator = " ")
    }

    /**
     * Crea el repositorio y vuelve a aplicar los cambios guardados.
     *
     * Si la base no se puede leer, la app sigue funcionando solo en memoria
     * (sin escribir sobre los datos que no se pudieron leer) y avisa.
     */
    private fun restaurarRepositorio(
        base: BaseDatosPizzeria,
        avisos: MutableList<String>
    ): PizzeriaRepository {

        val repositorio = PizzeriaRepository(AlmacenEventosSqlite(base))

        return try {

            val resultado = repositorio.restaurar()

            resultado.ilegibles.forEach {
                Log.w(ETIQUETA_LOG, "Registro ${it.posicion} ilegible: ${it.motivo}")
            }

            resultado.rechazados.forEach {
                Log.w(ETIQUETA_LOG, "Cambio no aplicado: $it")
            }

            resultado.aviso()?.let { avisos.add(it) }

            repositorio

        } catch (e: RuntimeException) {

            Log.e(ETIQUETA_LOG, "No se pudo leer la base de datos", e)

            avisos.add(
                "No se pudieron leer los datos guardados. Los cambios de " +
                        "esta sesión no se guardarán."
            )

            PizzeriaRepository()
        }
    }

    private fun cargarBorradores(
        gestor: GestorBorradores,
        avisos: MutableList<String>
    ) {

        val problemas = try {
            gestor.cargar()
        } catch (e: RuntimeException) {
            listOf("Borradores: ${e.message}")
        }

        problemas.forEach { Log.w(ETIQUETA_LOG, it) }

        if (problemas.isNotEmpty()) {
            avisos.add(
                "No se pudieron recuperar ${problemas.size} borradores guardados."
            )
        }
    }

    /** La pantalla de inicio llama esto después de mostrar el aviso. */
    fun descartarAvisoPersistencia() {
        _avisoPersistencia.value = null
    }

    /**
     * Devuelve `true` solo la primera vez que se llama. El ViewModel lo usa
     * para mostrar la carga animada únicamente al abrir la app.
     */
    fun marcarCargaInicial(): Boolean {
        return cargaInicialRealizada.compareAndSet(false, true)
    }

    /** Avisa a pantallas y al Content Provider que los datos cambiaron. */
    fun avisarCambio(context: Context) {

        _cambios.update { it + 1 }

        context.applicationContext.contentResolver.notifyChange(
            PedidosContract.URI_PEDIDOS,
            null
        )
    }

    /** Guarda el resultado de una sincronización y avisa del cambio. */
    fun registrarSincronizacion(
        context: Context,
        resultado: ResultadoSincronizacion
    ) {

        _ultimaSincronizacion.value = resultado

        avisarCambio(context)
    }

    private fun alCambiarRepositorio(
        context: Context,
        evento: EventoPizzeria
    ) {

        avisarCambio(context)

        // Un pedido salió a reparto: el servicio sigue la entrega.
        if (evento is EventoPizzeria.RepartidorAsignado) {
            SeguimientoPedidosService.iniciar(context)
        }
    }

    /**
     * Deja la app sin datos (solo para pruebas instrumentadas): detiene el
     * servicio, vacía la base SQLite (eventos y borradores) y las preferencias y crea un
     * repositorio nuevo con los datos iniciales.
     */
    @Synchronized
    fun reiniciarParaPruebas(context: Context) {

        val app = context.applicationContext

        SeguimientoPedidosService.detener(app)

        baseDatos?.let { base ->
            AlmacenEventosSqlite(base).limpiar()
            AlmacenBorradoresSqlite(base).limpiar()
            base.close()
        }

        almacenSincronizacion?.limpiar()

        repositorioActual = null
        sincronizadorActual = null
        gestorBorradoresActual = null
        baseDatos = null
        almacenSincronizacion = null

        _ultimaSincronizacion.value = null
        _avisoPersistencia.value = null

        // En pruebas no se muestra la carga animada de 1,6 segundos.
        cargaInicialRealizada.set(true)

        inicializar(app)

        avisarCambio(app)
    }
}
