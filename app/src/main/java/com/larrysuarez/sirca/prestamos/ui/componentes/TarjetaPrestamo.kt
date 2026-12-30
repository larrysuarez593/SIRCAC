package com.larrysuarez.sirca.prestamos.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo
import com.larrysuarez.sirca.comun.ui.componentes.EtiquetaEstado
import com.larrysuarez.sirca.comun.ui.componentes.FilaDato
import com.larrysuarez.sirca.comun.ui.componentes.TonoEstado
import com.larrysuarez.sirca.comun.ui.componentes.formatoLempiras
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
internal fun TarjetaPrestamo(prestamo: Prestamo) {
    val (texto, tono) = when (prestamo.estado) {
        EstadoPrestamo.SOLICITADO -> "En revisión" to TonoEstado.INFO
        EstadoPrestamo.APROBADO -> "Aprobado" to TonoEstado.INFO
        EstadoPrestamo.EN_PAPELEO -> "En papeleo" to TonoEstado.ADVERTENCIA
        EstadoPrestamo.DESEMBOLSADO -> "Desembolsado" to TonoEstado.EXITO
        EstadoPrestamo.RECHAZADO -> "Rechazado" to TonoEstado.ERROR
        EstadoPrestamo.CANCELADO -> "Pagado" to TonoEstado.NEUTRO
    }
    val conSaldo = prestamo.estado == EstadoPrestamo.DESEMBOLSADO ||
            prestamo.estado == EstadoPrestamo.CANCELADO
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Monto solicitado", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatoLempiras(prestamo.montoSolicitado),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                EtiquetaEstado(texto, tono)
            }
            if (conSaldo) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaDato("Saldo pendiente", formatoLempiras(prestamo.saldoPendiente))
                ProgresoCapital(prestamo)
            }
        }
    }
}

@Composable
private fun ProgresoCapital(prestamo: Prestamo) {
    val fraccion = if (prestamo.estado == EstadoPrestamo.CANCELADO) 1f else fraccionPagada(prestamo)
    FilaDato("Capital pagado", "${(fraccion * 100).toInt()}%")
    LinearProgressIndicator(
        progress = { fraccion },
        modifier = Modifier.fillMaxWidth().height(8.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round
    )
}

/** Solo presentación: porcentaje del capital ya pagado. */
private fun fraccionPagada(prestamo: Prestamo): Float {
    val base = prestamo.montoBase.toString().toBigDecimalOrNull() ?: return 0f
    val saldo = prestamo.saldoPendiente.toString().toBigDecimalOrNull() ?: return 0f
    if (base.signum() <= 0) return 0f
    val pagado = BigDecimal.ONE.subtract(saldo.divide(base, 4, RoundingMode.HALF_UP))
    return pagado.toFloat().coerceIn(0f, 1f)
}