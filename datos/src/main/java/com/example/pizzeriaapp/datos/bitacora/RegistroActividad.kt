package com.example.pizzeriaapp.datos.bitacora

import com.example.pizzeriaapp.datos.persistencia.EventoPizzeria

/** Tipo de actividad registrada en la bitácora (semana 9). */
enum class CategoriaActividad(val nombre: String) {
    SESION("Sesión"),
    CLIENTE("Clientes"),
    PEDIDO("Pedidos"),
    ENTREGA("Entregas"),
    NOTIFICACION("Notificaciones"),
    ERROR("Errores");

    override fun toString(): String = nombre
}

/**
 * Una línea de la bitácora: qué pasó, cuándo, quién lo hizo y a qué
 * pedido o cliente se refiere.
 *
 * @property idPedido pedido relacionado, para armar su historial.
 * @property correoCliente cliente relacionado, para su historial.
 */
data class RegistroActividad(
    val id: Long = 0,
    val instanteMs: Long,
    val categoria: CategoriaActividad,
    val descripcion: String,
    val usuario: String = "",
    val idPedido: Int? = null,
    val correoCliente: String? = null
)

/** Criterios para consultar la bitácora; cada uno vacío o `null` no filtra. */
data class FiltroActividades(
    val texto: String = "",
    val categorias: Set<CategoriaActividad> = emptySet(),
    val idPedido: Int? = null,
    val correoCliente: String? = null,
    val desdeMs: Long? = null,
    val hastaMs: Long? = null
)

/**
 * Dónde se guarda la bitácora. En la app es la tabla SQLite `actividades`;
 * en las pruebas, [AlmacenActividadesEnMemoria].
 */
interface AlmacenActividades {

    /** Guarda el registro y devuelve su identificador. */
    fun agregar(registro: RegistroActividad): Long

    /** Todos los registros, del más nuevo al más antiguo. */
    fun todos(): List<RegistroActividad>
}

class AlmacenActividadesEnMemoria : AlmacenActividades {

    private val registros = mutableListOf<RegistroActividad>()

    private var siguienteId = 1L

    @Synchronized
    override fun agregar(registro: RegistroActividad): Long {

        val id = siguienteId++

        registros.add(registro.copy(id = id))

        return id
    }

    @Synchronized
    override fun todos(): List<RegistroActividad> =
        registros.sortedWith(compareByDescending<RegistroActividad> { it.instanteMs }.thenByDescending { it.id })
}

/** Funciones puras para describir eventos y filtrar la bitácora. */
object Bitacora {

    /**
     * Convierte un evento del repositorio en una línea de la bitácora.
     *
     * @param clienteDePedido busca el nombre y el correo del cliente de un
     * pedido, para que la descripción sea legible y la línea aparezca en el
     * historial del cliente.
     */
    fun describir(
        evento: EventoPizzeria,
        instanteMs: Long,
        usuario: String,
        idPedidoRegistrado: Int? = null,
        estadoRegistrado: String? = null,
        clienteDePedido: (Int) -> Pair<String, String>? = { null }
    ): RegistroActividad {

        fun pedido(id: Int) =
            clienteDePedido(id)?.let { "pedido #$id de ${it.first}" } ?: "pedido #$id"

        val (categoria, descripcion, idPedido, correo) = when (evento) {

            is EventoPizzeria.ClienteRegistrado -> Cuadrupla(
                CategoriaActividad.CLIENTE, "Cliente registrado: ${evento.nombre}", null, evento.correo
            )

            is EventoPizzeria.ClienteActualizado -> Cuadrupla(
                CategoriaActividad.CLIENTE, "Datos actualizados del cliente ${evento.nombre}", null, evento.correo
            )

            is EventoPizzeria.ClienteEliminado -> Cuadrupla(
                CategoriaActividad.CLIENTE, "Cliente eliminado: ${evento.correo}", null, evento.correo
            )

            is EventoPizzeria.PedidoRegistrado -> {
                val numero = idPedidoRegistrado?.let { "#$it " } ?: ""
                val texto = if (estadoRegistrado == "Rechazado") {
                    "Pedido ${numero}rechazado por falta de ingredientes"
                } else {
                    "Pedido ${numero}registrado (${evento.productos.size} producto(s))"
                }
                Cuadrupla(CategoriaActividad.PEDIDO, texto, idPedidoRegistrado, evento.correoCliente)
            }

            is EventoPizzeria.PedidoListo -> Cuadrupla(
                CategoriaActividad.PEDIDO, "El ${pedido(evento.idPedido)} está listo", evento.idPedido, null
            )

            is EventoPizzeria.PedidoCancelado -> Cuadrupla(
                CategoriaActividad.PEDIDO, "Se canceló el ${pedido(evento.idPedido)}", evento.idPedido, null
            )

            is EventoPizzeria.PreferenciasActualizadas -> Cuadrupla(
                CategoriaActividad.PEDIDO,
                "Se cambiaron las preferencias de entrega del ${pedido(evento.idPedido)}",
                evento.idPedido,
                null
            )

            is EventoPizzeria.PedidoEliminado -> Cuadrupla(
                CategoriaActividad.PEDIDO, "Se eliminó el pedido #${evento.idPedido}", evento.idPedido, null
            )

            is EventoPizzeria.RepartidorAsignado -> Cuadrupla(
                CategoriaActividad.ENTREGA,
                "El ${pedido(evento.idPedido)} salió a reparto (${evento.zona})",
                evento.idPedido,
                null
            )

            is EventoPizzeria.EntregaFinalizada -> Cuadrupla(
                CategoriaActividad.ENTREGA, "Se entregó el ${pedido(evento.idPedido)}", evento.idPedido, null
            )
        }

        return RegistroActividad(
            instanteMs = instanteMs,
            categoria = categoria,
            descripcion = descripcion,
            usuario = usuario,
            idPedido = idPedido,
            correoCliente = correo ?: idPedido?.let { clienteDePedido(it)?.second }
        )
    }

    fun filtrar(
        registros: List<RegistroActividad>,
        filtro: FiltroActividades
    ): List<RegistroActividad> {

        val termino = filtro.texto.trim().lowercase()

        return registros.filter { registro ->
            (termino.isEmpty() ||
                    registro.descripcion.lowercase().contains(termino) ||
                    registro.usuario.lowercase().contains(termino)) &&
                    (filtro.categorias.isEmpty() || registro.categoria in filtro.categorias) &&
                    (filtro.idPedido == null || registro.idPedido == filtro.idPedido) &&
                    (filtro.correoCliente == null || registro.correoCliente == filtro.correoCliente) &&
                    (filtro.desdeMs == null || registro.instanteMs >= filtro.desdeMs) &&
                    (filtro.hastaMs == null || registro.instanteMs <= filtro.hastaMs)
        }
    }

    /** Historial de un pedido, del más antiguo al más nuevo (línea de tiempo). */
    fun historialDePedido(registros: List<RegistroActividad>, idPedido: Int): List<RegistroActividad> =
        registros.filter { it.idPedido == idPedido }
            .sortedWith(compareBy<RegistroActividad> { it.instanteMs }.thenBy { it.id })

    private data class Cuadrupla(
        val categoria: CategoriaActividad,
        val descripcion: String,
        val idPedido: Int?,
        val correo: String?
    )
}
