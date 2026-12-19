package com.example.pizzeriaapp.nucleo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base SQLite de la app. Tiene cuatro tablas:
 * - `eventos`: el historial de cambios (clientes, pedidos, estados) que se
 *   vuelve a aplicar al abrir la app ([AlmacenEventosSqlite]);
 * - `borradores`: los borradores de pedido que aún no se registran
 *   ([AlmacenBorradoresSqlite]), para que sobrevivan al cierre de la app;
 * - `cuentas` (semana 9): usuarios para iniciar sesión, con la contraseña
 *   guardada solo como hash ([AlmacenCuentasSqlite]);
 * - `actividades` (semana 9): la bitácora de lo que pasa en la app
 *   ([AlmacenActividadesSqlite]).
 *
 * Las actualizaciones de esquema nunca borran datos: [onUpgrade] aplica
 * migraciones paso a paso (de la versión 1 a la 2 se crea la tabla de
 * borradores y de la 2 a la 3 las de cuentas y actividades; los eventos se
 * conservan).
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
        crearTablasSemana9(db)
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

        if (versionAnterior < 3) {
            crearTablasSemana9(db)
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

    private fun crearTablasSemana9(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLA_CUENTAS (" +
                    "$COLUMNA_CORREO TEXT PRIMARY KEY, " +
                    "$COLUMNA_CONTENIDO TEXT NOT NULL)"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLA_ACTIVIDADES (" +
                    "$COLUMNA_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMNA_INSTANTE INTEGER NOT NULL, " +
                    "$COLUMNA_CATEGORIA TEXT NOT NULL, " +
                    "$COLUMNA_DESCRIPCION TEXT NOT NULL, " +
                    "$COLUMNA_USUARIO TEXT NOT NULL, " +
                    "$COLUMNA_ID_PEDIDO INTEGER, " +
                    "$COLUMNA_CORREO_CLIENTE TEXT)"
        )

        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_actividades_pedido " +
                    "ON $TABLA_ACTIVIDADES ($COLUMNA_ID_PEDIDO)"
        )
    }

    companion object {

        const val NOMBRE_BASE = "pizzeria.db"

        /** 1: solo eventos. 2: borradores. 3: cuentas y bitácora. */
        const val VERSION = 3

        const val TABLA_EVENTOS = "eventos"
        const val TABLA_BORRADORES = "borradores"
        const val COLUMNA_ID = "id"
        const val COLUMNA_ID_TEMPORAL = "id_temporal"
        const val COLUMNA_CONTENIDO = "contenido"
        const val COLUMNA_CREADO_EN = "creado_en"

        const val TABLA_CUENTAS = "cuentas"
        const val TABLA_ACTIVIDADES = "actividades"
        const val COLUMNA_CORREO = "correo"
        const val COLUMNA_INSTANTE = "instante"
        const val COLUMNA_CATEGORIA = "categoria"
        const val COLUMNA_DESCRIPCION = "descripcion"
        const val COLUMNA_USUARIO = "usuario"
        const val COLUMNA_ID_PEDIDO = "id_pedido"
        const val COLUMNA_CORREO_CLIENTE = "correo_cliente"
    }
}
