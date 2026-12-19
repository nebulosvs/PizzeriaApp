package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.FranjaHoraria
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria
import com.example.pizzeriaapp.datos.servicio.InventarioService
import com.example.pizzeriaapp.datos.servicio.PedidoService
import com.example.pizzeriaapp.datos.servicio.RepartidorService
import com.example.pizzeriaapp.utilidades.Validaciones
import java.time.LocalDate
import com.example.pizzeriaapp.datos.utils.ConfiguracionInventario
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.persistencia.AlmacenEventos
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.persistencia.ObservadorRepositorio
import com.example.pizzeriaapp.datos.persistencia.ErrorPersistencia
import com.example.pizzeriaapp.datos.persistencia.ResultadoRestauracion
import com.example.pizzeriaapp.datos.persistencia.aDatosRegistro
import com.example.pizzeriaapp.datos.persistencia.recrearPedido
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Punto central de acceso a los datos de la pizzería.
 *
 * Desde la semana 8 el repositorio es compartido por todas las Activities,
 * el servicio de seguimiento, el Content Provider y el Broadcast Receiver.
 *
 * @param almacenEventos almacén opcional donde se guarda cada operación
 * exitosa. Con él, [restaurar] reconstruye el estado al reiniciar la app.
 * Sin almacén (valor por defecto) el repositorio funciona solo en memoria,
 * igual que en las semanas anteriores.
 */
class PizzeriaRepository(
    private val almacenEventos: AlmacenEventos? = null
) : RepositorioPizzeria {

    private val observadores =
        CopyOnWriteArrayList<ObservadorRepositorio>()

    /** Evita volver a guardar eventos mientras se restauran. */
    private var restaurando = false

    /**
     * Eventos aplicados y guardados, en orden. Si un evento nuevo no se
     * puede guardar, el estado se reconstruye con esta lista para que lo
     * que hay en memoria coincida siempre con lo guardado.
     */
    private val historial = mutableListOf<EventoPizzeria>()

    private val clientes =
        linkedMapOf<String, Cliente>()

    private val borradoresRegistrados =
        mutableSetOf<Pedido>()

    private val pedidosConStockReservado =
        mutableSetOf<Int>()

    private val productos: List<Producto> = listOf(

        Pizza(
            nombre = "Pepperoni",
            precio = 10000.0,
            ingredientes = mapOf(
                "Masa" to 1,
                "Queso" to 2,
                "Pepperoni" to 3
            )
        ),

        Pizza(
            nombre = "Cuatro Quesos",
            precio = 12000.0,
            ingredientes = mapOf(
                "Masa" to 1,
                "Queso" to 4
            )
        ),

        Pizza(
            nombre = "Jamón y Champiñones",
            precio = 11000.0,
            ingredientes = mapOf(
                "Masa" to 1,
                "Queso" to 2,
                "Jamón" to 2,
                "Champiñones" to 2
            )
        )
    )

    private var inventarioService = crearInventarioService()

    private var pedidoService = PedidoService()

    private var repartidorService = crearRepartidorService()

    private fun crearInventarioService() = InventarioService(
        ConfiguracionInventario.obtenerStockInicial()
    )

    private fun crearRepartidorService() = RepartidorService(
        listOf(
            Repartidor(
                nombre = "Carlos Palacios",
                contacto = "912345678",
                zonaReparto = "Santiago Centro"
            ),
            Repartidor(
                nombre = "María González",
                contacto = "923456789",
                zonaReparto = "Providencia"
            ),
            Repartidor(
                nombre = "Juan Pérez",
                contacto = "934567890",
                zonaReparto = "Santiago Centro"
            )
        )
    )

    // Gestión de clientes

    @Synchronized
    override fun registrarCliente(cliente: Cliente): Cliente {

        val existente = clientes[cliente.correo]

        if (existente != null) {

            require(
                !existente.tieneDatosDiferentes(cliente)
            ) {
                "Ya existe un cliente con ese correo y datos diferentes."
            }

            return existente
        }

        clientes[cliente.correo] = cliente

        notificarCambio(
            EventoPizzeria.ClienteRegistrado(
                nombre = cliente.nombre,
                contacto = cliente.contacto,
                direccion = cliente.direccion,
                correo = cliente.correo,
                comuna = cliente.comuna.name,
                preferencias = cliente.preferencias
            )
        )

        return cliente
    }

    @Synchronized
    override fun actualizarCliente(cliente: Cliente): Cliente {

        requireNotNull(clientes[cliente.correo]) {
            "No existe un cliente con el correo ${cliente.correo}."
        }

        clientes[cliente.correo] = cliente

        // Si no se puede guardar, notificarCambio reconstruye el estado.
        notificarCambio(
            EventoPizzeria.ClienteActualizado(
                correo = cliente.correo,
                nombre = cliente.nombre,
                contacto = cliente.contacto,
                direccion = cliente.direccion,
                comuna = cliente.comuna.name,
                preferencias = cliente.preferencias
            )
        )

        return cliente
    }

    @Synchronized
    override fun eliminarCliente(correo: String) {

        val correoNormalizado = Validaciones.normalizarCorreo(correo)

        requireNotNull(clientes[correoNormalizado]) {
            "No existe un cliente con el correo $correoNormalizado."
        }

        val enCurso = pedidoService.obtenerPedidos().count {
            it.cliente.correo == correoNormalizado &&
                    it.estado in Pedido.ESTADOS_ACTIVOS
        }

        check(enCurso == 0) {
            "No se puede eliminar: el cliente tiene $enCurso pedido(s) en curso."
        }

        clientes.remove(correoNormalizado)

        notificarCambio(EventoPizzeria.ClienteEliminado(correoNormalizado))
    }

    @Synchronized
    override fun obtenerClientes(): List<Cliente> {
        return clientes.values.toList()
    }

    @Synchronized
    override fun buscarClientePorCorreo(correo: String): Cliente? {

        val correoNormalizado =
            Validaciones.normalizarCorreo(correo)

        return clientes[correoNormalizado]
    }

    // Gestión del catálogo

    override fun obtenerProductos(): List<Producto> {
        return productos.toList()
    }

    override fun buscarProducto(
        nombre: String,
        categoria: String
    ): Producto? {

        val nombreNormalizado =
            Validaciones.normalizarIdentidad(nombre)

        val categoriaNormalizada =
            Validaciones.normalizarIdentidad(categoria)

        return productos.find {

            Validaciones.normalizarIdentidad(
                it.nombre
            ) == nombreNormalizado &&

                    Validaciones.normalizarIdentidad(
                        it.categoria
                    ) == categoriaNormalizada
        }
    }

    // Gestión de pedidos

    @Synchronized
    override fun crearPedido(
        correoCliente: String,
        productosSeleccionados: List<Producto>,
        cantidades: List<Int>,
        fechaPedido: LocalDate,
        fechaInicioPromocion: LocalDate?,
        fechaFinPromocion: LocalDate?,
        tamano: TamanoPizza,
        preferencias: PreferenciasEntrega
    ): Pedido {

        val cliente = requireNotNull(
            buscarClientePorCorreo(correoCliente)
        ) {
            "El cliente no está registrado."
        }

        val productosCatalogo =
            productosSeleccionados.map { seleccionado ->

                requireNotNull(
                    productos.find { it == seleccionado }
                ) {
                    "El producto ${seleccionado.nombre} no existe en el catálogo."
                }
            }

        return Pedido(
            cliente = cliente,
            productos = productosCatalogo,
            cantidades = cantidades,
            fechaPedido = fechaPedido,
            fechaInicioPromocion = fechaInicioPromocion,
            fechaFinPromocion = fechaFinPromocion,
            tamano = tamano,
            preferencias = preferencias
        )
    }

    @Synchronized
    override fun registrarPedido(borrador: Pedido): Pedido {

        require(borrador.idPedido == null) {
            "El pedido ya está registrado."
        }

        require(borrador !in borradoresRegistrados) {
            "Este borrador ya fue procesado."
        }

        require(borrador.estado == "En preparación") {
            "El pedido debe estar en preparación."
        }

        val clienteRegistrado = requireNotNull(
            buscarClientePorCorreo(borrador.cliente.correo)
        ) {
            "El cliente no está registrado."
        }

        require(
            !clienteRegistrado.tieneDatosDiferentes(
                borrador.cliente
            )
        ) {
            "Los datos del cliente no coinciden con el registro."
        }

        val pedidoValidado = crearPedido(
            correoCliente = clienteRegistrado.correo,
            productosSeleccionados = borrador.productos,
            cantidades = borrador.cantidades,
            fechaPedido = borrador.fechaPedido,
            fechaInicioPromocion = borrador.fechaInicioPromocion,
            fechaFinPromocion = borrador.fechaFinPromocion,
            tamano = borrador.tamano,
            preferencias = borrador.preferencias
        )

        val stockSuficiente =
            inventarioService.descontarIngredientes(
                pedidoValidado
            )

        if (!stockSuficiente) {
            pedidoValidado.cambiarEstado("Rechazado")
        }

        val registrado =
            pedidoService.registrarPedido(pedidoValidado)

        if (stockSuficiente) {

            pedidosConStockReservado.add(
                requireNotNull(registrado.idPedido)
            )
        }

        // Si no se puede guardar, se deshace y el borrador sigue disponible.
        notificarCambio(pedidoValidado.aDatosRegistro())

        borradoresRegistrados.add(borrador)

        return registrado
    }

    @Synchronized
    override fun combinarPedidos(
        primero: Pedido,
        segundo: Pedido
    ): Pedido {

        require(primero !== segundo) {
            "No se puede combinar un pedido consigo mismo."
        }

        require(
            primero.idPedido == null &&
                    segundo.idPedido == null
        ) {
            "Solo se pueden combinar pedidos sin registrar."
        }

        require(
            primero !in borradoresRegistrados &&
                    segundo !in borradoresRegistrados
        ) {
            "Uno de los pedidos ya fue procesado."
        }

        val combinado = primero + segundo

        borradoresRegistrados.add(primero)
        borradoresRegistrados.add(segundo)

        return combinado
    }

    @Synchronized
    override fun obtenerPedidos(): List<Pedido> {
        return pedidoService.obtenerPedidos()
    }

    @Synchronized
    override fun obtenerPedidosDelDia(
        fecha: LocalDate
    ): List<Pedido> {

        return pedidoService.obtenerPedidosDelDia(fecha)
    }

    @Synchronized
    override fun buscarPedidoPorId(id: Int): Pedido? {
        return pedidoService.buscarPedidoPorId(id)
    }

    private fun obtenerPedidoObligatorio(id: Int): Pedido {

        return requireNotNull(
            pedidoService.buscarPedidoPorId(id)
        ) {
            "No existe el pedido con ID $id."
        }
    }

    @Synchronized
    override fun marcarPedidoListo(id: Int): Pedido {

        val pedido = obtenerPedidoObligatorio(id)

        pedido.cambiarEstado("Listo")

        notificarCambio(EventoPizzeria.PedidoListo(id))

        return pedido
    }

    @Synchronized
    override fun cancelarPedido(id: Int): Pedido {

        val pedido = obtenerPedidoObligatorio(id)

        require(pedido.estado == "En preparación") {
            "Solo se pueden cancelar pedidos en preparación."
        }

        require(id in pedidosConStockReservado) {
            "El pedido no tiene ingredientes reservados."
        }

        pedido.cambiarEstado("Cancelado")

        inventarioService.devolverIngredientes(pedido)

        pedidosConStockReservado.remove(id)

        notificarCambio(EventoPizzeria.PedidoCancelado(id))

        return pedido
    }

    @Synchronized
    override fun actualizarPreferenciasEntrega(
        id: Int,
        preferencias: PreferenciasEntrega
    ): Pedido {

        val pedido = obtenerPedidoObligatorio(id)

        val anteriores = pedido.preferencias

        pedido.actualizarPreferencias(preferencias)

        try {
            notificarCambio(
                EventoPizzeria.PreferenciasActualizadas(
                    idPedido = id,
                    instrucciones = preferencias.instrucciones,
                    sinContacto = preferencias.sinContacto,
                    franjaHoraria = preferencias.franjaHoraria.name
                )
            )
        } catch (e: ErrorPersistencia) {
            // El estado ya se reconstruyó; se deja también el objeto intacto.
            runCatching { pedido.actualizarPreferencias(anteriores) }
            throw e
        }

        return pedido
    }

    @Synchronized
    override fun eliminarPedido(id: Int) {

        val pedido = obtenerPedidoObligatorio(id)

        check(pedido.estado in Pedido.ESTADOS_ELIMINABLES) {
            "No se puede eliminar un pedido ${pedido.estado.lowercase()}: " +
                    "primero debe entregarse o cancelarse."
        }

        // Un pedido en preparación se cancela primero para devolver su stock.
        if (pedido.estado == "En preparación" && id in pedidosConStockReservado) {
            pedido.cambiarEstado("Cancelado")
            inventarioService.devolverIngredientes(pedido)
        }

        pedidosConStockReservado.remove(id)

        pedidoService.eliminarPedido(id)

        notificarCambio(EventoPizzeria.PedidoEliminado(id))
    }

    // Gestión del inventario

    @Synchronized
    override fun obtenerInventario(): Map<String, Int> {
        return inventarioService.obtenerInventario()
    }

    @Synchronized
    override fun obtenerIngredientesFaltantes(
        pedido: Pedido
    ): Map<String, Int> {

        return inventarioService
            .obtenerIngredientesFaltantes(pedido)
    }

    // Gestión de repartidores

    @Synchronized
    override fun obtenerRepartidores(): List<Repartidor> {

        return repartidorService.obtenerRepartidores()
    }

    @Synchronized
    override fun obtenerZonasDeReparto(): List<String> {

        return repartidorService
            .obtenerRepartidores()
            .map { it.zonaReparto }
            .distinctBy {
                Validaciones.normalizarIdentidad(it)
            }
    }

    @Synchronized
    override fun obtenerRepartidoresDisponibles(
        zona: String
    ): List<Repartidor> {

        return repartidorService
            .obtenerRepartidoresDisponibles(zona)
    }


    @Synchronized
    override fun asignarRepartidor(
        idPedido: Int,
        zona: String
    ): Repartidor? {

        val pedido = obtenerPedidoObligatorio(idPedido)

        val repartidor = repartidorService.asignarRepartidor(
            pedido,
            zona
        )

        if (repartidor != null) {
            notificarCambio(
                EventoPizzeria.RepartidorAsignado(idPedido, zona)
            )
        }

        return repartidor
    }

    @Synchronized
    override fun asignarRepartidor(
        idPedido: Int
    ): Repartidor? {

        val pedido = obtenerPedidoObligatorio(idPedido)

        return asignarRepartidor(
            idPedido,
            pedido.cliente.comuna.nombre
        )
    }


    @Synchronized
    override fun obtenerRepartidorAsignado(
        idPedido: Int
    ): Repartidor? {

        return repartidorService
            .obtenerRepartidorAsignado(idPedido)
    }

    @Synchronized
    override fun finalizarEntrega(idPedido: Int): Pedido {

        val pedido = obtenerPedidoObligatorio(idPedido)

        repartidorService.finalizarEntrega(pedido)

        pedidosConStockReservado.remove(idPedido)

        notificarCambio(EventoPizzeria.EntregaFinalizada(idPedido))

        return pedido
    }

    // Resumen dinámico

    @Synchronized
    override fun obtenerResumen(): ResumenPizzeria {

        val estados = pedidoService.obtenerResumenEstados()

        return ResumenPizzeria(
            totalClientes = clientes.size,
            totalPedidos = pedidoService.obtenerPedidos().size,
            ultimoCliente = clientes.values.lastOrNull()?.nombre,
            pedidosPendientes = estados["Pendientes"] ?: 0,
            pedidosCompletados = estados["Completados"] ?: 0,
            pedidosCancelados = estados["Cancelados"] ?: 0,
            pedidosRechazados = estados["Rechazados"] ?: 0,
            totalVentas = pedidoService.calcularTotalVentas()
        )
    }

    // Persistencia y observadores (semana 8)

    /**
     * Registra un [observador] que recibe un aviso después de cada operación
     * que modifica datos.
     */
    fun agregarObservador(observador: ObservadorRepositorio) {
        observadores.addIfAbsent(observador)
    }

    /** Deja de avisar a [observador]. */
    fun quitarObservador(observador: ObservadorRepositorio) {
        observadores.remove(observador)
    }

    /**
     * Vuelve a aplicar, en orden, los eventos guardados en el almacén para
     * reconstruir el estado de la pizzería (clientes, pedidos, inventario y
     * repartidores). Debe llamarse una sola vez, con el repositorio vacío.
     *
     * Los registros que no se pueden leer y los eventos que ya no se pueden
     * aplicar no detienen la restauración, pero tampoco se pierden en
     * silencio: quedan en el [ResultadoRestauracion] para avisar al usuario
     * y siguen guardados en el almacén.
     *
     * @throws RuntimeException si el almacén no se puede leer. Quien llama
     * decide qué hacer (la app trabaja sin guardar para no mezclar datos).
     */
    @Synchronized
    fun restaurar(): ResultadoRestauracion {

        val almacen = almacenEventos ?: return ResultadoRestauracion(0)

        require(clientes.isEmpty() && pedidoService.obtenerPedidos().isEmpty()) {
            "Solo se puede restaurar un repositorio vacío."
        }

        val lectura = almacen.leer()

        val rechazados = aplicarEnOrden(lectura.eventos)

        return ResultadoRestauracion(
            aplicados = lectura.eventos.size - rechazados.size,
            ilegibles = lectura.ilegibles,
            rechazados = rechazados
        )
    }

    /**
     * Aplica [eventos] sin volver a guardarlos ni avisar a los observadores.
     *
     * @return descripción de los eventos que no se pudieron aplicar.
     */
    private fun aplicarEnOrden(eventos: List<EventoPizzeria>): List<String> {

        val rechazados = mutableListOf<String>()

        restaurando = true

        try {

            eventos.forEach { evento ->

                try {
                    aplicarEvento(evento)
                } catch (e: RuntimeException) {
                    rechazados.add("${evento.tipo}: ${e.message ?: e.javaClass.simpleName}")
                }
            }

        } finally {
            restaurando = false
        }

        return rechazados
    }

    private fun aplicarEvento(evento: EventoPizzeria) {

        when (evento) {

            is EventoPizzeria.ClienteRegistrado -> registrarCliente(
                Cliente(
                    nombre = evento.nombre,
                    contacto = evento.contacto,
                    direccion = evento.direccion,
                    correo = evento.correo,
                    comuna = Comuna.valueOf(evento.comuna),
                    preferencias = evento.preferencias
                )
            )

            is EventoPizzeria.ClienteActualizado -> actualizarCliente(
                Cliente(
                    nombre = evento.nombre,
                    contacto = evento.contacto,
                    direccion = evento.direccion,
                    correo = evento.correo,
                    comuna = Comuna.valueOf(evento.comuna),
                    preferencias = evento.preferencias
                )
            )

            is EventoPizzeria.ClienteEliminado -> eliminarCliente(evento.correo)

            is EventoPizzeria.PreferenciasActualizadas -> actualizarPreferenciasEntrega(
                evento.idPedido,
                PreferenciasEntrega(
                    instrucciones = evento.instrucciones,
                    sinContacto = evento.sinContacto,
                    franjaHoraria = FranjaHoraria.desdeCodigo(evento.franjaHoraria)
                )
            )

            is EventoPizzeria.PedidoEliminado -> eliminarPedido(evento.idPedido)

            is EventoPizzeria.PedidoRegistrado -> registrarPedido(recrearPedido(evento))

            is EventoPizzeria.PedidoListo -> marcarPedidoListo(evento.idPedido)

            is EventoPizzeria.PedidoCancelado -> cancelarPedido(evento.idPedido)

            is EventoPizzeria.RepartidorAsignado -> asignarRepartidor(
                evento.idPedido,
                evento.zona
            )

            is EventoPizzeria.EntregaFinalizada -> finalizarEntrega(evento.idPedido)
        }
    }

    /**
     * Guarda el evento y avisa a los observadores.
     *
     * Primero se guarda: si el almacén falla, el cambio que ya se aplicó en
     * memoria se deshace (se reconstruye el estado desde [historial]) y se
     * lanza [ErrorPersistencia]. Así la memoria nunca queda con datos que
     * no están guardados. Durante la restauración solo se anota en el
     * historial, porque el evento ya está guardado.
     */
    private fun notificarCambio(evento: EventoPizzeria) {

        if (restaurando) {
            historial.add(evento)
            return
        }

        try {
            almacenEventos?.agregar(evento)
        } catch (e: RuntimeException) {
            reconstruirDesdeHistorial()
            throw ErrorPersistencia(e)
        }

        historial.add(evento)

        observadores.forEach { observador ->
            observador.alCambiar(evento)
        }
    }

    /** Vuelve al estado inicial y reaplica los eventos ya guardados. */
    private fun reconstruirDesdeHistorial() {

        val eventosGuardados = historial.toList()

        historial.clear()
        clientes.clear()
        pedidosConStockReservado.clear()
        inventarioService = crearInventarioService()
        pedidoService = PedidoService()
        repartidorService = crearRepartidorService()

        aplicarEnOrden(eventosGuardados)
    }
}
