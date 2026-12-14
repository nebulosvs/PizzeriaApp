package com.example.pizzeriaapp.nucleo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base SQLite de la app. Tiene dos tablas:
 * - `eventos`: el historial de cambios (clientes, pedidos, estados) que se
 *   vuelve a aplicar al abrir la app ([AlmacenEventosSqlite]);
 * - `borradores`: los borradores de pedido que aún no se registran
 *   ([AlmacenBorradoresSqlite]), para que sobrevivan al cierre de la app.
 *
 * Las actualizaciones de esquema nunca borran datos: [onUpgrade] aplica
 * migraciones paso a paso (de la versión 1 a la 2 solo se crea la tabla de
 * borradores, y los eventos se conservan).
 *
 * @param nombreBase nombre del archivo; las pruebas usan `null` para una
 * base en memoria.
 */
class BaseDatosPizzeria(
    context: Context,
    nombreBase: String? = NOMBRE_BASE
) : SQLiteOpenHelper(context.applicationContext, nombreBase, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        crearTablaEventos(db)
        crearTablaBorradores(db)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        versionAnterior: Int,
        versionNueva: Int
    ) {

        // Cada paso agrega lo nuevo de esa versión sin tocar lo existente.
        if (versionAnterior < 2) {
            crearTablaBorradores(db)
        }
    }

    override fun onDowngrade(
        db: SQLiteDatabase,
        versionAnterior: Int,
        versionNueva: Int
    ) {

        // SQLiteOpenHelper borra todo por defecto al bajar de versión.
        // Se prefiere fallar y conservar los datos para revisarlos.
        throw IllegalStateException(
            "La base de datos es de una versión más nueva ($versionAnterior) " +
                    "que la app ($versionNueva)."
        )
    }

    private fun crearTablaEventos(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLA_EVENTOS (" +
                    "$COLUMNA_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMNA_CONTENIDO TEXT NOT NULL, " +
                    "$COLUMNA_CREADO_EN INTEGER NOT NULL)"
        )
    }

    private fun crearTablaBorradores(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLA_BORRADORES (" +
                    "$COLUMNA_ID_TEMPORAL INTEGER PRIMARY KEY, " +
                    "$COLUMNA_CONTENIDO TEXT NOT NULL)"
        )
    }

    companion object {

        const val NOMBRE_BASE = "pizzeria.db"

        /** 1: solo eventos. 2: se agregan los borradores. */
        const val VERSION = 2

        const val TABLA_EVENTOS = "eventos"
        const val TABLA_BORRADORES = "borradores"
        const val COLUMNA_ID = "id"
        const val COLUMNA_ID_TEMPORAL = "id_temporal"
        const val COLUMNA_CONTENIDO = "contenido"
        const val COLUMNA_CREADO_EN = "creado_en"
    }
}
