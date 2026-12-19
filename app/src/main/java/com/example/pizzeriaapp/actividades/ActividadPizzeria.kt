package com.example.pizzeriaapp.actividades

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.autenticacion.Rol
import com.example.pizzeriaapp.datos.autenticacion.Sesion
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.servicio.SeguimientoPedidosService
import com.example.pizzeriaapp.ui.componentes.EstructuraPantalla
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.navegacion.Navegador
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.BaseViewModel

/**
 * Base de las Activities de la app (semana 8, paso 1).
 *
 * Cada funcionalidad principal tiene su propia Activity que hereda de esta
 * clase. Aquí se resuelve lo común: tema, barra superior con el menú
 * (intents explícitos), mensajes y capa de carga.
 *
 * Cada Activity elige el ViewModel de su responsabilidad (semana 7):
 * [com.example.pizzeriaapp.viewmodel.MainViewModel],
 * [com.example.pizzeriaapp.viewmodel.RegistroViewModel] o
 * [com.example.pizzeriaapp.viewmodel.ConsultaViewModel].
 *
 * Transiciones (semana 6): al abrir o cerrar cualquier Activity, la nueva
 * pantalla aparece con un Fade In de 500 ms y la anterior se va con un
 * Fade Out de 300 ms (`res/anim/pantalla_entrar.xml` y `pantalla_salir.xml`).
 *
 * Sesión (semana 9): si nadie inició sesión, la sesión venció o el rol no
 * puede ver la pantalla, se vuelve al acceso ([AccesoActivity]). El menú
 * muestra quién está conectado y la opción "Cerrar sesión".
 */
abstract class ActividadPizzeria<VM : BaseViewModel> : ComponentActivity() {

    /** Pantalla que muestra esta Activity. */
    abstract val pantalla: Pantalla

    /** Título de la barra superior. */
    protected open val titulo: String
        get() = pantalla.titulo

    /** `true` si la barra superior muestra la flecha para volver. */
    protected open val muestraVolver: Boolean = true

    /** ViewModel de la pantalla (comparte el repositorio con las demás). */
    protected abstract val viewModel: VM

    /** Roles que pueden abrir esta pantalla (por defecto, solo el personal). */
    protected open val rolesPermitidos: Set<Rol> = setOf(Rol.ADMINISTRADOR, Rol.PERSONAL)

    /** `false` oculta el menú de pantallas del personal (portal del cliente). */
    protected open val muestraMenuPersonal: Boolean = true

    /** Sesión con la que se abrió esta pantalla. */
    protected var sesion: Sesion? = null
        private set

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        configurarTransiciones()

        if (!comprobarSesion()) return

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {

            PizzeriaAppTheme {

                val estado by viewModel.uiState.observeAsState(PizzeriaUiState())

                EstructuraPantalla(
                    pantalla = pantalla,
                    estado = estado,
                    onNavegar = ::navegar,
                    onLimpiarMensajes = viewModel::limpiarMensajes,
                    onVolver = if (muestraVolver) {
                        { volver() }
                    } else {
                        null
                    },
                    titulo = titulo,
                    usuario = sesion?.nombre,
                    onCerrarSesion = ::cerrarSesion,
                    mostrarMenu = muestraMenuPersonal
                ) {
                    Contenido(estado)
                }
            }
        }
    }

    override fun onStart() {

        super.onStart()

        // La sesión puede vencer mientras la app está en segundo plano.
        if (!comprobarSesion()) return

        // Con la app en primer plano se puede iniciar el servicio: si hay
        // pedidos en camino (por ejemplo, tras reiniciar el teléfono),
        // se retoma su seguimiento.
        SeguimientoPedidosService.iniciarSiHayEntregas(this)
    }

    /**
     * Desde Android 14 la transición se declara una vez por Activity, tanto
     * al abrirla como al cerrarla.
     */
    private fun configurarTransiciones() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                R.anim.pantalla_entrar,
                R.anim.pantalla_salir
            )

            overrideActivityTransition(
                OVERRIDE_TRANSITION_CLOSE,
                R.anim.pantalla_entrar,
                R.anim.pantalla_salir
            )
        }
    }

    /** En Android 13 o anterior la transición se aplica después de cada cambio. */
    @Suppress("DEPRECATION")
    private fun aplicarTransicionAntigua() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overridePendingTransition(R.anim.pantalla_entrar, R.anim.pantalla_salir)
        }
    }

    override fun startActivity(intent: Intent, options: Bundle?) {

        super.startActivity(intent, options)

        aplicarTransicionAntigua()
    }

    override fun finish() {

        super.finish()

        aplicarTransicionAntigua()
    }

    /**
     * Revisa que haya una sesión vigente con un rol permitido. Si no, abre
     * el acceso, cierra esta pantalla y devuelve `false`.
     */
    private fun comprobarSesion(): Boolean {

        val actual = ContenedorPizzeria.sesionVigente()

        if (actual != null && actual.rol in rolesPermitidos) {
            sesion = actual
            return true
        }

        startActivity(AccesoActivity.intentLimpio(this))
        finish()

        return false
    }

    /** Cierra la sesión y vuelve al acceso, cerrando todas las pantallas. */
    protected fun cerrarSesion() {

        ContenedorPizzeria.cerrarSesion()

        startActivity(AccesoActivity.intentLimpio(this))
        finish()
    }

    /** Acción de la flecha "volver": por defecto cierra la Activity. */
    protected open fun volver() {
        finish()
    }

    /** Abre otra pantalla con un intent explícito. */
    protected fun navegar(destino: Pantalla) {
        Navegador.navegar(this, pantalla, destino)
    }

    /** Contenido propio de cada Activity. */
    @Composable
    protected abstract fun BoxScope.Contenido(estado: PizzeriaUiState)
}
