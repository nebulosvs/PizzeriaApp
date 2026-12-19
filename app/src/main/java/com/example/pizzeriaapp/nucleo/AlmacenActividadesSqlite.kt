package com.example.pizzeriaapp.nucleo

import android.content.ContentValues
import com.example.pizzeriaapp.datos.bitacora.AlmacenActividades
import com.example.pizzeriaapp.datos.bitacora.CategoriaActividad
import com.example.pizzeriaapp.datos.bitacora.RegistroActividad
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CATEGORIA
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CORREO_CLIENTE
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_DESCRIPCION
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_ID
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_ID_PEDIDO
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_INSTANTE
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_USUARIO
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.TABLA_ACTIVIDADES

/**
 * Bitácora de actividades en la tabla `actividades` (semana 9).
 *
 * Se guardan como máximo [MAXIMO_REGISTROS] líneas: al pasar el límite se
 * borran las más antiguas para que la base no crezca sin fin.
 */
class AlmacenActividadesSqlite(
    private val base: BaseDatosPizzeria
) : AlmacenActividades {

    override fun agregar(registro: RegistroActividad): Long {

        val valores = ContentValues().apply {
            put(COLUMNA_INSTANTE, registro.instanteMs)
            put(COLUMNA_CATEGORIA, registro.categoria.name)
            put(COLUMNA_DESCRIPCION, registro.descripcion)
            put(COLUMNA_USUARIO, registro.usuario)
            if (registro.idPedido != null) put(COLUMNA_ID_PEDIDO, registro.idPedido)
            if (registro.correoCliente != null) put(COLUMNA_CORREO_CLIENTE, registro.correoCliente)
        }

        val db = base.writableDatabase

        val id = db.insertOrThrow(TABLA_ACTIVIDADES, null, valores)

        // Conserva solo las más recientes.
        db.execSQL(
            "DELETE FROM $TABLA_ACTIVIDADES WHERE $COLUMNA_ID NOT IN (" +
                    "SELECT $COLUMNA_ID FROM $TABLA_ACTIVIDADES " +
                    "ORDER BY $COLUMNA_ID DESC LIMIT $MAXIMO_REGISTROS)"
        )

        return id
    }

    override fun todos(): List<RegistroActividad> {

        val registros = mutableListOf<RegistroActividad>()

        base.readableDatabase.query(
            TABLA_ACTIVIDADES,
            arrayOf(
                COLUMNA_ID,
                COLUMNA_INSTANTE,
                COLUMNA_CATEGORIA,
                COLUMNA_DESCRIPCION,
                COLUMNA_USUARIO,
                COLUMNA_ID_PEDIDO,
                COLUMNA_CORREO_CLIENTE
            ),
            null,
            null,
            null,
            null,
            "$COLUMNA_INSTANTE DESC, $COLUMNA_ID DESC"
        ).use { cursor ->

            while (cursor.moveToNext()) {

                val categoria = CategoriaActividad.entries
                    .firstOrNull { it.name == cursor.getString(2) }
                    ?: CategoriaActividad.ERROR

                registros.add(
                    RegistroActividad(
                        id = cursor.getLong(0),
                        instanteMs = cursor.getLong(1),
                        categoria = categoria,
                        descripcion = cursor.getString(3) ?: "",
                        usuario = cursor.getString(4) ?: "",
                        idPedido = if (cursor.isNull(5)) null else cursor.getInt(5),
                        correoCliente = if (cursor.isNull(6)) null else cursor.getString(6)
                    )
                )
            }
        }

        return registros
    }

    /** Borra la bitácora (solo pruebas). */
    fun limpiar() {
        base.writableDatabase.delete(TABLA_ACTIVIDADES, null, null)
    }

    companion object {
        const val MAXIMO_REGISTROS = 2_000
    }
}
