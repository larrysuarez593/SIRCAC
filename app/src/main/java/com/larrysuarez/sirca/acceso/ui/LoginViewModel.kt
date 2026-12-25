package com.larrysuarez.sirca.acceso.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class LoginViewModel : ViewModel() {
    var uiState by mutableStateOf(LoginUiState())
        private set

    fun cambiarDni(valor: String) { uiState = uiState.copy(dni = valor) }
    fun cambiarCaja(valor: String) { uiState = uiState.copy(caja = valor) }
    fun inicializarUltimoAcceso(dni: String, caja: String) {
        if (uiState.dni.isBlank() && uiState.caja.isBlank() && (dni.isNotBlank() || caja.isNotBlank())) {
            uiState = uiState.copy(dni = dni, caja = caja)
        }
    }
    fun cambiarPin(valor: String) {
        if (valor.length <= 6 && valor.all(Char::isDigit)) uiState = uiState.copy(pin = valor)
    }

    fun ingresar(onIngresar: (String, String, CharArray) -> Unit) {
        if (!puedeIngresar()) return
        val actual = uiState
        uiState = actual.copy(pin = "")
        onIngresar(actual.dni.trim(), actual.caja.trim(), actual.pin.toCharArray())
    }

    fun puedeIngresar() = uiState.dni.isNotBlank() && uiState.caja.isNotBlank() && uiState.pin.length in 4..6
    fun seleccionarRespaldo(uri: Uri?) { if (uri != null) uiState = uiState.copy(archivoRespaldo = uri, mostrarRestauracion = true) }
    fun cambiarContrasenaRespaldo(valor: String) { uiState = uiState.copy(contrasenaRespaldo = valor) }
    fun cerrarRestauracion() { uiState = uiState.copy(mostrarRestauracion = false, archivoRespaldo = null, contrasenaRespaldo = "", errorRespaldo = null) }

    fun restaurar(onRestaurar: (Uri, CharArray) -> Unit) {
        val uri = uiState.archivoRespaldo ?: return
        if (uiState.contrasenaRespaldo.length < 12) return
        val password = uiState.contrasenaRespaldo.toCharArray()
        cerrarRestauracion()
        onRestaurar(uri, password)
    }
}
