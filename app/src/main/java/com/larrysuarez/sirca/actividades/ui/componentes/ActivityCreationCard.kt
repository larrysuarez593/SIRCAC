package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta

@Composable
fun ActivityCreationCard(
    name: String,
    description: String,
    defaultUnitPrice: String,
    group: String,
    type: ActividadCaja.Tipo,
    dateText: String,
    groups: List<GrupoTurno>,
    rotationEnabled: Boolean,
    suggestedGroup: GrupoTurno?,
    processing: Boolean,
    message: String?,
    hasError: Boolean,
    automaticAssignment: Boolean,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDefaultUnitPriceChange: (String) -> Unit,
    onGroupChange: (String) -> Unit,
    onTypeChange: (ActividadCaja.Tipo) -> Unit,
    onShowGroups: () -> Unit,
    onSelectDate: () -> Unit,
    onUseSuggestedGroup: () -> Unit,
    onCreate: (ActividadCaja.AsignacionGrupo) -> Unit
) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nueva actividad", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(name, onNameChange, label = { Text("Nombre") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = onShowGroups, enabled = groups.isNotEmpty()) {
                Text("Elegir grupo registrado")
            }
            ActivityTypeSelector(type, onTypeChange)
            OutlinedTextField(description, onDescriptionChange, label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(defaultUnitPrice, onDefaultUnitPriceChange,
                label = { Text("Precio predeterminado por unidad (L)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = onSelectDate) { Text("Fecha: $dateText") }
            OutlinedTextField(group, onGroupChange, label = { Text("Grupo responsable (manual)") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            SuggestedGroup(rotationEnabled, suggestedGroup, onUseSuggestedGroup)
            Button(onClick = { onCreate(assignment(automaticAssignment)) },
                enabled = !processing && name.isNotBlank()
                    && (defaultUnitPrice.toBigDecimalOrNull()?.signum() ?: 0) > 0) {
                if (processing) CircularProgressIndicator() else Text("Crear actividad")
            }
            ActivityCreationMessage(message, hasError)
        }
    }
}

private fun assignment(automatic: Boolean) = if (automatic) {
    ActividadCaja.AsignacionGrupo.ROTACION
} else {
    ActividadCaja.AsignacionGrupo.MANUAL
}

@Composable
private fun ActivityTypeSelector(type: ActividadCaja.Tipo, onChange: (ActividadCaja.Tipo) -> Unit) {
    Text("Tipo de actividad", style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ActividadCaja.Tipo.entries.forEach { option ->
            if (type == option) Button(onClick = { onChange(option) }) {
                Text(option.etiqueta())
            } else OutlinedButton(onClick = { onChange(option) }) {
                Text(option.etiqueta())
            }
        }
    }
}

@Composable
private fun SuggestedGroup(enabled: Boolean, group: GrupoTurno?, onUse: () -> Unit) {
    if (enabled) {
        Text(if (group == null) "Configura la rotación para asignar turnos automáticamente."
            else "Turno del mes: ${group.nombre}")
        if (group != null) OutlinedButton(onClick = onUse) { Text("Usar turno automático") }
    }
}

@Composable
private fun ActivityCreationMessage(message: String?, hasError: Boolean) {
    if (message != null) Text(message, color = if (hasError) {
        MaterialTheme.colorScheme.error
    } else MaterialTheme.colorScheme.primary)
}
