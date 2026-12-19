package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.utilidades.Validaciones

/**
 * Preferencias de entrega de un pedido (semana 9).
 *
 * @param instrucciones indicaciones para el repartidor (por ejemplo,
 * "tocar el timbre dos veces"). Máximo [MAXIMO_INSTRUCCIONES] caracteres.
 * @param sinContacto si el cliente pidió que dejen el pedido en la puerta.
 * @param franjaHoraria franja preferida para recibir el pedido.
 */
class PreferenciasEntrega(
    instrucciones: String = "",
    val sinContacto: Boolean = false,
    val franjaHoraria: FranjaHoraria = FranjaHoraria.LO_ANTES_POSIBLE
) {

    val instrucciones: String = Validaciones.normalizarTexto(instrucciones)

    init {
        require(this.instrucciones.length <= MAXIMO_INSTRUCCIONES) {
            "Las instrucciones de entrega no pueden superar los $MAXIMO_INSTRUCCIONES caracteres."
        }
    }

    /** Texto corto para mostrar en tarjetas y notificaciones. */
    fun descripcion(): String {

        val partes = mutableListOf(franjaHoraria.nombre)

        if (sinContacto) partes.add("sin contacto")

        if (instrucciones.isNotEmpty()) partes.add("\"$instrucciones\"")

        return partes.joinToString(" · ")
    }

    override fun equals(other: Any?): Boolean {

        if (this === other) return true

        if (other !is PreferenciasEntrega) return false

        return instrucciones == other.instrucciones &&
                sinContacto == other.sinContacto &&
                franjaHoraria == other.franjaHoraria
    }

    override fun hashCode(): Int {
        return listOf(instrucciones, sinContacto, franjaHoraria).hashCode()
    }

    override fun toString(): String = descripcion()

    companion object {
        const val MAXIMO_INSTRUCCIONES = 120
    }
}

/** Franjas horarias en que el cliente prefiere recibir su pedido. */
enum class FranjaHoraria(val nombre: String) {

    LO_ANTES_POSIBLE("Lo antes posible"),

    ALMUERZO("Almuerzo (12:00 a 15:00)"),

    TARDE("Tarde (15:00 a 19:00)"),

    NOCHE("Noche (19:00 a 23:00)");

    override fun toString(): String = nombre

    companion object {

        /** Busca una franja por su nombre de enum; si no existe usa la primera. */
        fun desdeCodigo(codigo: String?): FranjaHoraria {
            return entries.firstOrNull { it.name == codigo } ?: LO_ANTES_POSIBLE
        }
    }
}
