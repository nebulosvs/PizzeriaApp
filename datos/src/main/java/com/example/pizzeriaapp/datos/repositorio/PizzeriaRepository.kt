package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Pizza
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria
import com.example.pizzeriaapp.datos.servicio.InventarioService
import com.example.pizzeriaapp.datos.servicio.PedidoService
import com.example.pizzeriaapp.datos.servicio.RepartidorService
import com.example.pizzeriaapp.utilidades.Validaciones
import java.time.LocalDate
import com.example.pizzeriaapp.datos.utils.ConfiguracionInventario

class PizzeriaRepository {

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

    private val inventarioService = InventarioService(
        ConfiguracionInventario.obtenerStockInicial()
    )

    private val pedidoService = PedidoService()

    private val repartidorService = RepartidorService(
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
    fun registrarCliente(cliente: Cliente): Cliente {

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

        return cliente
    }

    @Synchronized
    fun obtenerClientes(): List<Cliente> {
        return clientes.values.toList()
    }

    @Synchronized
    fun buscarClientePorCorreo(correo: String): Cliente? {

        val correoNormalizado =
            Validaciones.normalizarCorreo(correo)

        return clientes[correoNormalizado]
    }

    // Gestión del catálogo

    fun obtenerProductos(): List<Producto> {
        return productos.toList()
    }

    fun buscarProducto(
        nombre: String,
        categoria: String = "Pizza"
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
    fun crearPedido(
        correoCliente: String,
        productosSeleccionados: List<Producto>,
        cantidades: List<Int>,
        fechaPedido: LocalDate = LocalDate.now(),
        fechaInicioPromocion: LocalDate? = null,
        fechaFinPromocion: LocalDate? = null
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
            fechaFinPromocion = fechaFinPromocion
        )
    }

    @Synchronized
    fun registrarPedido(borrador: Pedido): Pedido {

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
            fechaFinPromocion = borrador.fechaFinPromocion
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

        borradoresRegistrados.add(borrador)

        if (stockSuficiente) {

            pedidosConStockReservado.add(
                requireNotNull(registrado.idPedido)
            )
        }

        return registrado
    }

    @Synchronized
    fun combinarPedidos(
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
    fun obtenerPedidos(): List<Pedido> {
        return pedidoService.obtenerPedidos()
    }

    @Synchronized
    fun obtenerPedidosDelDia(
        fecha: LocalDate = LocalDate.now()
    ): List<Pedido> {

        return pedidoService.obtenerPedidosDelDia(fecha)
    }

    @Synchronized
    fun buscarPedidoPorId(id: Int): Pedido? {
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
    fun marcarPedidoListo(id: Int): Pedido {

        val pedido = obtenerPedidoObligatorio(id)

        pedido.cambiarEstado("Listo")

        return pedido
    }

    @Synchronized
    fun cancelarPedido(id: Int): Pedido {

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

        return pedido
    }

    // Gestión del inventario

    @Synchronized
    fun obtenerInventario(): Map<String, Int> {
        return inventarioService.obtenerInventario()
    }

    @Synchronized
    fun obtenerIngredientesFaltantes(
        pedido: Pedido
    ): Map<String, Int> {

        return inventarioService
            .obtenerIngredientesFaltantes(pedido)
    }

    // Gestión de repartidores

    @Synchronized
    fun obtenerRepartidores(): List<Repartidor> {

        return repartidorService.obtenerRepartidores()
    }

    @Synchronized
    fun obtenerZonasDeReparto(): List<String> {

        return repartidorService
            .obtenerRepartidores()
            .map { it.zonaReparto }
            .distinctBy {
                Validaciones.normalizarIdentidad(it)
            }
    }

    @Synchronized
    fun obtenerRepartidoresDisponibles(
        zona: String
    ): List<Repartidor> {

        return repartidorService
            .obtenerRepartidoresDisponibles(zona)
    }


    @Synchronized
    fun asignarRepartidor(
        idPedido: Int,
        zona: String
    ): Repartidor? {

        val pedido = obtenerPedidoObligatorio(idPedido)

        return repartidorService.asignarRepartidor(
            pedido,
            zona
        )
    }

    @Synchronized
    fun asignarRepartidor(
        idPedido: Int
    ): Repartidor? {

        val pedido = obtenerPedidoObligatorio(idPedido)

        return repartidorService.asignarRepartidor(
            pedido,
            pedido.cliente.comuna.nombre
        )
    }


    @Synchronized
    fun obtenerRepartidorAsignado(
        idPedido: Int
    ): Repartidor? {

        return repartidorService
            .obtenerRepartidorAsignado(idPedido)
    }

    @Synchronized
    fun finalizarEntrega(idPedido: Int): Pedido {

        val pedido = obtenerPedidoObligatorio(idPedido)

        repartidorService.finalizarEntrega(pedido)

        pedidosConStockReservado.remove(idPedido)

        return pedido
    }

    // Resumen dinámico

    @Synchronized
    fun obtenerResumen(): ResumenPizzeria {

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
}
