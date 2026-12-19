package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.bitacora.AlmacenActividades
import com.example.pizzeriaapp.datos.bitacora.RegistroActividad
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del historial de actividades (semana 9) y del portal del
 * cliente: además de los datos comunes carga la bitácora desde SQLite y la
 * vuelve a leer cada vez que algo cambia.
 */
class HistorialViewModel(
    repositorio: RepositorioPizzeria = ContenedorPizzeria.repositorio,
    cambios: Flow<Long> = ContenedorPizzeria.cambios,
    cargaAnimada: Boolean = ContenedorPizzeria.marcarCargaInicial(),
    private val almacen: AlmacenActividades = ContenedorPizzeria.actividades
) : BaseViewModel(repositorio, cambios, cargaAnimada) {

    private val _actividades = MutableStateFlow<List<RegistroActividad>>(emptyList())

    /** Registros de la bitácora, del más nuevo al más antiguo. */
    val actividades: StateFlow<List<RegistroActividad>> = _actividades.asStateFlow()

    private val _errorBitacora = MutableStateFlow<String?>(null)

    /** Mensaje si la bitácora no se pudo leer. */
    val errorBitacora: StateFlow<String?> = _errorBitacora.asStateFlow()

    init {
        viewModelScope.launch {
            cambios.collect { recargar() }
        }
    }

    private suspend fun recargar() {
        try {
            _actividades.value = withContext(Dispatchers.IO) { almacen.todos() }
            _errorBitacora.value = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorBitacora.value = "No se pudo leer el historial de actividades."
        }
    }
}
