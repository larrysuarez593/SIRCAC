package com.larrysuarez.sirca.ui.dashboard.activities.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.ui.dashboard.activities.components.etiqueta
import java.text.DateFormat
import java.util.Date

@Composable
internal fun ActivityHistoryItem(resumen: ResumenActividad, onSelect: () -> Unit) {
    val actividad = resumen.actividad
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(actividad.nombre, style = MaterialTheme.typography.titleSmall)
            Text("${actividad.tipo.etiqueta()} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(actividad.fechaMillis))}")
            ActivityGroupLabel(actividad)
            Text(if (actividad.estado == ActividadCaja.Estado.ABIERTA) "Abierta" else "Cerrada")
            if (actividad.descripcion.isNotBlank()) Text(actividad.descripcion)
            Text("Cobrado L ${resumen.totalCargos} · recibido L ${resumen.totalRecibido}")
            if (resumen.totalCompensado != "0.00") {
                Text("Compensado reparto L ${resumen.totalCompensado}")
            }
            Text("Pendiente L ${resumen.pendiente} · gastos L ${resumen.totalGastos}")
            Text("Resultado neto L ${resumen.resultadoNeto}")
            OutlinedButton(onClick = onSelect) { Text("Ver detalle y saldos") }
        }
    }
}

@Composable
private fun ActivityGroupLabel(actividad: ActividadCaja) {
    if (actividad.grupoResponsable.isBlank()) return
    val asignacion = if (actividad.asignacionGrupo == ActividadCaja.AsignacionGrupo.ROTACION) "Rotación" else "Manual"
    Text("Grupo: ${actividad.grupoResponsable} · $asignacion")
}
