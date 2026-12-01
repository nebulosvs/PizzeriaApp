package com.example.pizzeriaapp.datos.modelo

import com.example.pizzeriaapp.utilidades.Validaciones

class Repartidor(
    nombre: String,
    contacto: String,
    zonaReparto: String,
    disponible: Boolean = true
) : Usuario(
    nombre = Validaciones.normalizarTexto(nombre),
    contacto = Validaciones.normalizarTelefono(contacto)
) {

    val zonaReparto: String =
        Validaciones.normalizarTexto(zonaReparto)

    var disponible: Boolean = disponible
        private set

    init {
        require(Validaciones.validarTexto(this.nombre)) {
            "El nombre del repartidor no puede estar vacío."
        }

        require(Validaciones.validarTexto(this.zonaReparto)) {
            "La zona de reparto no puede estar vacía."
        }
    }

    fun asignarEntrega() {
        require(disponible) {
            "El repartidor no está disponible."
        }

        disponible = false
    }

    fun finalizarEntrega() {
        disponible = true
    }

    override fun mostrarInformacion(): String {
        return """
            Nombre: $nombre
            Teléfono: $contacto
            Zona de reparto: $zonaReparto
            Disponibilidad: ${if (disponible) "Disponible" else "Ocupado"}
        """.trimIndent()
    }
}