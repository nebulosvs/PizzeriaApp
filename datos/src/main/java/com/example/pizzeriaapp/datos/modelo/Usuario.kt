package com.example.pizzeriaapp.datos.modelo

open class Usuario(
    open val nombre: String,
    open val contacto: String
) {

    open fun mostrarInformacion(): String {
        return "Nombre: $nombre\nTeléfono: $contacto"
    }
}