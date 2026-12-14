package com.example.pizzeriaapp.datos.borradores

import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria

/**
 * Pedido armado pero todavía sin registrar.
 *
 * @param idTemporal número con el que se identifica en pantalla.
 */
data class BorradorPedido(
    val idTemporal: Int,
    val pedido: Pedido
)

/**
 * Forma guardada de un borrador: su número y los datos para volver a
 * crear el pedido (los mismos que se guardan al registrar un pedido).
 */
data class BorradorGuardado(
    val idTemporal: Int,
    val datos: EventoPizzeria.PedidoRegistrado
)

/** Resultado de leer un [AlmacenBorradores]. */
data class LecturaBorradores(
    val borradores: List<BorradorGuardado>,
    val ilegibles: List<String> = emptyList()
)

/**
 * Lugar donde se guardan los borradores para que sobrevivan al cierre
 * completo de la app. En Android se usa SQLite (`AlmacenBorradoresSqlite`).
 */
interface AlmacenBorradores {

    /**
     * Reemplaza todos los borradores guardados por [borradores], de una sola
     * vez. Si falla debe lanzar una excepción y dejar los anteriores.
     */
    fun guardar(borradores: List<BorradorGuardado>)

    /** Lee los borradores; los que no se entienden van en `ilegibles`. */
    fun leer(): LecturaBorradores

    /** Borra todos los borradores. */
    fun limpiar()
}

/** Convierte el texto guardado en un [BorradorGuardado]. */
fun decodificarBorrador(idTemporal: Int, texto: String): BorradorGuardado {

    val datos = EventoPizzeria.decodificar(texto) as? EventoPizzeria.PedidoRegistrado
        ?: throw IllegalArgumentException("El registro no corresponde a un pedido.")

    return BorradorGuardado(idTemporal, datos)
}

/** Implementación en memoria de [AlmacenBorradores], para pruebas. */
open class AlmacenBorradoresEnMemoria : AlmacenBorradores {

    private var filas: List<Pair<Int, String>> = emptyList()

    @Synchronized
    override fun guardar(borradores: List<BorradorGuardado>) {
        filas = borradores.map { it.idTemporal to it.datos.codificar() }
    }

    @Synchronized
    override fun leer(): LecturaBorradores {

        val ilegibles = mutableListOf<String>()

        val borradores = filas.mapNotNull { (id, texto) ->

            try {
                decodificarBorrador(id, texto)
            } catch (e: RuntimeException) {
                ilegibles.add("Borrador #$id: ${e.message}")
                null
            }
        }

        return LecturaBorradores(borradores, ilegibles)
    }

    /** Agrega texto tal cual (para simular datos dañados en las pruebas). */
    @Synchronized
    fun agregarTexto(idTemporal: Int, texto: String) {
        filas = filas + (idTemporal to texto)
    }

    @Synchronized
    override fun limpiar() {
        filas = emptyList()
    }
}
