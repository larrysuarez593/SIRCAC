package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta
import com.larrysuarez.sirca.actividades.ui.ActivityReport

@Composable
internal fun ActivityReportSection(
    year: String,
    group: String,
    report: ActivityReport,
    onYearChange: (String) -> Unit,
    onGroupChange: (String) -> Unit,
    onExport: (List<ResumenActividad>) -> Unit
) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Reporte de actividades", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            ActivityReportFilters(year, group, onYearChange, onGroupChange)
            Text("Cargos, recibido, pendientes, gastos y resultado neto por actividad.")
            Text("Recibido L ${report.recibido} · Gastos L ${report.gastos}")
            Text("Pendiente L ${report.pendiente} · Neto L ${report.resultadoNeto}")
            OutlinedButton(
                onClick = { onExport(report.actividades) },
                enabled = report.actividades.isNotEmpty()
            ) { Text("Exportar CSV") }
        }
    }
}

@Composable
private fun ActivityReportFilters(
    year: String,
    group: String,
    onYearChange: (String) -> Unit,
    onGroupChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = year,
            onValueChange = onYearChange,
            modifier = Modifier.weight(1f),
            label = { Text("Año") },
            singleLine = true
        )
        OutlinedTextField(
            value = group,
            onValueChange = onGroupChange,
            modifier = Modifier.weight(1f),
            label = { Text("Grupo") },
            singleLine = true
        )
    }
}
