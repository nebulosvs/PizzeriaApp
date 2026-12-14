package com.example.pizzeriaapp.datos.persistencia

/**
 * Lugar donde se guardan los [EventoPizzeria] en el orden en que ocurrieron.
 *
 * En la aplicación Android la implementación usa SQLite
 * (`AlmacenEventosSqlite`); en las pruebas se usa [AlmacenEventosEnMemoria].
 */
interface AlmacenEventos {

    /**
     * Agrega [evento] al final del registro.
     *
     * Si no se puede guardar debe lanzar una excepción (nunca fallar en
     * silencio): el repositorio la usa para deshacer el cambio.
     */
    fun agregar(evento: EventoPizzeria)

    /**
     * Lee todos los registros, del más antiguo al más reciente. Los que no
     * se pueden interpretar se informan en [LecturaEventos.ilegibles] en vez
     * de descartarse sin aviso.
     */
    fun leer(): LecturaEventos

    /** Solo los eventos que se pudieron interpretar. */
    fun leerTodos(): List<EventoPizzeria> = leer().eventos

    /** Elimina todos los eventos guardados. */
    fun limpiar()
}

/** Registro guardado que no se pudo convertir en un [EventoPizzeria]. */
data class RegistroIlegible(
    val posicion: Long,
    val contenido: String,
    val motivo: String
)

/** Resultado de leer un [AlmacenEventos]. */
data class LecturaEventos(
    val eventos: List<EventoPizzeria>,
    val ilegibles: List<RegistroIlegible> = emptyList()
)

/**
 * Implementación en memoria de [AlmacenEventos], usada en pruebas unitarias.
 * Guarda el texto codificado, igual que SQLite, para probar también el formato.
 */
open class AlmacenEventosEnMemoria : AlmacenEventos {

    private val registros = mutableListOf<String>()

    @Synchronized
    override fun agregar(evento: EventoPizzeria) {
        registros.add(evento.codificar())
    }

    /** Agrega texto tal cual (para simular datos dañados en las pruebas). */
    @Synchronized
    fun agregarTexto(contenido: String) {
        registros.add(contenido)
    }

    @Synchronized
    override fun leer(): LecturaEventos {
        return interpretarRegistros(
            registros.mapIndexed { indice, texto -> (indice + 1L) to texto }
        )
    }

    @Synchronized
    override fun limpiar() {
        registros.clear()
    }
}

/**
 * Convierte filas `(posición, texto)` en eventos y separa las que no se
 * pueden interpretar. La usan el almacén en memoria y el de SQLite.
 */
fun interpretarRegistros(filas: List<Pair<Long, String>>): LecturaEventos {

    val eventos = mutableListOf<EventoPizzeria>()
    val ilegibles = mutableListOf<RegistroIlegible>()

    filas.forEach { (posicion, texto) ->

        try {
            eventos.add(EventoPizzeria.decodificar(texto))
        } catch (e: RuntimeException) {
            ilegibles.add(
                RegistroIlegible(
                    posicion = posicion,
                    contenido = texto,
                    motivo = e.message ?: e.javaClass.simpleName
                )
            )
        }
    }

    return LecturaEventos(eventos, ilegibles)
}

/**
 * Recibe un aviso cada vez que el repositorio cambia por una operación
 * exitosa. La aplicación lo usa para refrescar las pantallas, avisar al
 * Content Provider y poner en marcha el servicio de seguimiento.
 */
fun interface ObservadorRepositorio {

    /** Se llama después de aplicar y guardar [evento]. */
    fun alCambiar(evento: EventoPizzeria)
}
