package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.modelo.ResumenPizzeria
import java.time.LocalDate

/**
 * Operaciones de la pizzería que usan las pantallas y los componentes de
 * Android (semana 7: abstracción del repositorio).
 *
 * Los ViewModels, el servicio, el Content Provider y el receptor dependen
 * de esta interfaz y no de [PizzeriaRepository]. Así se pueden probar con
 * otra implementación y la clase concreta puede cambiar sin tocarlos
 * (principio de inversión de dependencias).
 *
 * La restauración y los observadores no están aquí: son detalles de
 * persistencia que solo usa quien crea el repositorio.
 */
interface RepositorioPizzeria {

    // Clientes

    /** Registra el cliente o devuelve el existente si tiene los mismos datos. */
    fun registrarCliente(cliente: Cliente): Cliente

    fun obtenerClientes(): List<Cliente>

    fun buscarClientePorCorreo(correo: String): Cliente?

    // Catálogo

    fun obtenerProductos(): List<Producto>

    fun buscarProducto(nombre: String, categoria: String = "Pizza"): Producto?

    // Pedidos

    /** Arma un pedido sin registrarlo (borrador). */
    fun crearPedido(
        correoCliente: String,
        productosSeleccionados: List<Producto>,
        cantidades: List<Int>,
        fechaPedido: LocalDate = LocalDate.now(),
        fechaInicioPromocion: LocalDate? = null,
        fechaFinPromocion: LocalDate? = null
    ): Pedido

    /** Registra el borrador; queda "Rechazado" si no hay stock. */
    fun registrarPedido(borrador: Pedido): Pedido

    /** Une dos borradores en uno nuevo. */
    fun combinarPedidos(primero: Pedido, segundo: Pedido): Pedido

    fun obtenerPedidos(): List<Pedido>

    fun obtenerPedidosDelDia(fecha: LocalDate = LocalDate.now()): List<Pedido>

    fun buscarPedidoPorId(id: Int): Pedido?

    fun marcarPedidoListo(id: Int): Pedido

    fun cancelarPedido(id: Int): Pedido

    // Inventario

    fun obtenerInventario(): Map<String, Int>

    fun obtenerIngredientesFaltantes(pedido: Pedido): Map<String, Int>

    // Repartidores

    fun obtenerRepartidores(): List<Repartidor>

    fun obtenerZonasDeReparto(): List<String>

    fun obtenerRepartidoresDisponibles(zona: String): List<Repartidor>

    fun asignarRepartidor(idPedido: Int, zona: String): Repartidor?

    /** Asigna un repartidor de la comuna del cliente. */
    fun asignarRepartidor(idPedido: Int): Repartidor?

    fun obtenerRepartidorAsignado(idPedido: Int): Repartidor?

    fun finalizarEntrega(idPedido: Int): Pedido

    // Resumen

    fun obtenerResumen(): ResumenPizzeria
}
