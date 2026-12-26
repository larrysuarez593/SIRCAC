package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno

@Composable
internal fun ActivityGroupRow(
    group: GrupoTurno,
    memberNames: Map<String, String>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    processing: Boolean,
    onMove: (Int) -> Unit,
    onEdit: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text("${group.ordenRotacion}. ${group.nombre}")
            Text(group.sociosIds.mapNotNull { memberNames[it] }.joinToString(", "))
        }
        OutlinedButton(onClick = { onMove(-1) }, enabled = canMoveUp) { Text("↑") }
        OutlinedButton(onClick = { onMove(1) }, enabled = canMoveDown) { Text("↓") }
        OutlinedButton(onClick = onEdit, enabled = !processing) { Text("Editar") }
    }
}
