package com.example.pizzeriaapp.datos.modelo

import org.junit.Assert.*
import org.junit.Test

class ClienteTest {

    private fun crearCliente(
        nombre: String = "Pedro González",
        contacto: String = "912345678",
        direccion: String = "Santiago Centro",
        correo: String = "pedro@gmail.com",
        comuna: Comuna = Comuna.SANTIAGO_CENTRO
    ): Cliente {
        return Cliente(
            nombre = nombre,
            contacto = contacto,
            direccion = direccion,
            correo = correo,
            comuna = comuna
        )
    }

    @Test
    fun normalizacionDatosCliente() {
        val cliente = crearCliente(
            nombre = " Pedro   González ",
            direccion = " Santiago   Centro ",
            correo = " PEDRO@gmail.com "
        )

        assertEquals("Pedro González", cliente.nombre)
        assertEquals("pedro@gmail.com", cliente.correo)
        assertEquals("+56 (912) 345-678", cliente.contacto)
        assertEquals("Santiago Centro", cliente.direccion)
    }

    @Test
    fun clientesConCorreoEquivalente() {
        val cliente1 = crearCliente()
        val cliente2 = crearCliente(
            correo = " PEDRO@GMAIL.COM "
        )

        assertEquals(cliente1, cliente2)
        assertEquals(cliente1.hashCode(), cliente2.hashCode())
    }

    @Test
    fun clientesConCorreosDiferentes() {
        val cliente1 = crearCliente()
        val cliente2 = crearCliente(
            correo = "otro@gmail.com"
        )

        assertNotEquals(cliente1, cliente2)
    }

    @Test
    fun detectarConflictoDeNombre() {
        val cliente1 = crearCliente()
        val cliente2 = crearCliente(nombre = "Juan González")

        assertEquals(cliente1, cliente2)
        assertTrue(cliente1.tieneDatosDiferentes(cliente2))
    }

    @Test
    fun detectarConflictoDeTelefono() {
        val cliente1 = crearCliente()
        val cliente2 = crearCliente(contacto = "987654321")

        assertTrue(cliente1.tieneDatosDiferentes(cliente2))
    }

    @Test
    fun detectarConflictoDeDireccion() {
        val cliente1 = crearCliente()
        val cliente2 = crearCliente(direccion = "Providencia")

        assertTrue(cliente1.tieneDatosDiferentes(cliente2))
    }

    @Test
    fun datosEquivalentesSinConflicto() {
        val cliente1 = crearCliente()

        val cliente2 = crearCliente(
            nombre = " PEDRO   GONZÁLEZ ",
            contacto = "+56912345678",
            direccion = " SANTIAGO CENTRO ",
            correo = " PEDRO@GMAIL.COM "
        )

        assertEquals(cliente1, cliente2)
        assertFalse(cliente1.tieneDatosDiferentes(cliente2))
    }

    @Test
    fun prevenirDuplicadosEnColeccion() {
        val cliente1 = crearCliente()
        val cliente2 = crearCliente(
            correo = "PEDRO@gmail.com"
        )

        val clientes = setOf(cliente1, cliente2)

        assertEquals(1, clientes.size)
    }

    @Test
    fun desestructuracionCliente() {
        val cliente = crearCliente()

        val (nombre, correo, contacto, direccion) = cliente

        assertEquals("Pedro González", nombre)
        assertEquals("pedro@gmail.com", correo)
        assertEquals("+56 (912) 345-678", contacto)
        assertEquals("Santiago Centro", direccion)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarCorreoInvalido() {
        crearCliente(correo = "pedro@gmail")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarNombreVacio() {
        crearCliente(nombre = "   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarTelefonoInvalido() {
        crearCliente(contacto = "123")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazarDireccionVacia() {
        crearCliente(direccion = "   ")
    }


    @Test
    fun clienteRegistraComunaCorrectamente() {

        val cliente = Cliente(
            nombre = "Pedro González",
            contacto = "912345678",
            direccion = "Av. Alameda 1234",
            correo = "pedro@gmail.com",
            comuna = Comuna.SANTIAGO_CENTRO
        )

        assertEquals(
            Comuna.SANTIAGO_CENTRO,
            cliente.comuna
        )
    }

    @Test
    fun clientesConMismoCorreoYDistintaComunaSonIguales() {

        val cliente1 = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.SANTIAGO_CENTRO
        )

        val cliente2 = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.PROVIDENCIA
        )

        assertEquals(cliente1, cliente2)

        assertEquals(
            cliente1.hashCode(),
            cliente2.hashCode()
        )
    }

    @Test
    fun distintaComunaGeneraConflictoDeDatos() {

        val cliente1 = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.SANTIAGO_CENTRO
        )

        val cliente2 = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.PROVIDENCIA
        )

        assertTrue(
            cliente1.tieneDatosDiferentes(cliente2)
        )
    }

    @Test
    fun mismaComunaNoGeneraConflictoDeDatos() {

        val cliente1 = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.SANTIAGO_CENTRO
        )

        val cliente2 = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.SANTIAGO_CENTRO
        )

        assertFalse(
            cliente1.tieneDatosDiferentes(cliente2)
        )
    }

    @Test
    fun informacionDelClienteIncluyeComuna() {

        val cliente = Cliente(
            "Ana Pérez",
            "987654321",
            "Av. Providencia 1500",
            "ana@gmail.com",
            Comuna.PROVIDENCIA
        )

        assertTrue(
            cliente.mostrarInformacion()
                .contains("Comuna: Providencia")
        )
    }

    @Test
    fun desestructuracionIncluyeComuna() {

        val cliente = Cliente(
            "Pedro González",
            "912345678",
            "Av. Alameda 1234",
            "pedro@gmail.com",
            Comuna.SANTIAGO_CENTRO
        )

        val (
            nombre,
            correo,
            contacto,
            direccion,
            comuna
        ) = cliente

        assertEquals("Pedro González", nombre)

        assertEquals("pedro@gmail.com", correo)

        assertEquals("+56 (912) 345-678", contacto)

        assertEquals("Av. Alameda 1234", direccion)

        assertEquals(Comuna.SANTIAGO_CENTRO, comuna)
    }

}
