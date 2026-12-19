package com.example.pizzeriaapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.autenticacion.ResultadoLogin
import com.example.pizzeriaapp.datos.autenticacion.ResultadoRestablecimiento
import com.example.pizzeriaapp.datos.autenticacion.ResultadoSolicitud
import com.example.pizzeriaapp.datos.autenticacion.Sesion
import com.example.pizzeriaapp.datos.bitacora.CategoriaActividad
import com.example.pizzeriaapp.notificaciones.Notificaciones
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Paso del flujo de acceso que se muestra. */
enum class EtapaAcceso {
    INICIAR_SESION,
    SOLICITAR_CODIGO,
    RESTABLECER_CLAVE
}

/** Estado de la pantalla de acceso. */
data class AccesoUiState(
    val etapa: EtapaAcceso = EtapaAcceso.INICIAR_SESION,
    val procesando: Boolean = false,
    val mensajeError: String? = null,
    val mensajeInfo: String? = null,
    val correoRecuperacion: String = "",
    /** Código a mostrar en un diálogo si no se pudo notificar (sin permiso). */
    val codigoEnPantalla: String? = null,
    /** Sesión recién abierta: la Activity navega y lo consume. */
    val sesionAbierta: Sesion? = null
)

/**
 * ViewModel del inicio de sesión y la recuperación de contraseña
 * (semana 9). Las contraseñas se verifican con PBKDF2, que tarda a
 * propósito, así que todo corre en [Dispatchers.IO].
 */
class AutenticacionViewModel(application: Application) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(AccesoUiState())

    val estado: StateFlow<AccesoUiState> = _estado.asStateFlow()

    private val servicio get() = ContenedorPizzeria.autenticacion

    fun iniciarSesion(correo: String, clave: String) {

        ejecutar { app ->

            when (val resultado = servicio.iniciarSesion(correo, clave)) {

                is ResultadoLogin.Exitoso -> {
                    ContenedorPizzeria.abrirSesion(app, resultado.sesion)
                    _estado.update { it.copy(sesionAbierta = resultado.sesion) }
                }

                is ResultadoLogin.Fallido -> {
                    ContenedorPizzeria.registrarActividad(
                        CategoriaActividad.SESION,
                        "Intento de inicio de sesión fallido"
                    )
                    _estado.update { it.copy(mensajeError = resultado.mensaje) }
                }

                is ResultadoLogin.Bloqueado -> {
                    ContenedorPizzeria.registrarActividad(
                        CategoriaActividad.SESION,
                        "Cuenta bloqueada temporalmente por intentos fallidos"
                    )
                    _estado.update {
                        it.copy(
                            mensajeError = "Demasiados intentos. Intenta de nuevo en " +
                                    "${resultado.minutosRestantes} minuto(s) o recupera tu contraseña."
                        )
                    }
                }
            }
        }
    }

    fun solicitarCodigo(correo: String) {

        ejecutar { app ->

            when (val resultado = servicio.solicitarRecuperacion(correo)) {

                is ResultadoSolicitud.Rechazada ->
                    _estado.update { it.copy(mensajeError = resultado.mensaje) }

                is ResultadoSolicitud.Aceptada -> {

                    val codigo = resultado.codigo

                    // Sin cuenta no se "envía" nada, pero el mensaje es el
                    // mismo para no revelar qué correos están registrados.
                    val notificado = codigo != null &&
                            Notificaciones.mostrarCodigoRecuperacion(
                                app, codigo, resultado.minutosValidez
                            )

                    if (codigo != null) {
                        ContenedorPizzeria.registrarActividad(
                            CategoriaActividad.SESION,
                            "Se pidió un código de recuperación"
                        )
                    }

                    _estado.update {
                        it.copy(
                            etapa = EtapaAcceso.RESTABLECER_CLAVE,
                            correoRecuperacion = correo.trim(),
                            codigoEnPantalla = codigo.takeIf { !notificado },
                            mensajeInfo = "Si el correo tiene una cuenta, enviamos un código " +
                                    "de 6 dígitos válido por ${resultado.minutosValidez} minutos."
                        )
                    }
                }
            }
        }
    }

    fun restablecerClave(codigo: String, nuevaClave: String, confirmacion: String) {

        val correo = _estado.value.correoRecuperacion

        ejecutar {

            when (val resultado = servicio.restablecerClave(correo, codigo, nuevaClave, confirmacion)) {

                ResultadoRestablecimiento.Exitoso -> {
                    ContenedorPizzeria.registrarActividad(
                        CategoriaActividad.SESION,
                        "Contraseña restablecida"
                    )
                    _estado.update {
                        it.copy(
                            etapa = EtapaAcceso.INICIAR_SESION,
                            codigoEnPantalla = null,
                            mensajeInfo = "Contraseña actualizada. Ya puedes iniciar sesión."
                        )
                    }
                }

                is ResultadoRestablecimiento.Fallido ->
                    _estado.update { it.copy(mensajeError = resultado.mensaje) }
            }
        }
    }

    fun irA(etapa: EtapaAcceso) {
        _estado.update {
            it.copy(etapa = etapa, mensajeError = null, mensajeInfo = null, codigoEnPantalla = null)
        }
    }

    fun limpiarMensajes() {
        _estado.update { it.copy(mensajeError = null, mensajeInfo = null) }
    }

    fun ocultarCodigo() {
        _estado.update { it.copy(codigoEnPantalla = null) }
    }

    fun sesionConsumida() {
        _estado.update { it.copy(sesionAbierta = null) }
    }

    /** Corre [accion] fuera del hilo principal y muestra cualquier error. */
    private fun ejecutar(accion: (Application) -> Unit) {

        if (_estado.value.procesando) return

        _estado.update { it.copy(procesando = true, mensajeError = null, mensajeInfo = null) }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { accion(getApplication()) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update {
                    it.copy(mensajeError = "No se pudo completar la operación. Intenta de nuevo.")
                }
                ContenedorPizzeria.registrarError(
                    getApplication(),
                    "Error en el acceso: ${e.javaClass.simpleName}"
                )
            } finally {
                _estado.update { it.copy(procesando = false) }
            }
        }
    }
}
