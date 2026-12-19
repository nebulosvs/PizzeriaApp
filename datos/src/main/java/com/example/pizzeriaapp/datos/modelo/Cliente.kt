package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.utilidades.Validaciones

class Cliente(
    nombre: String,
    contacto: String,
    direccion: String,
    correo: String,
    val comuna: Comuna,
    preferencias: String = ""
) : Usuario(
    nombre = Validaciones.normalizarTexto(nombre),
    contacto = Validaciones.normalizarTelefono(contacto)
) {

    val direccion: String =
        Validaciones.normalizarTexto(direccion)

    val correo: String =
        Validaciones.normalizarCorreo(correo)

    /**
     * Preferencias de compra (semana 9), por ejemplo "sin cebolla, paga con
     * tarjeta". No forman parte de la identidad del cliente.
     */
    val preferencias: String =
        Validaciones.normalizarTexto(preferencias)

    init {

        require(Validaciones.validarTexto(this.nombre)) {
            "El nombre del cliente no puede estar vacío."
        }

        require(Validaciones.validarTexto(this.direccion)) {
            "La dirección del cliente no puede estar vacía."
        }

        require(Validaciones.validarCorreo(this.correo)) {
            "El correo electrónico no es válido."
        }

        require(this.preferencias.length <= MAXIMO_PREFERENCIAS) {
            "Las preferencias de compra no pueden superar los $MAXIMO_PREFERENCIAS caracteres."
        }
    }

    override fun mostrarInformacion(): String {

        return """
            Nombre: $nombre
            Correo: $correo
            Teléfono: $contacto
            Dirección: $direccion
            Comuna: ${comuna.nombre}
            Preferencias: ${preferencias.ifEmpty { "Sin preferencias" }}
        """.trimIndent()
    }

    fun tieneDatosDiferentes(otro: Cliente): Boolean {

        return Validaciones.normalizarIdentidad(nombre) !=
                Validaciones.normalizarIdentidad(otro.nombre) ||

                contacto != otro.contacto ||

                Validaciones.normalizarIdentidad(direccion) !=
                Validaciones.normalizarIdentidad(otro.direccion) ||

                comuna != otro.comuna
    }

    override fun equals(other: Any?): Boolean {

        if (this === other) return true

        if (other !is Cliente) return false

        return correo == other.correo
    }

    override fun hashCode(): Int {

        return correo.hashCode()
    }

    operator fun component1(): String = nombre

    operator fun component2(): String = correo

    operator fun component3(): String = contacto

    operator fun component4(): String = direccion

    operator fun component5(): Comuna = comuna

    companion object {
        const val MAXIMO_PREFERENCIAS = 200
    }
}
