package com.example.pizzeriaapp.nucleo

import android.content.ContentValues
import android.database.DatabaseUtils
import com.example.pizzeriaapp.datos.persistencia.AlmacenEventos
import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria
import com.example.pizzeriaapp.datos.persistencia.LecturaEventos
import com.example.pizzeriaapp.datos.persistencia.interpretarRegistros
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CONTENIDO
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CREADO_EN
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_ID
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.TABLA_EVENTOS

/**
 * Guarda en SQLite el historial de cambios de la pizzería.
 *
 * Cada fila es un [EventoPizzeria] codificado como texto. Al abrir la app,
 * el repositorio vuelve a aplicar estos eventos en orden, de modo que
 * clientes, pedidos, inventario y repartidores se recuperan aunque el
 * proceso se haya cerrado.
 *
 * - [agregar] lanza una excepción si no puede guardar; el repositorio la
 *   usa para deshacer el cambio en memoria.
 * - [leer] no descarta filas dañadas: las informa en
 *   [LecturaEventos.ilegibles] y las deja en la base para revisarlas.
 */
class AlmacenEventosSqlite(
    private val base: BaseDatosPizzeria
) : AlmacenEventos {

    /** Inserta el evento al final del historial. */
    override fun agregar(evento: EventoPizzeria) {

        val valores = ContentValues().apply {
            put(COLUMNA_CONTENIDO, evento.codificar())
            put(COLUMNA_CREADO_EN, System.currentTimeMillis())
        }

        base.writableDatabase.insertOrThrow(TABLA_EVENTOS, null, valores)
    }

    /** Lee todos los eventos en el orden en que ocurrieron. */
    override fun leer(): LecturaEventos {

        val filas = mutableListOf<Pair<Long, String>>()

        base.readableDatabase.query(
            TABLA_EVENTOS,
            arrayOf(COLUMNA_ID, COLUMNA_CONTENIDO),
            null,
            null,
            null,
            null,
            "$COLUMNA_ID ASC"
        ).use { cursor ->

            val indiceId = cursor.getColumnIndexOrThrow(COLUMNA_ID)
            val indiceContenido = cursor.getColumnIndexOrThrow(COLUMNA_CONTENIDO)

            while (cursor.moveToNext()) {
                filas.add(
                    cursor.getLong(indiceId) to
                            (cursor.getString(indiceContenido) ?: "")
                )
            }
        }

        return interpretarRegistros(filas)
    }

    /** Borra el historial completo. */
    override fun limpiar() {
        base.writableDatabase.delete(TABLA_EVENTOS, null, null)
    }

    /** Cantidad de eventos guardados (útil para pruebas y diagnóstico). */
    fun contarEventos(): Long {
        return DatabaseUtils.queryNumEntries(base.readableDatabase, TABLA_EVENTOS)
    }
}
