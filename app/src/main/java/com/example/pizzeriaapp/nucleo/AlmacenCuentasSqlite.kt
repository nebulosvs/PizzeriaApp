package com.example.pizzeriaapp.nucleo

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.pizzeriaapp.datos.autenticacion.AlmacenCuentas
import com.example.pizzeriaapp.datos.autenticacion.CuentaUsuario
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CONTENIDO
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.COLUMNA_CORREO
import com.example.pizzeriaapp.nucleo.BaseDatosPizzeria.Companion.TABLA_CUENTAS
import org.json.JSONObject

/**
 * Guarda las cuentas de usuario en la tabla `cuentas` (semana 9).
 *
 * Cada fila tiene el correo como clave y la cuenta en JSON. La contraseña
 * y el código de recuperación solo se guardan como hash PBKDF2, nunca en
 * texto plano.
 */
class AlmacenCuentasSqlite(
    private val base: BaseDatosPizzeria
) : AlmacenCuentas {

    override fun buscar(correo: String): CuentaUsuario? {

        base.readableDatabase.query(
            TABLA_CUENTAS,
            arrayOf(COLUMNA_CONTENIDO),
            "$COLUMNA_CORREO = ?",
            arrayOf(correo),
            null,
            null,
            null
        ).use { cursor ->

            if (!cursor.moveToFirst()) return null

            return desdeJson(cursor.getString(0))
        }
    }

    override fun guardar(cuenta: CuentaUsuario) {

        val valores = ContentValues().apply {
            put(COLUMNA_CORREO, cuenta.correo)
            put(COLUMNA_CONTENIDO, aJson(cuenta))
        }

        base.writableDatabase.insertWithOnConflict(
            TABLA_CUENTAS,
            null,
            valores,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    override fun todas(): List<CuentaUsuario> {

        val cuentas = mutableListOf<CuentaUsuario>()

        base.readableDatabase.query(
            TABLA_CUENTAS,
            arrayOf(COLUMNA_CONTENIDO),
            null,
            null,
            null,
            null,
            "$COLUMNA_CORREO ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                desdeJson(cursor.getString(0))?.let { cuentas.add(it) }
            }
        }

        return cuentas
    }

    /** Borra todas las cuentas (solo pruebas). */
    fun limpiar() {
        base.writableDatabase.delete(TABLA_CUENTAS, null, null)
    }

    private fun aJson(cuenta: CuentaUsuario): String {

        return JSONObject().apply {
            put("correo", cuenta.correo)
            put("nombre", cuenta.nombre)
            put("rol", cuenta.rol.name)
            put("hashClave", cuenta.hashClave ?: JSONObject.NULL)
            put("activa", cuenta.activa)
            put("intentosFallidos", cuenta.intentosFallidos)
            put("bloqueadaHastaMs", cuenta.bloqueadaHastaMs)
            put("hashCodigo", cuenta.hashCodigo ?: JSONObject.NULL)
            put("codigoExpiraMs", cuenta.codigoExpiraMs)
            put("intentosCodigo", cuenta.intentosCodigo)
        }.toString()
    }

    /** Una fila dañada se ignora: la cuenta se puede volver a crear. */
    private fun desdeJson(texto: String?): CuentaUsuario? {

        if (texto.isNullOrBlank()) return null

        return try {

            val json = JSONObject(texto)

            fun textoONulo(clave: String): String? =
                if (json.isNull(clave)) null else json.getString(clave)

            CuentaUsuario(
                correo = json.getString("correo"),
                nombre = json.getString("nombre"),
                rol = Rol.valueOf(json.getString("rol")),
                hashClave = textoONulo("hashClave"),
                activa = json.optBoolean("activa", true),
                intentosFallidos = json.optInt("intentosFallidos", 0),
                bloqueadaHastaMs = json.optLong("bloqueadaHastaMs", 0L),
                hashCodigo = textoONulo("hashCodigo"),
                codigoExpiraMs = json.optLong("codigoExpiraMs", 0L),
                intentosCodigo = json.optInt("intentosCodigo", 0)
            )

        } catch (e: org.json.JSONException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
