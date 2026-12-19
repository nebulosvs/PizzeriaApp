package com.example.pizzeriaapp.datos.autenticacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class ServicioAutenticacionTest {

    private var ahora = 1_000_000L

    private val almacen = AlmacenCuentasEnMemoria()

    // Pocas iteraciones para que las pruebas sean rápidas.
    private val servicio = ServicioAutenticacion(almacen, { ahora }, iteraciones = 1_000)

    private val correo = "admin@pizzeria.example"
    private val clave = "Pizzeria2026"

    private fun conCuenta(): ServicioAutenticacion {
        servicio.crearCuenta(correo, "Administración", Rol.ADMINISTRADOR, clave)
        return servicio
    }

    private fun codigoDe(resultado: ResultadoSolicitud): String =
        requireNotNull((resultado as ResultadoSolicitud.Aceptada).codigo)

    @Test
    fun iniciaSesionConDatosCorrectos() {

        val resultado = conCuenta().iniciarSesion(" ADMIN@pizzeria.example ", clave)

        assertTrue(resultado is ResultadoLogin.Exitoso)
        assertEquals(Rol.ADMINISTRADOR, (resultado as ResultadoLogin.Exitoso).sesion.rol)
        assertEquals(correo, resultado.sesion.correo)
    }

    @Test
    fun claveIncorrectaYCorreoInexistenteDanElMismoMensajeBase() {

        conCuenta()

        val claveMala = servicio.iniciarSesion(correo, "otra12345") as ResultadoLogin.Fallido
        val sinCuenta = servicio.iniciarSesion("nadie@pizzeria.example", "otra12345") as ResultadoLogin.Fallido

        assertTrue(claveMala.mensaje.startsWith(ServicioAutenticacion.MENSAJE_CREDENCIALES))
        assertEquals(ServicioAutenticacion.MENSAJE_CREDENCIALES, sinCuenta.mensaje)
    }

    @Test
    fun camposVaciosPidenCompletarlos() {

        val resultado = servicio.iniciarSesion("", "")

        assertEquals("Ingresa tu correo y tu contraseña.", (resultado as ResultadoLogin.Fallido).mensaje)
    }

    @Test
    fun laClaveNoSeGuardaEnTextoPlano() {

        conCuenta()

        val guardada = requireNotNull(almacen.buscar(correo)?.hashClave)

        assertFalse(guardada.contains(clave))
        assertTrue(HashClaves.verificar(clave, guardada))
        assertFalse(HashClaves.verificar("pizzeria2026", guardada))
    }

    @Test
    fun dosCuentasConLaMismaClaveTienenHashDistintos() {

        assertNotEquals(HashClaves.calcular(clave, 1_000), HashClaves.calcular(clave, 1_000))
    }

    @Test
    fun hashConFormatoInvalidoNoVerifica() {

        assertFalse(HashClaves.verificar(clave, "no-es-un-hash"))
        assertFalse(HashClaves.verificar(clave, "abc:%%:%%"))
    }

    @Test
    fun bloqueaLaCuentaTrasCincoFallosYLaLiberaDespues() {

        conCuenta()

        repeat(ServicioAutenticacion.MAXIMO_INTENTOS - 1) {
            assertTrue(servicio.iniciarSesion(correo, "mala12345") is ResultadoLogin.Fallido)
        }

        assertTrue(servicio.iniciarSesion(correo, "mala12345") is ResultadoLogin.Bloqueado)

        // Aun con la clave correcta, sigue bloqueada.
        assertTrue(servicio.iniciarSesion(correo, clave) is ResultadoLogin.Bloqueado)

        ahora += ServicioAutenticacion.MINUTOS_BLOQUEO * 60_000L + 1

        assertTrue(servicio.iniciarSesion(correo, clave) is ResultadoLogin.Exitoso)
    }

    @Test
    fun avisaCuantosIntentosQuedan() {

        conCuenta()

        val resultado = servicio.iniciarSesion(correo, "mala12345") as ResultadoLogin.Fallido

        assertTrue(resultado.mensaje.contains("4 intento(s)"))
    }

    @Test
    fun cuentaDesactivadaNoPuedeEntrar() {

        servicio.crearCuenta("ana@correo.cl", "Ana", Rol.CLIENTE, "Clave2026")
        servicio.desactivarCuentaCliente("ana@correo.cl")

        assertTrue(servicio.iniciarSesion("ana@correo.cl", "Clave2026") is ResultadoLogin.Fallido)
    }

    @Test
    fun recuperaLaClaveConElCodigo() {

        conCuenta()

        val codigo = codigoDe(servicio.solicitarRecuperacion(correo))

        assertEquals(6, codigo.length)
        assertTrue(codigo.all { it.isDigit() })

        val resultado = servicio.restablecerClave(correo, codigo, "NuevaClave1", "NuevaClave1")

        assertEquals(ResultadoRestablecimiento.Exitoso, resultado)
        assertTrue(servicio.iniciarSesion(correo, "NuevaClave1") is ResultadoLogin.Exitoso)
        assertTrue(servicio.iniciarSesion(correo, clave) is ResultadoLogin.Fallido)
    }

    @Test
    fun elCodigoSoloSirveUnaVez() {

        conCuenta()

        val codigo = codigoDe(servicio.solicitarRecuperacion(correo))

        servicio.restablecerClave(correo, codigo, "NuevaClave1", "NuevaClave1")

        val segundo = servicio.restablecerClave(correo, codigo, "OtraClave22", "OtraClave22")

        assertTrue(segundo is ResultadoRestablecimiento.Fallido)
    }

    @Test
    fun elCodigoVence() {

        conCuenta()

        val codigo = codigoDe(servicio.solicitarRecuperacion(correo))

        ahora += ServicioAutenticacion.MINUTOS_VALIDEZ_CODIGO * 60_000L + 1

        val resultado = servicio.restablecerClave(correo, codigo, "NuevaClave1", "NuevaClave1")

        assertEquals("El código venció. Pide uno nuevo.", (resultado as ResultadoRestablecimiento.Fallido).mensaje)
    }

    @Test
    fun elCodigoSeInvalidaTrasTresIntentosFallidos() {

        conCuenta()

        val codigo = codigoDe(servicio.solicitarRecuperacion(correo))
        val incorrecto = if (codigo == "000000") "111111" else "000000"

        repeat(ServicioAutenticacion.MAXIMO_INTENTOS_CODIGO) {
            servicio.restablecerClave(correo, incorrecto, "NuevaClave1", "NuevaClave1")
        }

        val conElCorrecto = servicio.restablecerClave(correo, codigo, "NuevaClave1", "NuevaClave1")

        assertTrue(conElCorrecto is ResultadoRestablecimiento.Fallido)
        assertNull(almacen.buscar(correo)?.hashCodigo)
    }

    @Test
    fun recuperarRevisaLaPoliticaYLaConfirmacion() {

        conCuenta()

        val codigo = codigoDe(servicio.solicitarRecuperacion(correo))

        val distintas = servicio.restablecerClave(correo, codigo, "NuevaClave1", "NuevaClave2")
        val corta = servicio.restablecerClave(correo, codigo, "abc1", "abc1")

        assertEquals("Las contraseñas no coinciden.", (distintas as ResultadoRestablecimiento.Fallido).mensaje)
        assertTrue((corta as ResultadoRestablecimiento.Fallido).mensaje.contains("8 caracteres"))
    }

    @Test
    fun correoSinCuentaNoRecibeCodigoPeroLaRespuestaEsLaMisma() {

        val resultado = servicio.solicitarRecuperacion("nadie@pizzeria.example")

        assertTrue(resultado is ResultadoSolicitud.Aceptada)
        assertNull((resultado as ResultadoSolicitud.Aceptada).codigo)
    }

    @Test
    fun correoInvalidoSeRechaza() {

        assertTrue(servicio.solicitarRecuperacion("no-es-correo") is ResultadoSolicitud.Rechazada)
    }

    @Test
    fun recuperarDesbloqueaLaCuenta() {

        conCuenta()

        repeat(ServicioAutenticacion.MAXIMO_INTENTOS) { servicio.iniciarSesion(correo, "mala12345") }

        val codigo = codigoDe(servicio.solicitarRecuperacion(correo))
        servicio.restablecerClave(correo, codigo, "NuevaClave1", "NuevaClave1")

        assertTrue(servicio.iniciarSesion(correo, "NuevaClave1") is ResultadoLogin.Exitoso)
    }

    @Test
    fun clienteNuevoCreaSuPrimeraClave() {

        servicio.asegurarCuentaCliente("ana@correo.cl", "Ana Pérez")

        val cuenta = requireNotNull(almacen.buscar("ana@correo.cl"))
        assertFalse(cuenta.tieneClave)
        assertEquals(Rol.CLIENTE, cuenta.rol)

        // Sin clave no puede entrar.
        assertTrue(servicio.iniciarSesion("ana@correo.cl", "cualquiera1") is ResultadoLogin.Fallido)

        val codigo = codigoDe(servicio.solicitarRecuperacion("ana@correo.cl"))
        servicio.restablecerClave("ana@correo.cl", codigo, "Clave2026", "Clave2026")

        val sesion = servicio.iniciarSesion("ana@correo.cl", "Clave2026") as ResultadoLogin.Exitoso
        assertEquals(Rol.CLIENTE, sesion.sesion.rol)
    }

    @Test
    fun asegurarCuentaClienteNoCambiaElRolDelPersonal() {

        conCuenta()

        servicio.asegurarCuentaCliente(correo, "Otro nombre")

        assertEquals(Rol.ADMINISTRADOR, almacen.buscar(correo)?.rol)
    }

    @Test
    fun siembraLasCuentasDemoUnaSolaVez() {

        servicio.sembrarCuentasDemo()
        val hash = almacen.buscar("admin@pizzeria.example")?.hashClave

        servicio.sembrarCuentasDemo()

        assertEquals(2, almacen.todas().size)
        assertEquals(hash, almacen.buscar("admin@pizzeria.example")?.hashClave)
        assertTrue(servicio.iniciarSesion("cocina@pizzeria.example", ServicioAutenticacion.CLAVE_DEMO) is ResultadoLogin.Exitoso)
    }

    @Test
    fun politicaDeClaves() {

        assertNotNull(ServicioAutenticacion.validarClave("corta1"))
        assertNotNull(ServicioAutenticacion.validarClave("solamenteletras"))
        assertNotNull(ServicioAutenticacion.validarClave("12345678"))
        assertNotNull(ServicioAutenticacion.validarClave("con espacio 1"))
        assertNull(ServicioAutenticacion.validarClave("Pizzeria2026"))
    }

    @Test
    fun crearCuentaConClaveDebilFalla() {

        assertThrows(IllegalArgumentException::class.java) {
            servicio.crearCuenta(correo, "Admin", Rol.ADMINISTRADOR, "123")
        }
    }

    @Test
    fun toStringNoMuestraLosHash() {

        conCuenta()

        assertFalse(almacen.buscar(correo).toString().contains(":"))
    }
}
