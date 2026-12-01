package com.example.pizzeriaapp.utilidades

import org.junit.Assert.*
import org.junit.Test

class ValidacionesTest {

    @Test
    fun correoValido() {
        assertTrue(
            Validaciones.validarCorreo("pedro@gmail.com")
        )
    }

    @Test
    fun correoInvalido() {
        assertFalse(
            Validaciones.validarCorreo("pedro@gmail")
        )
    }

    @Test
    fun normalizacionCorreo() {
        assertEquals(
            "pedro@gmail.com",
            Validaciones.normalizarCorreo(" PEDRO@gmail.com ")
        )
    }

    @Test
    fun cantidadesLimite() {
        assertFalse(Validaciones.validarCantidad(0))
        assertTrue(Validaciones.validarCantidad(1))
        assertTrue(Validaciones.validarCantidad(100))
        assertFalse(Validaciones.validarCantidad(101))
    }

    @Test
    fun normalizacionNombreProducto() {
        assertEquals(
            Validaciones.normalizarIdentidad("Pepperoni"),
            Validaciones.normalizarIdentidad(" pepperoni ")
        )
    }

    @Test
    fun normalizacionEspacios() {
        assertEquals(
            "cuatro quesos",
            Validaciones.normalizarIdentidad(" Cuatro   Quesos ")
        )
    }

    @Test
    fun telefonoChileno() {
        assertEquals(
            "+56 (912) 345-678",
            Validaciones.normalizarTelefono("912345678")
        )
    }

    @Test
    fun telefonoChilenoConPrefijo() {
        assertEquals(
            "+56 (912) 345-678",
            Validaciones.normalizarTelefono("+56912345678")
        )
    }

    @Test
    fun telefonoInternacional() {
        assertEquals(
            "+54 (911) 234-5678",
            Validaciones.normalizarTelefono("549112345678")
        )
    }

    @Test
    fun telefonoInvalido() {
        assertFalse(Validaciones.validarTelefono("123"))
        assertFalse(Validaciones.validarTelefono("abc912345678"))
    }

    @Test
    fun preciosValidosEInvalidos() {
        assertTrue(Validaciones.validarPrecio(10000.0))
        assertFalse(Validaciones.validarPrecio(0.0))
        assertFalse(Validaciones.validarPrecio(-1000.0))
        assertFalse(Validaciones.validarPrecio(Double.NaN))
        assertFalse(Validaciones.validarPrecio(Double.POSITIVE_INFINITY))
    }
}
