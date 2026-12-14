package com.example.pizzeriaapp.datos.borradores

import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.persistencia.aDatosRegistro
import com.example.pizzeriaapp.datos.persistencia.recrearPedido
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria

/**
 * Administra los borradores de pedido y los guarda en un
 * [AlmacenBorradores] para que no se pierdan al cerrar la app.
 *
 * Cada cambio se guarda primero y solo después se aplica en memoria: si
 * guardar falla, la lista queda igual que antes (y se lanza la excepción).
 *
 * @param alCambiar aviso para refrescar las pantallas después de cada cambio.
 */
class GestorBorradores(
    private val repositorio: RepositorioPizzeria,
    private val almacen: AlmacenBorradores? = null,
    private val alCambiar: (List<BorradorPedido>) -> Unit = {}
) {

    private var borradores: List<BorradorPedido> = emptyList()

    private var siguienteId = 1

    /** Borradores actuales, en el orden en que se crearon. */
    @Synchronized
    fun obtener(): List<BorradorPedido> = borradores

    @Synchronized
    fun buscar(idTemporal: Int): BorradorPedido? {
        return borradores.find { it.idTemporal == idTemporal }
    }

    /**
     * Carga los borradores guardados. Debe llamarse después de restaurar el
     * repositorio, porque cada borrador necesita su cliente y sus productos.
     *
     * @return descripción de los borradores que no se pudieron recuperar
     * (vacía si se recuperaron todos). No se descartan en silencio.
     */
    @Synchronized
    fun cargar(): List<String> {

        val lectura = almacen?.leer() ?: return emptyList()

        val problemas = lectura.ilegibles.toMutableList()

        val cargados = lectura.borradores.mapNotNull { guardado ->

            try {
                BorradorPedido(guardado.idTemporal, repositorio.recrearPedido(guardado.datos))
            } catch (e: RuntimeException) {
                problemas.add("Borrador #${guardado.idTemporal}: ${e.message}")
                null
            }
        }

        borradores = cargados
        siguienteId = (cargados.maxOfOrNull { it.idTemporal } ?: 0) + 1

        alCambiar(borradores)

        return problemas
    }

    /** Guarda [pedido] como borrador nuevo. */
    @Synchronized
    fun agregar(pedido: Pedido): BorradorPedido {

        val nuevo = BorradorPedido(siguienteId, pedido)

        actualizar(borradores + nuevo)

        siguienteId++

        return nuevo
    }

    /**
     * Quita el borrador y lo devuelve.
     *
     * @throws IllegalArgumentException si no existe.
     */
    @Synchronized
    fun quitar(idTemporal: Int): BorradorPedido {

        val borrador = requireNotNull(buscar(idTemporal)) {
            "El borrador no existe."
        }

        actualizar(borradores - borrador)

        return borrador
    }

    /** Vuelve a poner un borrador quitado (por ejemplo, si su registro falló). */
    @Synchronized
    fun devolver(borrador: BorradorPedido) {

        if (buscar(borrador.idTemporal) != null) return

        actualizar((borradores + borrador).sortedBy { it.idTemporal })
    }

    /** Une dos borradores en uno nuevo y quita los originales. */
    @Synchronized
    fun combinar(primerId: Int, segundoId: Int): BorradorPedido {

        require(primerId != segundoId) {
            "Debes seleccionar dos borradores diferentes."
        }

        val primero = requireNotNull(buscar(primerId)) {
            "El primer borrador no existe."
        }

        val segundo = requireNotNull(buscar(segundoId)) {
            "El segundo borrador no existe."
        }

        val combinado = BorradorPedido(
            siguienteId,
            repositorio.combinarPedidos(primero.pedido, segundo.pedido)
        )

        actualizar(borradores - primero - segundo + combinado)

        siguienteId++

        return combinado
    }

    /** Borra todos los borradores (se usa en las pruebas). */
    @Synchronized
    fun limpiar() {
        actualizar(emptyList())
        siguienteId = 1
    }

    private fun actualizar(nueva: List<BorradorPedido>) {

        almacen?.guardar(
            nueva.map { BorradorGuardado(it.idTemporal, it.pedido.aDatosRegistro()) }
        )

        borradores = nueva

        alCambiar(nueva)
    }
}
