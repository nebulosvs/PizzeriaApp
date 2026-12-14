package com.example.pizzeriaapp.nucleo

import android.content.Context
import com.example.pizzeriaapp.datos.sincronizacion.AlmacenSincronizacion
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Guarda en SharedPreferences qué estado de cada pedido ya se sincronizó
 * y cuándo fue la última sincronización.
 *
 * Los estados se guardan como texto `id=estado;id=estado`, con cada estado
 * codificado para que los espacios y tildes no rompan el formato.
 */
class AlmacenSincronizacionPreferencias(
    context: Context,
    nombreArchivo: String = ARCHIVO
) : AlmacenSincronizacion {

    private val preferencias = context.applicationContext
        .getSharedPreferences(nombreArchivo, Context.MODE_PRIVATE)

    override fun leerEstados(): Map<Int, String> {

        val texto = preferencias.getString(CLAVE_ESTADOS, null)
            ?: return emptyMap()

        return texto
            .split(";")
            .filter { it.isNotBlank() }
            .mapNotNull { par ->

                val partes = par.split("=", limit = 2)

                val id = partes.getOrNull(0)?.toIntOrNull()
                val estado = partes.getOrNull(1)

                if (id != null && estado != null) {
                    id to URLDecoder.decode(estado, "UTF-8")
                } else {
                    null
                }
            }
            .toMap()
    }

    override fun ultimaSincronizacionMs(): Long? {

        return if (preferencias.contains(CLAVE_FECHA)) {
            preferencias.getLong(CLAVE_FECHA, 0L)
        } else {
            null
        }
    }

    override fun guardar(estados: Map<Int, String>, fechaMs: Long) {

        val texto = estados.entries.joinToString(";") { (id, estado) ->
            "$id=${URLEncoder.encode(estado, "UTF-8")}"
        }

        preferencias.edit()
            .putString(CLAVE_ESTADOS, texto)
            .putLong(CLAVE_FECHA, fechaMs)
            .apply()
    }

    /** Borra lo guardado (lo usan las pruebas). */
    fun limpiar() {
        preferencias.edit().clear().apply()
    }

    companion object {
        const val ARCHIVO = "sincronizacion_pedidos"
        private const val CLAVE_ESTADOS = "estados"
        private const val CLAVE_FECHA = "ultima_sincronizacion"
    }
}
