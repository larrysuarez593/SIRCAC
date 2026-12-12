package com.larrysuarez.sirca.ui.dashboard.activities.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.Socio

@Composable
internal fun ActivityMembersDialog(
    members: List<Socio>,
    selectedIds: Set<String>,
    editingGroup: Boolean,
    onSelectionChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingGroup) "Editar integrantes" else "Integrantes del grupo nuevo") },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(members, key = { it.id }) { member ->
                    MemberSelectionRow(member, member.id in selectedIds) { checked ->
                        onSelectionChange(if (checked) selectedIds + member.id else selectedIds - member.id)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !editingGroup || selectedIds.isNotEmpty()) {
                Text(if (editingGroup) "Guardar" else "Listo")
            }
        }
    )
}

@Composable
private fun MemberSelectionRow(member: Socio, selected: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = selected, onCheckedChange = onCheckedChange)
        Text(member.nombre)
    }
}
