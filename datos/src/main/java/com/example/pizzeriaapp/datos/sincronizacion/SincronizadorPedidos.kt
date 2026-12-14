package com.example.pizzeriaapp.datos.sincronizacion

import com.example.pizzeriaapp.datos.modelo.Pedido

/**
 * Guarda qué estado tenía cada pedido en la última sincronización.
 *
 * En Android se implementa con `SharedPreferences`; en las pruebas se usa
 * [AlmacenSincronizacionEnMemoria].
 */
interface AlmacenSincronizacion {

    /** Estado sincronizado de cada pedido, por identificador. */
    fun leerEstados(): Map<Int, String>

    /** Momento de la última sincronización, en milisegundos, o `null`. */
    fun ultimaSincronizacionMs(): Long?

    /** Reemplaza los estados guardados y la fecha de sincronización. */
    fun guardar(estados: Map<Int, String>, fechaMs: Long)
}

/** Implementación en memoria de [AlmacenSincronizacion] para pruebas. */
class AlmacenSincronizacionEnMemoria : AlmacenSincronizacion {

    private var estados: Map<Int, String> = emptyMap()
    private var fecha: Long? = null

    @Synchronized
    override fun leerEstados(): Map<Int, String> = estados

    @Synchronized
    override fun ultimaSincronizacionMs(): Long? = fecha

    @Synchronized
    override fun guardar(estados: Map<Int, String>, fechaMs: Long) {
        this.estados = estados.toMap()
        this.fecha = fechaMs
    }
}

/**
 * Resultado de una sincronización.
 *
 * @property sincronizados pedidos nuevos o con cambios que se enviaron.
 * @property totalPedidos pedidos registrados en el momento de sincronizar.
 * @property fechaMs momento de la sincronización.
 */
data class ResultadoSincronizacion(
    val sincronizados: Int,
    val totalPedidos: Int,
    val fechaMs: Long
)

/**
 * Sincroniza los pedidos cuando el dispositivo se conecta a una red Wi-Fi.
 *
 * El Broadcast Receiver `ConectividadReceiver` llama a [sincronizar]. Un
 * pedido está pendiente si es nuevo o si su estado cambió desde la última
 * sincronización. Como la app no tiene servidor, sincronizar significa
 * marcar esos pedidos como enviados; el Content Provider muestra esa marca
 * en la columna `sincronizado`.
 */
class SincronizadorPedidos(
    private val almacen: AlmacenSincronizacion
) {

    /** Pedidos registrados que todavía no se sincronizan con su estado actual. */
    fun pendientes(pedidos: List<Pedido>): List<Pedido> {

        val sincronizados = almacen.leerEstados()

        return pedidos.filter { pedido ->
            val id = pedido.idPedido
            id != null && sincronizados[id] != pedido.estado
        }
    }

    /** Indica si [pedido] ya se sincronizó con su estado actual. */
    fun estaSincronizado(pedido: Pedido): Boolean {

        val id = pedido.idPedido ?: return false

        return almacen.leerEstados()[id] == pedido.estado
    }

    /** Momento de la última sincronización, o `null` si nunca se sincronizó. */
    fun ultimaSincronizacionMs(): Long? = almacen.ultimaSincronizacionMs()

    /** Sincroniza [pedidos] y devuelve cuántos estaban pendientes. */
    @Synchronized
    fun sincronizar(
        pedidos: List<Pedido>,
        ahoraMs: Long = System.currentTimeMillis()
    ): ResultadoSincronizacion {

        val pendientes = pendientes(pedidos)

        val estados = pedidos
            .filter { it.idPedido != null }
            .associate { requireNotNull(it.idPedido) to it.estado }

        almacen.guardar(estados, ahoraMs)

        return ResultadoSincronizacion(
            sincronizados = pendientes.size,
            totalPedidos = estados.size,
            fechaMs = ahoraMs
        )
    }
}
