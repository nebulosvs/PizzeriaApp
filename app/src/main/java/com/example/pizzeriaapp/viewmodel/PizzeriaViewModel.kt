package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.repositorio.PizzeriaRepository
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import java.time.LocalDate
import com.example.pizzeriaapp.ui.estado.BorradorPedidoUi
import com.example.pizzeriaapp.ui.estado.ResultadoOperacion
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.ui.estado.DatosPizzeriaUi

class PizzeriaViewModel : ViewModel() {

    private val repositorio = PizzeriaRepository()
    private var siguienteIdBorrador = 1

    private val _uiState =
        MutableLiveData(PizzeriaUiState())

    val uiState: LiveData<PizzeriaUiState>
        get() = _uiState

    init {
        cargarDatos()
    }

    private fun estadoActual(): PizzeriaUiState {
        return _uiState.value ?: PizzeriaUiState()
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
            fechaFinPromocion = pedido.fechaFinPromocion
        )
    }

    private fun copiarRepartidor(
        repartidor: Repartidor
    ): Repartidor {

        return Repartidor(
            nombre = repartidor.nombre,
            contacto = repartidor.contacto,
            zonaReparto = repartidor.zonaReparto,
            disponible = repartidor.disponible
        )
    }

    private suspend fun actualizarDatos() {

        val datos = withContext(Dispatchers.IO) {

            val pedidos = repositorio.obtenerPedidos()

            val asignaciones = pedidos.mapNotNull { pedido ->

                val id = pedido.idPedido

                if (id != null) {

                    repositorio.obtenerRepartidorAsignado(id)?.let {
                        id to it.nombre
                    }

                } else {
                    null
                }

            }.toMap()

            DatosPizzeriaUi(
                clientes = repositorio.obtenerClientes(),
                productos = repositorio.obtenerProductos(),
                pedidos = pedidos.map {
                    copiarPedido(it)
                },
                repartidores = repositorio.obtenerRepartidores().map {
                    copiarRepartidor(it)
                },
                inventario = repositorio.obtenerInventario(),
                zonasReparto = repositorio.obtenerZonasDeReparto(),
                asignaciones = asignaciones,
                resumen = repositorio.obtenerResumen()
            )
        }

        _uiState.value = estadoActual().copy(
            clientes = datos.clientes,
            productos = datos.productos,
            pedidos = datos.pedidos,
            repartidores = datos.repartidores,
            inventario = datos.inventario,
            zonasReparto = datos.zonasReparto,
            asignaciones = datos.asignaciones,
            resumen = datos.resumen
        )
    }



    private fun cargarDatos() {

        viewModelScope.launch {

            _uiState.value = estadoActual().copy(
                cargando = true,
                progreso = 0f,
                mensajeCarga = "Cargando clientes...",
                mensajeError = null,
                mensajeExito = null
            )

            try {

                val clientes = withContext(Dispatchers.IO) {
                    repositorio.obtenerClientes()
                }

                delay(400)

                _uiState.value = estadoActual().copy(
                    clientes = clientes,
                    progreso = 0.25f,
                    mensajeCarga = "Cargando catálogo..."
                )

                val productos = withContext(Dispatchers.IO) {
                    repositorio.obtenerProductos()
                }

                delay(400)

                _uiState.value = estadoActual().copy(
                    productos = productos,
                    progreso = 0.50f,
                    mensajeCarga = "Cargando pedidos..."
                )

                val pedidos = withContext(Dispatchers.IO) {
                    repositorio.obtenerPedidos().map {
                        copiarPedido(it)
                    }
                }

                delay(400)

                _uiState.value = estadoActual().copy(
                    pedidos = pedidos,
                    progreso = 0.75f,
                    mensajeCarga = "Actualizando resumen..."
                )

                actualizarDatos()

                delay(400)

                _uiState.value = estadoActual().copy(
                    cargando = false,
                    progreso = 1f,
                    mensajeCarga = ""
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                _uiState.value = estadoActual().copy(
                    cargando = false,
                    mensajeCarga = "",
                    mensajeError = e.message
                        ?: "No fue posible cargar los datos."
                )
            }
        }
    }



    private fun ejecutarOperacion(
        mensajeCarga: String,
        alCompletar: () -> Unit = {},
        operacion: () -> ResultadoOperacion
    ) {

        if (estadoActual().cargando) return

        viewModelScope.launch {

            _uiState.value = estadoActual().copy(
                cargando = true,
                progreso = 0f,
                mensajeCarga = mensajeCarga,
                mensajeError = null,
                mensajeExito = null
            )

            try {

                val resultado = withContext(Dispatchers.IO) {
                    operacion()
                }

                alCompletar()

                _uiState.value = estadoActual().copy(
                    progreso = 0.75f,
                    mensajeCarga = "Actualizando información..."
                )

                actualizarDatos()

                _uiState.value = estadoActual().copy(
                    cargando = false,
                    progreso = 1f,
                    mensajeCarga = "",
                    mensajeExito = when (resultado) {
                        is ResultadoOperacion.Exito -> resultado.mensaje
                        is ResultadoOperacion.Error -> null
                    },
                    mensajeError = when (resultado) {
                        is ResultadoOperacion.Exito -> null
                        is ResultadoOperacion.Error -> resultado.mensaje
                    }
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                _uiState.value = estadoActual().copy(
                    cargando = false,
                    progreso = 0f,
                    mensajeCarga = "",
                    mensajeExito = null,
                    mensajeError = e.message
                        ?: "Ocurrió un error inesperado."
                )
            }
        }
    }


    // Gestión de clientes

    fun registrarCliente(
        nombre: String,
        contacto: String,
        direccion: String,
        correo: String,
        comuna: Comuna
    ) {

        ejecutarOperacion("Registrando cliente...") {

            val cliente = Cliente(
                nombre = nombre,
                contacto = contacto,
                direccion = direccion,
                correo = correo,
                comuna = comuna
            )

            val existente = repositorio.buscarClientePorCorreo(
                cliente.correo
            )

            val registrado = repositorio.registrarCliente(cliente)

            if (existente != null) {

                ResultadoOperacion.Exito(
                    "El cliente ya se encuentra registrado."
                )

            } else {

                ResultadoOperacion.Exito(
                    "Cliente ${registrado.nombre} registrado correctamente."
                )
            }
        }
    }


    // Gestión de borradores


    fun guardarBorrador(
        correoCliente: String,
        productos: List<Producto>,
        cantidades: List<Int>
    ) {

        if (estadoActual().cargando) return

        try {

            val pedido = repositorio.crearPedido(
                correoCliente = correoCliente,
                productosSeleccionados = productos,
                cantidades = cantidades,
                fechaPedido = LocalDate.now(),
                fechaInicioPromocion =
                    ConfiguracionPromocional.fechaInicio,
                fechaFinPromocion =
                    ConfiguracionPromocional.fechaFin
            )

            val borrador = BorradorPedidoUi(
                idTemporal = siguienteIdBorrador++,
                pedido = pedido
            )

            _uiState.value = estadoActual().copy(
                borradores = estadoActual().borradores + borrador,
                mensajeExito = "Borrador guardado correctamente.",
                mensajeError = null
            )

        } catch (e: IllegalArgumentException) {

            _uiState.value = estadoActual().copy(
                mensajeExito = null,
                mensajeError = e.message
                    ?: "No fue posible guardar el borrador."
            )
        }
    }


    fun combinarBorradores(
        primerId: Int,
        segundoId: Int
    ) {

        if (estadoActual().cargando) return

        try {

            require(primerId != segundoId) {
                "Debes seleccionar dos borradores diferentes."
            }

            val borradores = estadoActual().borradores

            val primero = requireNotNull(
                borradores.find {
                    it.idTemporal == primerId
                }
            ) {
                "El primer borrador no existe."
            }

            val segundo = requireNotNull(
                borradores.find {
                    it.idTemporal == segundoId
                }
            ) {
                "El segundo borrador no existe."
            }

            val pedidoCombinado = repositorio.combinarPedidos(
                primero.pedido,
                segundo.pedido
            )

            val nuevoBorrador = BorradorPedidoUi(
                idTemporal = siguienteIdBorrador++,
                pedido = pedidoCombinado
            )

            val borradoresActualizados = borradores.filterNot {
                it.idTemporal == primerId ||
                        it.idTemporal == segundoId
            } + nuevoBorrador

            _uiState.value = estadoActual().copy(
                borradores = borradoresActualizados,
                mensajeExito = "Borradores combinados correctamente.",
                mensajeError = null
            )

        } catch (e: IllegalArgumentException) {

            _uiState.value = estadoActual().copy(
                mensajeExito = null,
                mensajeError = e.message
                    ?: "No fue posible combinar los borradores."
            )
        }
    }


    fun eliminarBorrador(idTemporal: Int) {

        if (estadoActual().cargando) return

        val borradores = estadoActual().borradores

        if (borradores.none { it.idTemporal == idTemporal }) {

            _uiState.value = estadoActual().copy(
                mensajeExito = null,
                mensajeError = "El borrador no existe."
            )

            return
        }

        _uiState.value = estadoActual().copy(
            borradores = borradores.filterNot {
                it.idTemporal == idTemporal
            },
            mensajeExito = "Borrador eliminado correctamente.",
            mensajeError = null
        )
    }


    fun registrarBorrador(idTemporal: Int) {

        if (estadoActual().cargando) return

        val borrador = estadoActual().borradores.find {
            it.idTemporal == idTemporal
        }

        if (borrador == null) {

            _uiState.value = estadoActual().copy(
                mensajeExito = null,
                mensajeError = "El borrador no existe."
            )

            return
        }

        ejecutarOperacion(
            mensajeCarga = "Registrando borrador...",
            alCompletar = {

                _uiState.value = estadoActual().copy(
                    borradores = estadoActual().borradores.filterNot {
                        it.idTemporal == idTemporal
                    }
                )
            }
        ) {
            val pedidoActualizado = repositorio.crearPedido(
                correoCliente = borrador.pedido.cliente.correo,
                productosSeleccionados = borrador.pedido.productos,
                cantidades = borrador.pedido.cantidades,
                fechaPedido = LocalDate.now(),
                fechaInicioPromocion =
                    ConfiguracionPromocional.fechaInicio,
                fechaFinPromocion =
                    ConfiguracionPromocional.fechaFin
            )

            val faltantes =
                repositorio.obtenerIngredientesFaltantes(
                    pedidoActualizado
                )

            val pedido = repositorio.registrarPedido(
                pedidoActualizado
            )

            if (pedido.estado == "Rechazado") {

                val detalle = faltantes.entries.joinToString(
                    separator = ", "
                ) {
                    "${it.key}: ${it.value}"
                }

                ResultadoOperacion.Error(
                    "Pedido #${pedido.idPedido} rechazado. " +
                            "Stock insuficiente. Faltantes: $detalle"
                )

            } else {

                ResultadoOperacion.Exito(
                    "Pedido #${pedido.idPedido} registrado correctamente."
                )
            }
        }
    }


    // Gestión de pedidos

    fun registrarPedido(
        correoCliente: String,
        productos: List<Producto>,
        cantidades: List<Int>
    ) {

        ejecutarOperacion("Registrando pedido...") {

            val borrador = repositorio.crearPedido(
                correoCliente = correoCliente,
                productosSeleccionados = productos,
                cantidades = cantidades,
                fechaPedido = LocalDate.now(),
                fechaInicioPromocion = ConfiguracionPromocional.fechaInicio,
                fechaFinPromocion = ConfiguracionPromocional.fechaFin
            )

            val faltantes =
                repositorio.obtenerIngredientesFaltantes(borrador)

            val pedido = repositorio.registrarPedido(borrador)

            if (pedido.estado == "Rechazado") {

                val detalle = faltantes.entries.joinToString(
                    separator = ", "
                ) {
                    "${it.key}: ${it.value}"
                }

                ResultadoOperacion.Error(
                    "Pedido #${pedido.idPedido} rechazado. " +
                            "Stock insuficiente. Faltantes: $detalle"
                )

            } else {

                ResultadoOperacion.Exito(
                    "Pedido #${pedido.idPedido} registrado correctamente."
                )
            }
        }
    }


    fun marcarPedidoListo(id: Int) {

        ejecutarOperacion("Actualizando pedido...") {

            repositorio.marcarPedidoListo(id)

            ResultadoOperacion.Exito(
                "Pedido #$id listo para su entrega."
            )
        }
    }

    fun cancelarPedido(id: Int) {

        ejecutarOperacion("Cancelando pedido...") {

            repositorio.cancelarPedido(id)

            ResultadoOperacion.Exito(
                "Pedido #$id cancelado. Inventario actualizado."
            )
        }
    }

    // Gestión de repartidores

    fun asignarRepartidor(idPedido: Int) {

        ejecutarOperacion("Buscando repartidor disponible...") {

            val pedido = requireNotNull(
                repositorio.buscarPedidoPorId(idPedido)
            ) {
                "El pedido no existe."
            }

            val comuna = pedido.cliente.comuna.nombre

            val repartidor = requireNotNull(
                repositorio.asignarRepartidor(idPedido)
            ) {
                "No hay repartidores disponibles en $comuna."
            }

            ResultadoOperacion.Exito(
                "Repartidor ${repartidor.nombre} asignado al pedido #$idPedido."
            )
        }
    }

    fun finalizarEntrega(idPedido: Int) {

        ejecutarOperacion("Finalizando entrega...") {

            repositorio.finalizarEntrega(idPedido)

            ResultadoOperacion.Exito(
                "Pedido #$idPedido entregado correctamente."
            )
        }
    }

    // Gestión de notificaciones

    fun limpiarMensajes() {

        _uiState.value = estadoActual().copy(
            mensajeExito = null,
            mensajeError = null
        )
    }
}

