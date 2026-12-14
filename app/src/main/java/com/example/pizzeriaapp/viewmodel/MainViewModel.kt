package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import kotlinx.coroutines.flow.Flow

/**
 * ViewModel del inicio y del resumen del día.
 *
 * Además de cargar el resumen, muestra una vez el aviso de persistencia si
 * al abrir la app no se pudo recuperar todo lo guardado.
 *
 * @param aviso aviso pendiente (o `null`).
 * @param descartarAviso se llama después de mostrarlo para no repetirlo.
 */
class MainViewModel(
    repositorio: RepositorioPizzeria = ContenedorPizzeria.repositorio,
    cambios: Flow<Long> = ContenedorPizzeria.cambios,
    cargaAnimada: Boolean = ContenedorPizzeria.marcarCargaInicial(),
    private val aviso: () -> String? = { ContenedorPizzeria.avisoPersistencia.value },
    private val descartarAviso: () -> Unit = ContenedorPizzeria::descartarAvisoPersistencia
) : BaseViewModel(repositorio, cambios, cargaAnimada) {

    override fun alTerminarCarga() {

        val mensaje = aviso() ?: return

        if (estadoActual().mensajeError == null) {
            mostrarError(mensaje)
            descartarAviso()
        }
    }
}
