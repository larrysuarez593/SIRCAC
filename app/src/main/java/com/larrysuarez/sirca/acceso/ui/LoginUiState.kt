package com.larrysuarez.sirca.acceso.ui

import android.net.Uri

data class LoginUiState(
    val dni: String = "",
    val caja: String = "",
    val pin: String = "",
    val mostrarRestauracion: Boolean = false,
    val archivoRespaldo: Uri? = null,
    val contrasenaRespaldo: String = "",
    val errorRespaldo: String? = null
)
