package com.example.pizzeriaapp.nucleo

import android.content.ContentValues
import com.example.pizzeriaapp.datos.borradores.AlmacenBorradores
import com.example.pizzeriaapp.datos.borradores.BorradorGuardado
import com.example.pizzeriaapp.datos.borradores.LecturaBorradores
import com.example.pizzeriaapp.datos.borradores.decodificarBorrador
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CONTENIDO
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_ID_TEMPORAL
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.TABLA_BORRADORES

/**
 * Guarda los borradores de pedido en SQLite para que no se pierdan al
 * cerrar la app por completo.
 *
 * [guardar] reemplaza la lista entera dentro de una transacción: si algo
 * falla no queda una lista a medias, se conserva la anterior.
 */
class AlmacenBorradoresSqlite(
    private val base: BaseDatosPizzeria
) : AlmacenBorradores {

    override fun guardar(borradores: List<BorradorGuardado>) {

        val db = base.writableDatabase

        db.beginTransaction()

        try {

            db.delete(TABLA_BORRADORES, null, null)

            borradores.forEach { borrador ->

                val valores = ContentValues().apply {
                    put(COLUMNA_ID_TEMPORAL, borrador.idTemporal)
                    put(COLUMNA_CONTENIDO, borrador.datos.codificar())
                }

                db.insertOrThrow(TABLA_BORRADORES, null, valores)
            }

            db.setTransactionSuccessful()

        } finally {
            db.endTransaction()
        }
    }

    override fun leer(): LecturaBorradores {

        val borradores = mutableListOf<BorradorGuardado>()
        val ilegibles = mutableListOf<String>()

        base.readableDatabase.query(
            TABLA_BORRADORES,
            arrayOf(COLUMNA_ID_TEMPORAL, COLUMNA_CONTENIDO),
            null,
            null,
            null,
            null,
            "$COLUMNA_ID_TEMPORAL ASC"
        ).use { cursor ->

            val indiceId = cursor.getColumnIndexOrThrow(COLUMNA_ID_TEMPORAL)
            val indiceContenido = cursor.getColumnIndexOrThrow(COLUMNA_CONTENIDO)

            while (cursor.moveToNext()) {

                val id = cursor.getInt(indiceId)

                try {
                    borradores.add(
                        decodificarBorrador(id, cursor.getString(indiceContenido) ?: "")
                    )
                } catch (e: RuntimeException) {
                    ilegibles.add("Borrador #$id: ${e.message}")
                }
            }
        }

        return LecturaBorradores(borradores, ilegibles)
    }

    override fun limpiar() {
        base.writableDatabase.delete(TABLA_BORRADORES, null, null)
    }
}
