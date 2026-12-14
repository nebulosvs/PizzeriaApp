package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.datos.borradores.GestorBorradores
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Comuna
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.ui.estado.PizzeriaUiState
import com.example.pizzeriaapp.ui.estado.ResultadoOperacion
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/**
 * ViewModel de registro: clientes, pedidos nuevos y borradores.
 *
 * Los borradores se guardan con [GestorBorradores], que los escribe en
 * SQLite antes de mostrarlos: si guardar falla, la lista no cambia.
 */
class RegistroViewModel(
    repositorio: RepositorioPizzeria = ContenedorPizzeria.repositorio,
    cambios: Flow<Long> = ContenedorPizzeria.cambios,
    cargaAnimada: Boolean = ContenedorPizzeria.marcarCargaInicial(),
    private val borradores: GestorBorradores = ContenedorPizzeria.borradores
) : BaseViewModel(repositorio, cambios, cargaAnimada) {

    init {
        actualizarEstado { completarEstado(it) }
    }

    override fun completarEstado(estado: PizzeriaUiState): PizzeriaUiState {
        return estado.copy(borradores = borradores.obtener())
    }

    // Clientes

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

            val existente = repositorio.buscarClientePorCorreo(cliente.correo)

            val registrado = repositorio.registrarCliente(cliente)

            if (existente != null) {
                ResultadoOperacion.Exito("El cliente ya se encuentra registrado.")
            } else {
                ResultadoOperacion.Exito("Cliente ${registrado.nombre} registrado correctamente.")
            }
        }
    }

    // Pedidos

    fun registrarPedido(
        correoCliente: String,
        productos: List<Producto>,
        cantidades: List<Int>
    ) {

        ejecutarOperacion("Registrando pedido...") {
            registrar(crearPedido(correoCliente, productos, cantidades))
        }
    }

    // Borradores

    fun guardarBorrador(
        correoCliente: String,
        productos: List<Producto>,
        cantidades: List<Int>
    ) {

        cambiarBorradores("No fue posible guardar el borrador.") {

            borradores.agregar(crearPedido(correoCliente, productos, cantidades))

            "Borrador guardado correctamente."
        }
    }

    fun combinarBorradores(primerId: Int, segundoId: Int) {

        cambiarBorradores("No fue posible combinar los borradores.") {

            borradores.combinar(primerId, segundoId)

            "Borradores combinados correctamente."
        }
    }

    fun eliminarBorrador(idTemporal: Int) {

        cambiarBorradores("No fue posible eliminar el borrador.") {

            borradores.quitar(idTemporal)

            "Borrador eliminado correctamente."
        }
    }

    /**
     * Registra un borrador como pedido. El borrador se quita primero; si el
     * registro falla, se devuelve a la lista para no perderlo.
     */
    fun registrarBorrador(idTemporal: Int) {

        if (estadoActual().cargando) return

        val borrador = borradores.buscar(idTemporal)

        if (borrador == null) {
            mostrarError("El borrador no existe.")
            return
        }

        ejecutarOperacion("Registrando borrador...") {

            borradores.quitar(idTemporal)

            try {

                // Se vuelve a crear con la fecha y la promoción de hoy.
                registrar(
                    crearPedido(
                        borrador.pedido.cliente.correo,
                        borrador.pedido.productos,
                        borrador.pedido.cantidades
                    )
                )

            } catch (e: RuntimeException) {
                borradores.devolver(borrador)
                throw e
            }
        }
    }

    /**
     * Aplica un cambio a los borradores y muestra el resultado. Los errores
     * de validación muestran su propio mensaje; los de almacenamiento, uno
     * general (la lista queda como estaba).
     */
    private fun cambiarBorradores(mensajeFallo: String, cambio: () -> String) {

        if (estadoActual().cargando) return

        try {

            val mensaje = cambio()

            actualizarEstado { completarEstado(it) }
            mostrarExito(mensaje)

        } catch (e: IllegalArgumentException) {
            mostrarError(e.message ?: mensajeFallo)
        } catch (e: RuntimeException) {
            mostrarError("$mensajeFallo No se pudo guardar el cambio. Intenta de nuevo.")
        }
    }

    private fun crearPedido(
        correoCliente: String,
        productos: List<Producto>,
        cantidades: List<Int>
    ): Pedido {

        return repositorio.crearPedido(
            correoCliente = correoCliente,
            productosSeleccionados = productos,
            cantidades = cantidades,
            fechaPedido = LocalDate.now(),
            fechaInicioPromocion = ConfiguracionPromocional.fechaInicio,
            fechaFinPromocion = ConfiguracionPromocional.fechaFin
        )
    }

    private fun registrar(borrador: Pedido): ResultadoOperacion {

        val faltantes = repositorio.obtenerIngredientesFaltantes(borrador)

        val pedido = repositorio.registrarPedido(borrador)

        if (pedido.estado != "Rechazado") {
            return ResultadoOperacion.Exito(
                "Pedido #${pedido.idPedido} registrado correctamente."
            )
        }

        val detalle = faltantes.entries.joinToString(separator = ", ") {
            "${it.key}: ${it.value}"
        }

        return ResultadoOperacion.Error(
            "Pedido #${pedido.idPedido} rechazado. Stock insuficiente. Faltantes: $detalle"
        )
    }
}
