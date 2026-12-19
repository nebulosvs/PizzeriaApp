package com.example.pizzeriaapp.nucleo

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.datos.autenticacion.ServicioAutenticacion
import com.example.pizzeriaapp.datos.autenticacion.Sesion
import com.example.pizzeriaapp.datos.avisos.ReglasNotificacion
import com.example.pizzeriaapp.datos.bitacora.AlmacenActividades
import com.example.pizzeriaapp.datos.bitacora.Bitacora
import com.example.pizzeriaapp.datos.bitacora.CategoriaActividad
import com.example.pizzeriaapp.datos.bitacora.RegistroActividad
import com.example.pizzeriaapp.datos.borradores.GestorBorradores
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.datos.sincronizacion.ResultadoSincronizacion
import com.example.pizzeriaapp.datos.sincronizacion.SincronizadorPedidos
import com.example.pizzeriaapp.notificaciones.Notificaciones
import com.example.pizzeriaapp.proveedor.PedidosContract
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import java.time.LocalDate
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
 *
 * Semana 9:
 * - [autenticacion] valida el inicio de sesión y la recuperación de
 *   contraseña (cuentas en la tabla SQLite `cuentas`);
 * - [sesion] guarda quién está conectado (dura [DURACION_SESION_MS]);
 * - cada cambio del repositorio queda en la bitácora ([actividades],
 *   tabla `actividades`) y, si corresponde, genera una notificación
 *   automática (estado del pedido, stock bajo, promoción del día);
 * - [registrarError] deja en la bitácora los errores que los componentes
 *   en segundo plano capturan (por ejemplo, al finalizar una entrega).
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

    @Volatile
    private var autenticacionActual: ServicioAutenticacion? = null

    @Volatile
    private var actividadesActual: AlmacenActividades? = null

    private var preferenciasSesion: SharedPreferences? = null

    private val _sesion = MutableStateFlow<Sesion?>(null)

    /** Usuario conectado, o `null` si nadie inició sesión. */
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    /** Servicio de inicio de sesión y recuperación de contraseña. */
    val autenticacion: ServicioAutenticacion
        get() = checkNotNull(autenticacionActual) {
            "ContenedorPizzeria no está inicializado."
        }

    /** Bitácora de actividades (semana 9). */
    val actividades: AlmacenActividades
        get() = checkNotNull(actividadesActual) {
            "ContenedorPizzeria no está inicializado."
        }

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

        val autenticacion = prepararAutenticacion(base, repositorio, avisos)

        actividadesActual = AlmacenActividadesSqlite(base)
        autenticacionActual = autenticacion
        preferenciasSesion = app.getSharedPreferences(PREFERENCIAS_SESION, Context.MODE_PRIVATE)
        _sesion.value = leerSesionGuardada()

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

    /**
     * Crea el servicio de cuentas, agrega las cuentas de demostración del
     * personal y una cuenta (sin contraseña) para cada cliente registrado.
     * Si la tabla falla, se usa memoria para que la app pueda abrirse igual.
     */
    private fun prepararAutenticacion(
        base: BaseDatosPizzeria,
        repositorio: RepositorioPizzeria,
        avisos: MutableList<String>
    ): ServicioAutenticacion {

        return try {

            val servicio = ServicioAutenticacion(AlmacenCuentasSqlite(base))

            servicio.sembrarCuentasDemo()

            repositorio.obtenerClientes().forEach {
                servicio.asegurarCuentaCliente(it.correo, it.nombre)
            }

            servicio

        } catch (e: RuntimeException) {

            Log.e(ETIQUETA_LOG, "No se pudieron leer las cuentas", e)

            avisos.add("No se pudieron leer las cuentas guardadas.")

            ServicioAutenticacion(
                com.example.pizzeriaapp.datos.autenticacion.AlmacenCuentasEnMemoria()
            ).also { it.sembrarCuentasDemo() }
        }
    }

    // Sesión (semana 9)

    /** Guarda la sesión abierta y la deja en la bitácora. */
    fun abrirSesion(context: Context, sesion: Sesion) {

        _sesion.value = sesion

        preferenciasSesion?.edit()
            ?.putString(CLAVE_CORREO, sesion.correo)
            ?.putString(CLAVE_NOMBRE, sesion.nombre)
            ?.putString(CLAVE_ROL, sesion.rol.name)
            ?.putLong(CLAVE_INICIO, sesion.inicioMs)
            ?.apply()

        registrarActividad(
            CategoriaActividad.SESION,
            "Inicio de sesión (${sesion.rol.nombreVisible()})",
            correoCliente = sesion.correo.takeIf { sesion.rol == Rol.CLIENTE }
        )

        avisarPromocionDelDia(context)
    }

    /** Cierra la sesión actual. */
    fun cerrarSesion() {

        val actual = _sesion.value ?: return

        registrarActividad(CategoriaActividad.SESION, "Cierre de sesión de ${actual.nombre}")

        _sesion.value = null

        // Se borra solo la sesión; la fecha del último aviso se conserva.
        preferenciasSesion?.edit()
            ?.remove(CLAVE_CORREO)
            ?.remove(CLAVE_NOMBRE)
            ?.remove(CLAVE_ROL)
            ?.remove(CLAVE_INICIO)
            ?.apply()
    }

    /**
     * Sesión vigente, o `null` si no hay o ya pasó [DURACION_SESION_MS].
     * Las Activities la consultan al abrirse.
     */
    fun sesionVigente(): Sesion? {

        val actual = _sesion.value ?: return null

        if (System.currentTimeMillis() - actual.inicioMs > DURACION_SESION_MS) {
            cerrarSesion()
            return null
        }

        return actual
    }

    private fun leerSesionGuardada(): Sesion? {

        val preferencias = preferenciasSesion ?: return null

        val correo = preferencias.getString(CLAVE_CORREO, null) ?: return null
        val nombre = preferencias.getString(CLAVE_NOMBRE, null) ?: return null
        val rol = preferencias.getString(CLAVE_ROL, null)
            ?.let { valor -> Rol.entries.find { it.name == valor } }
            ?: return null
        val inicio = preferencias.getLong(CLAVE_INICIO, 0L)

        if (System.currentTimeMillis() - inicio > DURACION_SESION_MS) return null

        return Sesion(correo, nombre, rol, inicio)
    }

    // Bitácora (semana 9)

    /**
     * Agrega una línea a la bitácora. Si no se puede guardar, solo se anota
     * en Logcat: la bitácora nunca debe impedir una operación.
     */
    fun registrarActividad(
        categoria: CategoriaActividad,
        descripcion: String,
        idPedido: Int? = null,
        correoCliente: String? = null
    ) {

        val almacen = actividadesActual ?: return

        try {
            almacen.agregar(
                RegistroActividad(
                    instanteMs = System.currentTimeMillis(),
                    categoria = categoria,
                    descripcion = descripcion,
                    usuario = usuarioActual(),
                    idPedido = idPedido,
                    correoCliente = correoCliente
                )
            )
        } catch (e: RuntimeException) {
            Log.e(ETIQUETA_LOG, "No se pudo guardar en la bitácora: $descripcion", e)
        }
    }

    /**
     * Deja un error en la bitácora (categoría Errores) y avisa a las
     * pantallas. Lo usan el servicio y el receptor al capturar excepciones.
     */
    fun registrarError(context: Context, descripcion: String, idPedido: Int? = null) {

        registrarActividad(CategoriaActividad.ERROR, descripcion, idPedido = idPedido)

        _cambios.update { it + 1 }

        Log.w(ETIQUETA_LOG, descripcion)
    }

    private fun usuarioActual(): String = _sesion.value?.nombre ?: "Sistema"

    /** Muestra el aviso de la promoción vigente una vez por día. */
    private fun avisarPromocionDelDia(context: Context) {

        val preferencias = preferenciasSesion ?: return

        val hoy = LocalDate.now()

        val ultimo = preferencias.getString(CLAVE_ULTIMA_PROMOCION, null)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        val aviso = ReglasNotificacion.avisoPromocion(hoy, ultimo) ?: return

        Notificaciones.mostrarAviso(context, aviso)

        preferencias.edit().putString(CLAVE_ULTIMA_PROMOCION, hoy.toString()).apply()

        registrarActividad(CategoriaActividad.NOTIFICACION, "Aviso enviado: ${aviso.titulo}")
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

        // Si algo de lo nuevo falla, la app sigue igual: el cambio ya se guardó.
        try {
            registrarEnBitacora(context, evento)
        } catch (e: RuntimeException) {
            Log.e(ETIQUETA_LOG, "No se pudo procesar el evento ${evento.tipo}", e)
        }

        avisarCambio(context)

        // Un pedido salió a reparto: el servicio sigue la entrega.
        if (evento is EventoPizzeria.RepartidorAsignado) {
            SeguimientoPedidosService.iniciar(context)
        }
    }

    /**
     * Bitácora, notificaciones automáticas y cuentas de clientes para cada
     * cambio del repositorio.
     */
    private fun registrarEnBitacora(context: Context, evento: EventoPizzeria) {

        val repositorio = repositorioActual

        val registrado = if (evento is EventoPizzeria.PedidoRegistrado) {
            repositorio?.obtenerPedidos()?.maxByOrNull { it.idPedido ?: 0 }
        } else {
            null
        }

        val registro = Bitacora.describir(
            evento = evento,
            instanteMs = System.currentTimeMillis(),
            usuario = usuarioActual(),
            idPedidoRegistrado = registrado?.idPedido,
            estadoRegistrado = registrado?.estado,
            clienteDePedido = { id ->
                repositorio?.buscarPedidoPorId(id)?.cliente?.let { it.nombre to it.correo }
            }
        )

        actividadesActual?.let { almacen ->
            try {
                almacen.agregar(registro)
            } catch (e: RuntimeException) {
                Log.e(ETIQUETA_LOG, "No se pudo guardar en la bitácora", e)
            }
        }

        // Notificaciones automáticas de estado.
        val idPedido = registro.idPedido
        val pedido = registrado ?: idPedido?.let { repositorio?.buscarPedidoPorId(it) }

        ReglasNotificacion.avisoDeEvento(evento, pedido)?.let { aviso ->
            Notificaciones.mostrarAviso(context, aviso)
        }

        // Stock bajo después de descontar ingredientes.
        if (evento is EventoPizzeria.PedidoRegistrado && repositorio != null) {
            ReglasNotificacion.avisoStockBajo(repositorio.obtenerInventario())?.let {
                Notificaciones.mostrarAviso(context, it)
            }
        }

        // Cada cliente tiene una cuenta para ver sus pedidos.
        val cuentas = autenticacionActual ?: return

        when (evento) {
            is EventoPizzeria.ClienteRegistrado ->
                cuentas.asegurarCuentaCliente(evento.correo, evento.nombre)
            is EventoPizzeria.ClienteActualizado ->
                cuentas.asegurarCuentaCliente(evento.correo, evento.nombre)
            is EventoPizzeria.ClienteEliminado ->
                cuentas.desactivarCuentaCliente(evento.correo)
            else -> Unit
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
            AlmacenCuentasSqlite(base).limpiar()
            AlmacenActividadesSqlite(base).limpiar()
            base.close()
        }

        almacenSincronizacion?.limpiar()
        preferenciasSesion?.edit()?.clear()?.apply()

        autenticacionActual = null
        actividadesActual = null
        preferenciasSesion = null
        _sesion.value = null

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

        // Las pruebas entran directo como administración (cuenta ficticia).
        _sesion.value = Sesion(
            correo = "admin@pizzeria.example",
            nombre = "Administración",
            rol = Rol.ADMINISTRADOR,
            inicioMs = System.currentTimeMillis()
        )

        avisarCambio(app)
    }

    /** Nombre del rol para mostrar. */
    fun Rol.nombreVisible(): String = when (this) {
        Rol.ADMINISTRADOR -> "administración"
        Rol.PERSONAL -> "personal"
        Rol.CLIENTE -> "cliente"
    }

    /** La sesión dura 8 horas (una jornada). */
    const val DURACION_SESION_MS = 8 * 60 * 60 * 1000L

    private const val PREFERENCIAS_SESION = "sesion_pizzeria"
    private const val CLAVE_CORREO = "correo"
    private const val CLAVE_NOMBRE = "nombre"
    private const val CLAVE_ROL = "rol"
    private const val CLAVE_INICIO = "inicio"
    private const val CLAVE_ULTIMA_PROMOCION = "ultima_promocion"
}
