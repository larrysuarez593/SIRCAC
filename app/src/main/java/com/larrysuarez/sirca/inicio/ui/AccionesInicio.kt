package com.larrysuarez.sirca.inicio.ui

internal data class AccionesInicio(
    val saldoOculto: Boolean,
    val onAlternarSaldo: () -> Unit,
    val onIrADestino: (DestinoPrincipal) -> Unit,
    val onIrASubpantalla: (SubpantallaCreditos) -> Unit
)