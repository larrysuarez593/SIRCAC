package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno

@Composable
internal fun ActivityGroupPickerDialog(
    groups: List<GrupoTurno>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar grupo responsable") },
        text = {
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(groups, key = { it.id }) { group ->
                    TextButton(onClick = { onSelect(group.nombre) }) {
                        Text("${group.ordenRotacion}. ${group.nombre}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
