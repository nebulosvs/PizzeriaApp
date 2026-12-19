package com.example.pizzeriaapp.datos.autenticacion

/** Perfil con el que se inicia sesión (semana 9). */
enum class Rol(val nombre: String) {

    /** Dueño o encargado: puede hacer todo. */
    ADMINISTRADOR("Administrador"),

    /** Personal de cocina y caja: gestiona pedidos, clientes y repartos. */
    PERSONAL("Personal"),

    /** Cliente: solo ve sus pedidos, su historial y las promociones. */
    CLIENTE("Cliente");

    /** `true` para los roles del personal de la pizzería. */
    val esPersonal: Boolean
        get() = this != CLIENTE

    override fun toString(): String = nombre
}

/**
 * Cuenta para iniciar sesión.
 *
 * La contraseña nunca se guarda: solo su [hashClave] (PBKDF2 con una sal
 * aleatoria, ver [HashClaves]).
 *
 * @property correo identificador de la cuenta, en minúsculas.
 * @property intentosFallidos inicios de sesión fallidos seguidos.
 * @property bloqueadaHastaMs instante hasta el que la cuenta está bloqueada
 * por demasiados intentos, o 0 si no lo está.
 * @property hashCodigo código de recuperación pendiente (también en hash).
 */
data class CuentaUsuario(
    val correo: String,
    val nombre: String,
    val rol: Rol,
    val hashClave: String?,
    val activa: Boolean = true,
    val intentosFallidos: Int = 0,
    val bloqueadaHastaMs: Long = 0L,
    val hashCodigo: String? = null,
    val codigoExpiraMs: Long = 0L,
    val intentosCodigo: Int = 0
) {

    /** `true` si la cuenta ya tiene contraseña (un cliente nuevo aún no). */
    val tieneClave: Boolean
        get() = hashClave != null

    /** Oculta los hash al imprimir la cuenta en el registro. */
    override fun toString(): String =
        "CuentaUsuario(correo=$correo, nombre=$nombre, rol=$rol, activa=$activa)"
}
