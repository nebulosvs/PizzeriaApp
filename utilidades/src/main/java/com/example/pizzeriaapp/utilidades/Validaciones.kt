package com.example.pizzeriaapp.utilidades

import java.util.Locale

object Validaciones {

    const val CANTIDAD_MINIMA = 1
    const val CANTIDAD_MAXIMA = 100

    private val regexCorreo = Regex(
        """^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$"""
    )

    private val regexTelefonoInternacional = Regex(
        """^\+\d{2} \(\d{3}\) \d{3}-\d{4}$"""
    )

    private val regexTelefonoChileno = Regex(
        """^\+56 \(9\d{2}\) \d{3}-\d{3}$"""
    )

    fun normalizarTexto(texto: String): String {
        return texto.trim()
            .replace(Regex("""\s+"""), " ")
    }

    fun normalizarIdentidad(texto: String): String {
        return normalizarTexto(texto)
            .lowercase(Locale.ROOT)
    }

    fun validarTexto(texto: String): Boolean {
        return texto.isNotBlank()
    }

    fun normalizarCorreo(correo: String): String {
        return correo.trim().lowercase(Locale.ROOT)
    }

    fun validarCorreo(correo: String): Boolean {
        return regexCorreo.matches(
            normalizarCorreo(correo)
        )
    }

    fun validarCantidad(cantidad: Int): Boolean {
        return cantidad in CANTIDAD_MINIMA..CANTIDAD_MAXIMA
    }

    fun validarPrecio(precio: Double): Boolean {
        return precio.isFinite() && precio > 0
    }

    fun validarId(id: Int): Boolean {
        return id > 0
    }

    fun normalizarTelefono(telefono: String): String {

        require(
            telefono.trim().matches(
                Regex("""^\+?[\d\s()-]+$""")
            )
        ) {
            "El teléfono contiene caracteres no permitidos."
        }

        val digitos = telefono.filter { it in '0'..'9' }

        val numeroChileno = when {
            digitos.length == 9 &&
                    digitos.startsWith("9") -> digitos

            digitos.length == 11 &&
                    digitos.startsWith("569") -> digitos.substring(2)

            else -> null
        }

        if (numeroChileno != null) {
            return "+56 (${numeroChileno.substring(0, 3)}) " +
                    "${numeroChileno.substring(3, 6)}-" +
                    numeroChileno.substring(6, 9)
        }

        require(digitos.length == 12) {
            "Ingresa un móvil chileno válido o un número internacional de 12 dígitos."
        }

        return "+${digitos.substring(0, 2)} " +
                "(${digitos.substring(2, 5)}) " +
                "${digitos.substring(5, 8)}-" +
                digitos.substring(8, 12)
    }

    fun validarTelefonoNormalizado(telefono: String): Boolean {
        return regexTelefonoInternacional.matches(telefono) ||
                regexTelefonoChileno.matches(telefono)
    }

    fun validarTelefono(telefono: String): Boolean {
        return try {
            validarTelefonoNormalizado(
                normalizarTelefono(telefono)
            )
        } catch (e: IllegalArgumentException) {
            false
        }
    }
}
