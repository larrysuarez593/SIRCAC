package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad

@Composable
internal fun ActivityRepartoSection(
    reparto: RepartoActividad?,
    nombresSocios: Map<String, String>,
    actividadCerrada: Boolean,
    hayCargos: Boolean,
    cargando: Boolean,
    onAplicarReparto: (Boolean) -> Unit
) {
    var acumularCentavos by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (reparto == null) {
            Text("Ajuste de centavos del reparto", style = MaterialTheme.typography.titleSmall)
            Text(
                if (acumularCentavos) "Modo elegido: acumular residuo para otro reparto."
                else "Modo elegido: dejar residuo como sobrante de esta actividad.",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!acumularCentavos) {
                    Button(onClick = { acumularCentavos = false }) { Text("Dejar sobrante") }
                    OutlinedButton(onClick = { acumularCentavos = true }) { Text("Acumular") }
                } else {
                    OutlinedButton(onClick = { acumularCentavos = false }) { Text("Dejar sobrante") }
                    Button(onClick = { acumularCentavos = true }) { Text("Acumular") }
                }
            }
            if (!actividadCerrada) {
                Text(
                    "Cierra la actividad antes de aplicar el reparto.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = { onAplicarReparto(acumularCentavos) },
                enabled = !cargando && actividadCerrada && hayCargos
            ) { Text("Aplicar reparto (solo presidente)") }
        } else {
            Text("Reparto aplicado", style = MaterialTheme.typography.titleSmall)
            val modo = if (reparto.isAcumularCentavos) "Acumular residuo" else "Sobrante de actividad"
            Text("Residuo: L ${reparto.residuo} · $modo · Compensado: L ${reparto.totalCompensado()}")
            reparto.desglose.forEach { item ->
                val nombre = nombresSocios[item.socioId] ?: "Socio"
                Text(
                    "$nombre (${item.unidades} u.): parte L ${item.participacion} · " +
                        "compensado L ${item.compensado} · recibe L ${item.porRecibir} · " +
                        "pendiente reparto L ${item.saldoPendiente}"
                )
            }
        }
    }
}
