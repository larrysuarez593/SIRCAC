package com.larrysuarez.sirca.reportes.exportacion

import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja
import java.util.UUID

data class ReciboPago(
    val numero: String = UUID.randomUUID().toString().take(8).uppercase(),
    val caja: DatosCaja,
    val socio: String,
    val dniSocio: String,
    val prestamoId: String,
    val custodio: String,
    val fechaMillis: Long,
    val montoRecibido: Dinero,
    val aplicadoMora: Dinero,
    val aplicadoInteres: Dinero,
    val aplicadoCapital: Dinero,
    val saldoCapital: Dinero
)
