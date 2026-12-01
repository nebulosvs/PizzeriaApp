package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.datos.utils.Promociones
import com.example.pizzeriaapp.datos.utils.ReflectionUtils
import com.example.pizzeriaapp.utilidades.Validaciones
import java.time.LocalDate

class Pedido(
    val idPedido: Int? = null,
    val cliente: Cliente,
    productos: List<Producto>,
    cantidades: List<Int>,
    estado: String = "En preparación",
    val tasaImpuesto: Double = 0.19,
    val fechaPedido: LocalDate = LocalDate.now(),
    val fechaInicioPromocion: LocalDate? = null,
    val fechaFinPromocion: LocalDate? = null
) {

    val productos: List<Producto>

    val cantidades: List<Int>

    var estado: String = estado
        private set

    companion object {

        val ESTADOS_VALIDOS = setOf(
            "En preparación",
            "Listo",
            "En camino",
            "Entregado",
            "Cancelado",
            "Rechazado"
        )
    }

    init {

        require(idPedido == null || idPedido > 0) {
            "El identificador del pedido debe ser positivo."
        }

        require(productos.isNotEmpty()) {
            "El pedido debe contener al menos un producto."
        }

        require(productos.size == cantidades.size) {
            "Los productos y cantidades deben coincidir."
        }

        require(cantidades.all {
            Validaciones.validarCantidad(it)
        }) {
            "Las cantidades deben estar entre 1 y 100."
        }

        require(estado in ESTADOS_VALIDOS) {
            "El estado del pedido no es válido."
        }

        require(tasaImpuesto in 0.0..1.0) {
            "La tasa de impuesto no es válida."
        }

        require(
            (fechaInicioPromocion == null) ==
                    (fechaFinPromocion == null)
        ) {
            "Se deben proporcionar ambas fechas de promoción."
        }

        if (fechaInicioPromocion != null &&
            fechaFinPromocion != null
        ) {
            require(
                !fechaFinPromocion.isBefore(fechaInicioPromocion)
            ) {
                "El período promocional no es válido."
            }
        }

        val productosAgrupados =
            linkedMapOf<Producto, Int>()

        productos.forEachIndexed { indice, producto ->

            val productoExistente =
                productosAgrupados.keys.find { it == producto }

            if (productoExistente != null) {

                require(
                    productoExistente.precio == producto.precio &&
                            productoExistente.ingredientes == producto.ingredientes &&
                            ReflectionUtils.esPromocionable(productoExistente) ==
                            ReflectionUtils.esPromocionable(producto) &&
                            ReflectionUtils.obtenerPorcentajePromocion(productoExistente) ==
                            ReflectionUtils.obtenerPorcentajePromocion(producto)
                ) {
                    "Existen datos incompatibles para ${producto.nombre}."
                }
            }

            val cantidadAcumulada =
                (productosAgrupados[producto] ?: 0) +
                        cantidades[indice]

            require(
                Validaciones.validarCantidad(cantidadAcumulada)
            ) {
                "La cantidad acumulada de ${producto.nombre} supera las 100 unidades."
            }

            productosAgrupados[producto] = cantidadAcumulada
        }

        this.productos = productosAgrupados.keys.toList()
        this.cantidades = productosAgrupados.values.toList()
    }

    fun calcularSubtotal(): Double {

        return productos.indices.sumOf { indice ->
            productos[indice].precio * cantidades[indice]
        }
    }

    fun calcularDescuento(): Double {

        val subtotal = calcularSubtotal()

        val descuentoCantidad =
            if (cantidades.sum() > 3) {
                subtotal * 0.10
            } else {
                0.0
            }

        val descuentoPromocional =
            if (fechaInicioPromocion != null &&
                fechaFinPromocion != null
            ) {
                Promociones.calcularDescuentoProductos(
                    productos = productos,
                    cantidades = cantidades,
                    fechaActual = fechaPedido,
                    fechaInicio = fechaInicioPromocion,
                    fechaFin = fechaFinPromocion
                )
            } else {
                0.0
            }

        return maxOf(
            descuentoCantidad,
            descuentoPromocional
        )
    }

    fun calcularImpuesto(): Double {

        return (
                calcularSubtotal() - calcularDescuento()
                ) * tasaImpuesto
    }

    fun calcularTotal(): Double {

        if (estado == "Cancelado" ||
            estado == "Rechazado"
        ) {
            return 0.0
        }

        return calcularSubtotal() -
                calcularDescuento() +
                calcularImpuesto()
    }

    fun cambiarEstado(nuevoEstado: String) {

        val transicionesPermitidas = when (estado) {

            "En preparación" ->
                setOf("Listo", "Cancelado", "Rechazado")

            "Listo" ->
                setOf("En camino")

            "En camino" ->
                setOf("Entregado")

            else -> emptySet()
        }

        require(nuevoEstado in transicionesPermitidas) {
            "No se puede cambiar de $estado a $nuevoEstado."
        }

        estado = nuevoEstado
    }

    fun asignarIdentificador(id: Int): Pedido {

        require(idPedido == null) {
            "El pedido ya tiene un identificador."
        }

        require(id > 0) {
            "El identificador debe ser positivo."
        }

        return Pedido(
            idPedido = id,
            cliente = cliente,
            productos = productos,
            cantidades = cantidades,
            estado = estado,
            tasaImpuesto = tasaImpuesto,
            fechaPedido = fechaPedido,
            fechaInicioPromocion = fechaInicioPromocion,
            fechaFinPromocion = fechaFinPromocion
        )
    }

    operator fun plus(otro: Pedido): Pedido {

        require(cliente == otro.cliente) {
            "Los pedidos deben pertenecer al mismo cliente."
        }

        require(!cliente.tieneDatosDiferentes(otro.cliente)) {
            "Los datos de los clientes son incompatibles."
        }

        require(
            estado == "En preparación" &&
                    otro.estado == "En preparación"
        ) {
            "Solo se pueden combinar pedidos en preparación."
        }

        require(tasaImpuesto == otro.tasaImpuesto) {
            "Los pedidos deben tener la misma tasa de impuesto."
        }

        require(fechaPedido == otro.fechaPedido) {
            "Los pedidos deben tener la misma fecha."
        }

        require(
            fechaInicioPromocion == otro.fechaInicioPromocion &&
                    fechaFinPromocion == otro.fechaFinPromocion
        ) {
            "Los períodos promocionales deben coincidir."
        }

        return Pedido(
            idPedido = null,
            cliente = cliente,
            productos = productos + otro.productos,
            cantidades = cantidades + otro.cantidades,
            estado = "En preparación",
            tasaImpuesto = tasaImpuesto,
            fechaPedido = fechaPedido,
            fechaInicioPromocion = fechaInicioPromocion,
            fechaFinPromocion = fechaFinPromocion
        )
    }

    fun mostrarResumen(): String {

        return buildString {

            appendLine(
                "Pedido: ${idPedido ?: "Sin registrar"}"
            )

            appendLine("Cliente: ${cliente.nombre}")

            appendLine("\nProductos:")

            productos.forEachIndexed { indice, producto ->

                appendLine(
                    "- ${producto.nombre} x${cantidades[indice]}"
                )
            }

            appendLine("\nSubtotal: $${calcularSubtotal()}")
            appendLine("Descuento: $${calcularDescuento()}")
            appendLine("Impuesto: $${calcularImpuesto()}")
            appendLine("Total: $${calcularTotal()}")
            appendLine("Estado: $estado")
        }
    }

    operator fun component1(): Int? = idPedido

    operator fun component2(): Cliente = cliente

    operator fun component3(): List<Producto> = productos

    operator fun component4(): List<Int> = cantidades

    operator fun component5(): String = estado

    operator fun component6(): Double = calcularTotal()
}
