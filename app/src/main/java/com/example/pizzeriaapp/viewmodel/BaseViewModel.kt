package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.ui.estado.DatosPizzeriaUi
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.estado.ResultadoOperacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Base común de los ViewModels de la app (semana 7).
 *
 * Reúne lo que todos necesitan y así no se repite en cada uno:
 * - el estado de la interfaz ([uiState], con LiveData);
 * - la carga inicial (animada solo la primera vez que se abre la app);
 * - la recarga cuando otro componente avisa en [cambios];
 * - [ejecutarOperacion], que corre una operación fuera del hilo principal
 *   y muestra el mensaje de éxito o de error.
 *
 * Cada ViewModel hijo agrega solo las acciones de su responsabilidad:
 * [MainViewModel] (inicio y resumen), [RegistroViewModel] (clientes,
 * pedidos y borradores) y [ConsultaViewModel] (consulta y actualización
 * de pedidos). Todos reciben el repositorio como la interfaz
 * [RepositorioPizzeria], no como una clase concreta.
 *
 * @param repositorio repositorio compartido.
 * @param cambios avisos de datos modificados fuera de este ViewModel.
 * @param cargaAnimada `true` para mostrar la carga por etapas.
 */
abstract class BaseViewModel(
    protected val repositorio: RepositorioPizzeria,
    private val cambios: Flow<Long>,
    cargaAnimada: Boolean
) : ViewModel() {

    private val _uiState = MutableLiveData(PizzeriaUiState())

    val uiState: LiveData<PizzeriaUiState>
        get() = _uiState

    init {

        // Se usa Dispatchers.Main (y no Main.immediate) para que la carga
        // empiece después de que el ViewModel hijo termine de construirse.
        viewModelScope.launch(Dispatchers.Main) {

            if (cargaAnimada) {
                cargarPorEtapas()
            } else {
                cargarRapido()
            }

            alTerminarCarga()
        }

        observarCambios()
    }

    /** Estado actual (nunca nulo). */
    protected fun estadoActual(): PizzeriaUiState {
        return _uiState.value ?: PizzeriaUiState()
    }

    /** Reemplaza el estado aplicando [cambio] al actual. */
    protected fun actualizarEstado(cambio: (PizzeriaUiState) -> PizzeriaUiState) {
        _uiState.value = cambio(estadoActual())
    }

    /** Muestra un mensaje de error sin cambiar nada más. */
    protected fun mostrarError(mensaje: String) {
        actualizarEstado { it.copy(mensajeExito = null, mensajeError = mensaje) }
    }

    /** Muestra un mensaje de éxito sin cambiar nada más. */
    protected fun mostrarExito(mensaje: String) {
        actualizarEstado { it.copy(mensajeExito = mensaje, mensajeError = null) }
    }

    /**
     * Permite a cada ViewModel agregar datos propios al estado cada vez que
     * se recarga (por ejemplo, los borradores).
     */
    protected open fun completarEstado(estado: PizzeriaUiState): PizzeriaUiState = estado

    /** Se llama una vez, cuando termina la carga inicial. */
    protected open fun alTerminarCarga() = Unit

    fun limpiarMensajes() {
        actualizarEstado { it.copy(mensajeExito = null, mensajeError = null) }
    }

    /**
     * Recarga los datos cuando otro componente (servicio, receptor u otra
     * Activity) los modifica. El primer valor se omite porque es el actual.
     */
    private fun observarCambios() {

        viewModelScope.launch(Dispatchers.Main) {

            cambios.drop(1).collect {

                if (!estadoActual().cargando) {

                    try {
                        actualizarDatos()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Se reintentará con el siguiente aviso.
                    }
                }
            }
        }
    }

    /** Carga sin pausas: se usa al abrir una Activity después de la primera. */
    private suspend fun cargarRapido() {

        try {

            actualizarDatos()

            actualizarEstado {
                it.copy(cargando = false, progreso = 1f, mensajeCarga = "")
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mostrarFalloDeCarga(e)
        }
    }

    /** Carga en cuatro etapas con barra de progreso (al abrir la app). */
    private suspend fun cargarPorEtapas() {

        actualizarEstado {
            it.copy(
                cargando = true,
                progreso = 0f,
                mensajeCarga = "Cargando clientes...",
                mensajeError = null,
                mensajeExito = null
            )
        }

        try {

            val clientes = withContext(Dispatchers.IO) { repositorio.obtenerClientes() }

            delay(PAUSA_ETAPA_MS)

            actualizarEstado {
                it.copy(clientes = clientes, progreso = 0.25f, mensajeCarga = "Cargando catálogo...")
            }

            val productos = withContext(Dispatchers.IO) { repositorio.obtenerProductos() }

            delay(PAUSA_ETAPA_MS)

            actualizarEstado {
                it.copy(productos = productos, progreso = 0.50f, mensajeCarga = "Cargando pedidos...")
            }

            val pedidos = withContext(Dispatchers.IO) {
                repositorio.obtenerPedidos().map { copiarPedido(it) }
            }

            delay(PAUSA_ETAPA_MS)

            actualizarEstado {
                it.copy(pedidos = pedidos, progreso = 0.75f, mensajeCarga = "Actualizando resumen...")
            }

            actualizarDatos()

            delay(PAUSA_ETAPA_MS)

            actualizarEstado {
                it.copy(cargando = false, progreso = 1f, mensajeCarga = "")
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mostrarFalloDeCarga(e)
        }
    }

    private fun mostrarFalloDeCarga(e: Exception) {

        actualizarEstado {
            it.copy(
                cargando = false,
                mensajeCarga = "",
                mensajeError = e.message ?: "No fue posible cargar los datos."
            )
        }
    }

    /** Lee todos los datos del repositorio (fuera del hilo principal). */
    protected suspend fun actualizarDatos() {

        val datos = withContext(Dispatchers.IO) {

            val pedidos = repositorio.obtenerPedidos()

            val asignaciones = pedidos.mapNotNull { pedido ->
                pedido.idPedido?.let { id ->
                    repositorio.obtenerRepartidorAsignado(id)?.let { id to it.nombre }
                }
            }.toMap()

            DatosPizzeriaUi(
                clientes = repositorio.obtenerClientes(),
                productos = repositorio.obtenerProductos(),
                pedidos = pedidos.map { copiarPedido(it) },
                repartidores = repositorio.obtenerRepartidores().map { copiarRepartidor(it) },
                inventario = repositorio.obtenerInventario(),
                zonasReparto = repositorio.obtenerZonasDeReparto(),
                asignaciones = asignaciones,
                resumen = repositorio.obtenerResumen()
            )
        }

        actualizarEstado {
            completarEstado(
                it.copy(
                    clientes = datos.clientes,
                    productos = datos.productos,
                    pedidos = datos.pedidos,
                    repartidores = datos.repartidores,
                    inventario = datos.inventario,
                    zonasReparto = datos.zonasReparto,
                    asignaciones = datos.asignaciones,
                    resumen = datos.resumen
                )
            )
        }
    }

    /**
     * Ejecuta [operacion] fuera del hilo principal, recarga los datos y
     * muestra su resultado. Si la operación lanza una excepción (por
     * ejemplo, porque no se pudo guardar el cambio), se muestra su mensaje.
     */
    protected fun ejecutarOperacion(
        mensajeCarga: String,
        operacion: () -> ResultadoOperacion
    ) {

        if (estadoActual().cargando) return

        viewModelScope.launch {

            actualizarEstado {
                it.copy(
                    cargando = true,
                    progreso = 0f,
                    mensajeCarga = mensajeCarga,
                    mensajeError = null,
                    mensajeExito = null
                )
            }

            try {

                val resultado = withContext(Dispatchers.IO) { operacion() }

                actualizarEstado {
                    it.copy(progreso = 0.75f, mensajeCarga = "Actualizando información...")
                }

                actualizarDatos()

                actualizarEstado {
                    it.copy(
                        cargando = false,
                        progreso = 1f,
                        mensajeCarga = "",
                        mensajeExito = (resultado as? ResultadoOperacion.Exito)?.mensaje,
                        mensajeError = (resultado as? ResultadoOperacion.Error)?.mensaje
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                // Aunque falle, se recarga: así la pantalla muestra lo que
                // realmente quedó guardado.
                runCatching { actualizarDatos() }

                actualizarEstado {
                    it.copy(
                        cargando = false,
                        progreso = 0f,
                        mensajeCarga = "",
                        mensajeExito = null,
                        mensajeError = e.message ?: "Ocurrió un error inesperado."
                    )
                }
            }
        }
    }

    private fun copiarPedido(pedido: Pedido): Pedido {

        return Pedido(
            idPedido = pedido.idPedido,
            cliente = pedido.cliente,
            productos = pedido.productos.toList(),
            cantidades = pedido.cantidades.toList(),
            estado = pedido.estado,
            tasaImpuesto = pedido.tasaImpuesto,
            fechaPedido = pedido.fechaPedido,
            fechaInicioPromocion = pedido.fechaInicioPromocion,
            fechaFinPromocion = pedido.fechaFinPromocion,
            tamano = pedido.tamano,
            preferencias = pedido.preferencias
        )
    }

    private fun copiarRepartidor(repartidor: Repartidor): Repartidor {

        return Repartidor(
            nombre = repartidor.nombre,
            contacto = repartidor.contacto,
            zonaReparto = repartidor.zonaReparto,
            disponible = repartidor.disponible
        )
    }

    private companion object {
        const val PAUSA_ETAPA_MS = 400L
    }
}
