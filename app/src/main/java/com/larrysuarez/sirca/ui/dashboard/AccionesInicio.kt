package com.larrysuarez.sirca.ui.dashboard

internal data class AccionesInicio(
    val saldoOculto: Boolean,
    val onAlternarSaldo: () -> Unit,
    val onIrADestino: (DestinoPrincipal) -> Unit,
    val onIrASubpantalla: (SubpantallaCreditos) -> Unit
)