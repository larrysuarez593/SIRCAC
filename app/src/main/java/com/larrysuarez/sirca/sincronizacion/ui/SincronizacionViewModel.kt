package com.larrysuarez.sirca.sincronizacion.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SincronizacionViewModel(
    private val tieneToken: () -> Boolean,
    private val encolarSincronizacion: () -> Unit
) : ViewModel() {

    var estado by mutableStateOf<EstadoSincronizacion>(EstadoSincronizacion.Comprobando)
        private set

    private var consultaVinculacionJob: Job? = null

    fun comprobarVinculacion() {
        consultaVinculacionJob?.cancel()
        estado = EstadoSincronizacion.Comprobando
        consultaVinculacionJob = viewModelScope.launch {
            val vinculado = withContext(Dispatchers.IO) { tieneToken() }
            estado = resolverEstadoSincronizacion(vinculado)
        }
    }

    fun solicitarSincronizacion() {
        if (estado !is EstadoSincronizacion.Vinculado) return
        encolarSincronizacion()
        estado = marcarSincronizacionSolicitada(estado)
    }

    companion object {
        fun factory(
            tieneToken: () -> Boolean,
            encolarSincronizacion: () -> Unit
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(SincronizacionViewModel::class.java)) {
                    "ViewModel no soportado: ${modelClass.name}"
                }
                return SincronizacionViewModel(tieneToken, encolarSincronizacion) as T
            }
        }
    }
}
