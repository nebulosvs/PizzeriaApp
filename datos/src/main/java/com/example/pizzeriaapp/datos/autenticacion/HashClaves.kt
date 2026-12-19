package com.example.pizzeriaapp.datos.autenticacion

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash de contraseñas y códigos con PBKDF2-HMAC-SHA256.
 *
 * Formato guardado: `iteraciones:sal:hash`, con sal y hash en Base64.
 * Cada contraseña lleva su propia sal aleatoria, así dos cuentas con la
 * misma clave tienen hash distintos. La comparación se hace en tiempo
 * constante con [MessageDigest.isEqual].
 */
object HashClaves {

    private const val ALGORITMO = "PBKDF2WithHmacSHA256"
    private const val BYTES_SAL = 16
    private const val BITS_HASH = 256

    /** Iteraciones por defecto. Las pruebas pueden usar menos. */
    const val ITERACIONES = 60_000

    private val aleatorio = SecureRandom()

    fun calcular(texto: String, iteraciones: Int = ITERACIONES): String {

        val sal = ByteArray(BYTES_SAL).also { aleatorio.nextBytes(it) }

        val hash = derivar(texto, sal, iteraciones)

        val codificador = Base64.getEncoder()

        return "$iteraciones:${codificador.encodeToString(sal)}:${codificador.encodeToString(hash)}"
    }

    /** `true` si [texto] corresponde al [guardado]. Un formato inválido da `false`. */
    fun verificar(texto: String, guardado: String): Boolean {

        val partes = guardado.split(":")

        if (partes.size != 3) return false

        val iteraciones = partes[0].toIntOrNull() ?: return false

        return try {
            val decodificador = Base64.getDecoder()
            val sal = decodificador.decode(partes[1])
            val esperado = decodificador.decode(partes[2])
            MessageDigest.isEqual(esperado, derivar(texto, sal, iteraciones))
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private fun derivar(texto: String, sal: ByteArray, iteraciones: Int): ByteArray {

        val especificacion = PBEKeySpec(texto.toCharArray(), sal, iteraciones, BITS_HASH)

        return try {
            SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).encoded
        } finally {
            especificacion.clearPassword()
        }
    }
}
