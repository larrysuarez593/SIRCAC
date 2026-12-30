package com.larrysuarez.sirca.inicio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.comun.ui.componentes.TarjetaHeroMonto
import com.larrysuarez.sirca.comun.ui.componentes.TarjetaMetrica
import com.larrysuarez.sirca.comun.ui.componentes.formatoLempiras
import com.larrysuarez.sirca.caja.ui.componentes.MovimientoFila
import java.text.DateFormat
import java.util.Date

private class Acceso(val etiqueta: String, val icono: ImageVector, val onClick: () -> Unit)

internal fun LazyListScope.dashboardInicioItems(state: DashboardUiState, inicio: AccionesInicio) {
    item {
        TarjetaHeroMonto(
            titulo = "Liquidez de caja",
            monto = state.saldoCaja,
            cargando = state.saldoCaja == null && state.error == null,
            noDisponible = state.saldoCaja == null && state.error != null,
            oculto = inicio.saldoOculto,
            onAlternarOculto = inicio.onAlternarSaldo
        )
    }
    item { MetricasInicio(state, inicio.saldoOculto) }
    val accesos = accesosDe(state, inicio)
    if (accesos.isNotEmpty()) item { AccesosRapidos(accesos) }
    val recientes = state.movimientos.take(5)
    if (recientes.isNotEmpty()) {
        item { EncabezadoMovimientos { inicio.onIrADestino(DestinoPrincipal.CAJA) } }
        items(recientes, key = { "inicio-mov-${it.id}" }) { MovimientoFila(it) }
    }
}

private fun accesosDe(state: DashboardUiState, inicio: AccionesInicio): List<Acceso> = buildList {
    if (state.puedeSolicitarPrestamo) add(Acceso("Solicitar", Icons.Filled.Add) {
        inicio.onIrASubpantalla(SubpantallaCreditos.SOLICITAR_CREDITO)
    })
    add(Acceso("Mis préstamos", Icons.AutoMirrored.Filled.List) {
        inicio.onIrASubpantalla(SubpantallaCreditos.MIS_PRESTAMOS)
    })
    if (state.puedeDesembolsarPrestamos) add(Acceso("Cobrar cuotas", Icons.Filled.DateRange) {
        inicio.onIrASubpantalla(SubpantallaCreditos.REGISTRAR_PAGOS)
    })
    if (state.puedeAprobarPrestamos) add(Acceso("Comité", Icons.Filled.CheckCircle) {
        inicio.onIrASubpantalla(SubpantallaCreditos.SOLICITUDES_COMITE)
    })
    if (state.puedeRegistrarAhorros) add(Acceso("Ahorros", Icons.Filled.Star) {
        inicio.onIrADestino(DestinoPrincipal.AHORROS)
    })
}.take(4)

@Composable
private fun MetricasInicio(state: DashboardUiState, oculto: Boolean) {
    val vencimiento = when {
        state.cargandoProximoVencimiento -> "…"
        state.errorProximoVencimiento -> "No disponible"
        state.proximoVencimiento == null -> "Sin cuotas pendientes"
        else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(state.proximoVencimiento))
    }
    val cartera = when {
        oculto -> "L ••••••"
        state.carteraActiva != null -> formatoLempiras(state.carteraActiva)
        state.error == null -> "…"
        else -> "No disponible"
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaMetrica("Cartera activa", cartera, Modifier.weight(1f))
        TarjetaMetrica("Próximo vencimiento", vencimiento, Modifier.weight(1f))
    }
}

@Composable
private fun AccesosRapidos(accesos: List<Acceso>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        accesos.forEach { acceso ->
            Column(
                modifier = Modifier.width(76.dp).clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = acceso.onClick).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier.size(52.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        acceso.icono, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    acceso.etiqueta, style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center, maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun EncabezadoMovimientos(onVerTodos: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Últimos movimientos", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        TextButton(onClick = onVerTodos) { Text("Ver todos") }
    }
}