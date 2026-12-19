package com.example.pizzeriaapp.datos.autenticacion

/**
 * Dónde se guardan las cuentas. En la app es una tabla SQLite; en las
 * pruebas, [AlmacenCuentasEnMemoria].
 */
interface AlmacenCuentas {

    fun buscar(correo: String): CuentaUsuario?

    /** Crea o reemplaza la cuenta con el mismo correo. */
    fun guardar(cuenta: CuentaUsuario)

    fun todas(): List<CuentaUsuario>
}

/** Implementación en memoria, para pruebas. */
class AlmacenCuentasEnMemoria : AlmacenCuentas {

    private val cuentas = linkedMapOf<String, CuentaUsuario>()

    @Synchronized
    override fun buscar(correo: String): CuentaUsuario? = cuentas[correo]

    @Synchronized
    override fun guardar(cuenta: CuentaUsuario) {
        cuentas[cuenta.correo] = cuenta
    }

    @Synchronized
    override fun todas(): List<CuentaUsuario> = cuentas.values.toList()
}
