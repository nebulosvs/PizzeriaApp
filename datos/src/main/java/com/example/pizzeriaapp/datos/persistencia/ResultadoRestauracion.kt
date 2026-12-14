package com.example.pizzeriaapp.datos.persistencia

/**
 * Lo que ocurrió al restaurar el repositorio desde el almacén.
 *
 * Nada se descarta en silencio: los registros ilegibles y los eventos que
 * ya no se pudieron aplicar quedan aquí para que la app avise al usuario.
 * Los registros siguen guardados en el almacén (no se borran).
 */
data class ResultadoRestauracion(
    val aplicados: Int,
    val ilegibles: List<RegistroIlegible> = emptyList(),
    val rechazados: List<String> = emptyList()
) {

    /** `true` si se recuperó todo lo guardado. */
    val completa: Boolean
        get() = ilegibles.isEmpty() && rechazados.isEmpty()

    /** Aviso para mostrar al usuario, o `null` si todo se recuperó. */
    fun aviso(): String? {

        if (completa) return null

        val problemas = ilegibles.size + rechazados.size

        return "No se pudieron recuperar $problemas de " +
                "${aplicados + problemas} cambios guardados. " +
                "Revisa los pedidos y el inventario."
    }
}

/**
 * No se pudo guardar un cambio. El repositorio ya lo deshizo, así que los
 * datos en memoria siguen iguales a los guardados.
 */
class ErrorPersistencia(
    causa: Throwable
) : IllegalStateException(
    "No se pudo guardar el cambio, así que no se aplicó. Intenta de nuevo.",
    causa
)
