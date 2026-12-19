package com.example.pizzeriaapp.datos.autenticacion

import com.example.pizzeriaapp.utilidades.Validaciones
import java.security.SecureRandom

/** Sesión abierta después de un inicio de sesión correcto. */
data class Sesion(
    val correo: String,
    val nombre: String,
    val rol: Rol,
    val inicioMs: Long
)

/** Resultado de [ServicioAutenticacion.iniciarSesion]. */
sealed interface ResultadoLogin {

    data class Exitoso(val sesion: Sesion) : ResultadoLogin

    /**
     * Datos incorrectos. El mensaje es el mismo si el correo no existe o si
     * la contraseña está mal, para no revelar qué cuentas hay.
     */
    data class Fallido(val mensaje: String) : ResultadoLogin

    /** Demasiados intentos seguidos: hay que esperar. */
    data class Bloqueado(val minutosRestantes: Long) : ResultadoLogin
}

/** Resultado de [ServicioAutenticacion.solicitarRecuperacion]. */
sealed interface ResultadoSolicitud {

    /**
     * Solicitud aceptada. [codigo] es `null` cuando el correo no tiene
     * cuenta: la pantalla muestra el mismo mensaje en ambos casos y solo
     * "envía" el código si existe.
     */
    data class Aceptada(val codigo: String?, val minutosValidez: Long) : ResultadoSolicitud

    data class Rechazada(val mensaje: String) : ResultadoSolicitud
}

/** Resultado de [ServicioAutenticacion.restablecerClave]. */
sealed interface ResultadoRestablecimiento {

    data object Exitoso : ResultadoRestablecimiento

    data class Fallido(val mensaje: String) : ResultadoRestablecimiento
}

/**
 * Inicio de sesión del personal y de los clientes, y recuperación de
 * contraseña con un código de un solo uso (semana 9).
 *
 * Medidas de seguridad:
 * - Las contraseñas y los códigos se guardan solo como hash ([HashClaves]).
 * - Tras [MAXIMO_INTENTOS] fallos seguidos la cuenta se bloquea
 *   [MINUTOS_BLOQUEO] minutos.
 * - El código de recuperación tiene 6 dígitos aleatorios, dura
 *   [MINUTOS_VALIDEZ_CODIGO] minutos y admite [MAXIMO_INTENTOS_CODIGO]
 *   intentos.
 * - Las contraseñas nuevas deben cumplir [validarClave].
 *
 * No depende de Android: el reloj se recibe como parámetro para probarlo
 * con JUnit.
 */
class ServicioAutenticacion(
    private val almacen: AlmacenCuentas,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val iteraciones: Int = HashClaves.ITERACIONES
) {

    private val aleatorio = SecureRandom()

    // Inicio de sesión

    @Synchronized
    fun iniciarSesion(correo: String, clave: String): ResultadoLogin {

        val correoNormalizado = Validaciones.normalizarCorreo(correo)

        if (correoNormalizado.isEmpty() || clave.isEmpty()) {
            return ResultadoLogin.Fallido("Ingresa tu correo y tu contraseña.")
        }

        val ahora = reloj()

        val cuenta = almacen.buscar(correoNormalizado)

        if (cuenta == null || !cuenta.activa) {
            return ResultadoLogin.Fallido(MENSAJE_CREDENCIALES)
        }

        if (cuenta.bloqueadaHastaMs > ahora) {
            return ResultadoLogin.Bloqueado(minutosHasta(cuenta.bloqueadaHastaMs, ahora))
        }

        val hash = cuenta.hashClave

        if (hash == null || !HashClaves.verificar(clave, hash)) {
            return registrarFallo(cuenta, ahora)
        }

        almacen.guardar(cuenta.copy(intentosFallidos = 0, bloqueadaHastaMs = 0L))

        return ResultadoLogin.Exitoso(
            Sesion(cuenta.correo, cuenta.nombre, cuenta.rol, ahora)
        )
    }

    private fun registrarFallo(cuenta: CuentaUsuario, ahora: Long): ResultadoLogin {

        val intentos = cuenta.intentosFallidos + 1

        if (intentos >= MAXIMO_INTENTOS) {

            val hasta = ahora + MINUTOS_BLOQUEO * MINUTO_MS

            almacen.guardar(cuenta.copy(intentosFallidos = 0, bloqueadaHastaMs = hasta))

            return ResultadoLogin.Bloqueado(MINUTOS_BLOQUEO)
        }

        almacen.guardar(cuenta.copy(intentosFallidos = intentos))

        val restantes = MAXIMO_INTENTOS - intentos

        return ResultadoLogin.Fallido(
            "$MENSAJE_CREDENCIALES Te quedan $restantes intento(s) antes de un bloqueo temporal."
        )
    }

    // Recuperación de contraseña

    /**
     * Genera un código de recuperación para [correo]. También sirve para
     * que un cliente registrado cree su primera contraseña.
     */
    @Synchronized
    fun solicitarRecuperacion(correo: String): ResultadoSolicitud {

        val correoNormalizado = Validaciones.normalizarCorreo(correo)

        if (!Validaciones.validarCorreo(correoNormalizado)) {
            return ResultadoSolicitud.Rechazada("Ingresa un correo válido.")
        }

        val cuenta = almacen.buscar(correoNormalizado)

        if (cuenta == null || !cuenta.activa) {
            return ResultadoSolicitud.Aceptada(null, MINUTOS_VALIDEZ_CODIGO)
        }

        val codigo = (0 until DIGITOS_CODIGO)
            .joinToString("") { aleatorio.nextInt(10).toString() }

        almacen.guardar(
            cuenta.copy(
                hashCodigo = HashClaves.calcular(codigo, iteraciones),
                codigoExpiraMs = reloj() + MINUTOS_VALIDEZ_CODIGO * MINUTO_MS,
                intentosCodigo = 0
            )
        )

        return ResultadoSolicitud.Aceptada(codigo, MINUTOS_VALIDEZ_CODIGO)
    }

    /** Cambia la contraseña si el [codigo] es correcto y sigue vigente. */
    @Synchronized
    fun restablecerClave(
        correo: String,
        codigo: String,
        nuevaClave: String,
        confirmacion: String
    ): ResultadoRestablecimiento {

        val correoNormalizado = Validaciones.normalizarCorreo(correo)

        val cuenta = almacen.buscar(correoNormalizado)

        val hashCodigo = cuenta?.hashCodigo

        if (cuenta == null || hashCodigo == null) {
            return ResultadoRestablecimiento.Fallido(
                "No hay una solicitud de recuperación vigente. Pide un código nuevo."
            )
        }

        if (reloj() > cuenta.codigoExpiraMs) {

            almacen.guardar(cuenta.copy(hashCodigo = null, intentosCodigo = 0))

            return ResultadoRestablecimiento.Fallido("El código venció. Pide uno nuevo.")
        }

        if (!HashClaves.verificar(codigo.trim(), hashCodigo)) {

            val intentos = cuenta.intentosCodigo + 1

            if (intentos >= MAXIMO_INTENTOS_CODIGO) {

                almacen.guardar(cuenta.copy(hashCodigo = null, intentosCodigo = 0))

                return ResultadoRestablecimiento.Fallido(
                    "Código incorrecto demasiadas veces. Pide un código nuevo."
                )
            }

            almacen.guardar(cuenta.copy(intentosCodigo = intentos))

            return ResultadoRestablecimiento.Fallido(
                "El código no es correcto. Te quedan ${MAXIMO_INTENTOS_CODIGO - intentos} intento(s)."
            )
        }

        if (nuevaClave != confirmacion) {
            return ResultadoRestablecimiento.Fallido("Las contraseñas no coinciden.")
        }

        validarClave(nuevaClave)?.let { problema ->
            return ResultadoRestablecimiento.Fallido(problema)
        }

        almacen.guardar(
            cuenta.copy(
                hashClave = HashClaves.calcular(nuevaClave, iteraciones),
                hashCodigo = null,
                intentosCodigo = 0,
                intentosFallidos = 0,
                bloqueadaHastaMs = 0L
            )
        )

        return ResultadoRestablecimiento.Exitoso
    }

    // Administración de cuentas

    /** Crea o reemplaza una cuenta. [clave] `null` crea una cuenta sin contraseña. */
    @Synchronized
    fun crearCuenta(correo: String, nombre: String, rol: Rol, clave: String?) {

        val correoNormalizado = Validaciones.normalizarCorreo(correo)

        require(Validaciones.validarCorreo(correoNormalizado)) {
            "El correo de la cuenta no es válido."
        }

        if (clave != null) {
            validarClave(clave)?.let { throw IllegalArgumentException(it) }
        }

        almacen.guardar(
            CuentaUsuario(
                correo = correoNormalizado,
                nombre = Validaciones.normalizarTexto(nombre),
                rol = rol,
                hashClave = clave?.let { HashClaves.calcular(it, iteraciones) }
            )
        )
    }

    /**
     * Se asegura de que el cliente tenga una cuenta de rol [Rol.CLIENTE]
     * (sin contraseña hasta que la cree). Si ya existe, solo la reactiva y
     * actualiza el nombre. No toca cuentas del personal.
     */
    @Synchronized
    fun asegurarCuentaCliente(correo: String, nombre: String) {

        val correoNormalizado = Validaciones.normalizarCorreo(correo)

        val existente = almacen.buscar(correoNormalizado)

        when {
            existente == null -> almacen.guardar(
                CuentaUsuario(
                    correo = correoNormalizado,
                    nombre = Validaciones.normalizarTexto(nombre),
                    rol = Rol.CLIENTE,
                    hashClave = null
                )
            )

            existente.rol == Rol.CLIENTE -> almacen.guardar(
                existente.copy(nombre = Validaciones.normalizarTexto(nombre), activa = true)
            )
        }
    }

    /** Desactiva la cuenta de un cliente eliminado. */
    @Synchronized
    fun desactivarCuentaCliente(correo: String) {

        val cuenta = almacen.buscar(Validaciones.normalizarCorreo(correo)) ?: return

        if (cuenta.rol == Rol.CLIENTE) {
            almacen.guardar(cuenta.copy(activa = false))
        }
    }

    /** Crea las cuentas de demostración del personal si aún no existen. */
    @Synchronized
    fun sembrarCuentasDemo() {

        CUENTAS_DEMO.forEach { (correo, nombre, rol) ->
            if (almacen.buscar(correo) == null) {
                crearCuenta(correo, nombre, rol, CLAVE_DEMO)
            }
        }
    }

    private fun minutosHasta(limiteMs: Long, ahora: Long): Long =
        ((limiteMs - ahora) + MINUTO_MS - 1) / MINUTO_MS

    companion object {

        const val MAXIMO_INTENTOS = 5
        const val MINUTOS_BLOQUEO = 5L
        const val MINUTOS_VALIDEZ_CODIGO = 10L
        const val MAXIMO_INTENTOS_CODIGO = 3
        const val DIGITOS_CODIGO = 6
        const val LARGO_MINIMO_CLAVE = 8

        private const val MINUTO_MS = 60_000L

        const val MENSAJE_CREDENCIALES = "Correo o contraseña incorrectos."

        /**
         * Contraseña de las cuentas de demostración. Es ficticia y solo
         * sirve para la evaluación; se debe cambiar en un uso real.
         */
        const val CLAVE_DEMO = "Pizzeria2026"

        /** Cuentas ficticias del personal (dominio reservado .example). */
        val CUENTAS_DEMO = listOf(
            Triple("admin@pizzeria.example", "Administración", Rol.ADMINISTRADOR),
            Triple("cocina@pizzeria.example", "Cocina", Rol.PERSONAL)
        )

        /**
         * Revisa la política de contraseñas: al menos [LARGO_MINIMO_CLAVE]
         * caracteres, con letras y números, sin espacios.
         *
         * @return el problema encontrado, o `null` si la clave es válida.
         */
        fun validarClave(clave: String): String? {

            return when {
                clave.length < LARGO_MINIMO_CLAVE ->
                    "La contraseña debe tener al menos $LARGO_MINIMO_CLAVE caracteres."

                clave.any { it.isWhitespace() } ->
                    "La contraseña no puede tener espacios."

                clave.none { it.isLetter() } || clave.none { it.isDigit() } ->
                    "La contraseña debe combinar letras y números."

                else -> null
            }
        }
    }
}
