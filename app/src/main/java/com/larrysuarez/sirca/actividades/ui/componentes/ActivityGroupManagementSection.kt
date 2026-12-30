package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta

@Composable
internal fun ActivityGroupManagementSection(
    groups: List<GrupoTurno>,
    members: List<Socio>,
    rotation: ConfiguracionRotacion,
    processing: Boolean,
    onCreateGroup: (String, List<String>) -> Unit,
    onUpdateGroup: (String, List<String>) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onConfigureRotation: (Long, Boolean) -> Unit
) {
    var newGroupName by remember { mutableStateOf("") }
    var selectedMemberIds by remember { mutableStateOf(setOf<String>()) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var editingGroupId by remember { mutableStateOf<String?>(null) }
    var rotationStart by remember(rotation) {
        mutableLongStateOf(rotation.mesInicioMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    val memberNames = remember(members) { members.associate { it.id to it.nombre } }

    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Grupos y turnos", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            NewGroupFields(
                name = newGroupName,
                selectedCount = selectedMemberIds.size,
                canSelectMembers = members.isNotEmpty(),
                canCreate = !processing && newGroupName.isNotBlank() && selectedMemberIds.isNotEmpty(),
                onNameChange = { newGroupName = it },
                onSelectMembers = { showMembersDialog = true },
                onCreate = {
                    onCreateGroup(newGroupName.trim(), selectedMemberIds.toList())
                    newGroupName = ""
                    selectedMemberIds = emptySet()
                }
            )
            if (groups.isEmpty()) Text("Crea los grupos y ordena sus turnos mensuales.")
            groups.forEachIndexed { index, group ->
                ActivityGroupRow(
                    group = group,
                    memberNames = memberNames,
                    canMoveUp = index > 0,
                    canMoveDown = index < groups.lastIndex,
                    processing = processing,
                    onMove = { offset -> onMoveGroup(group.id, offset) },
                    onEdit = {
                        editingGroupId = group.id
                        selectedMemberIds = group.sociosIds.toSet()
                        showMembersDialog = true
                    }
                )
            }
            ActivityRotationControls(
                startMillis = rotationStart,
                enabled = rotation.activa,
                canEnable = groups.isNotEmpty() && !processing,
                onDateSelected = {
                    rotationStart = it
                    onConfigureRotation(it, rotation.activa)
                },
                onEnabledChange = { onConfigureRotation(rotationStart, it) }
            )
        }
    }
    if (showMembersDialog) {
        ActivityMembersDialog(
            members = members,
            selectedIds = selectedMemberIds,
            editingGroup = editingGroupId != null,
            onSelectionChange = { selectedMemberIds = it },
            onDismiss = { showMembersDialog = false },
            onConfirm = {
                val groupId = editingGroupId
                if (groupId != null && selectedMemberIds.isNotEmpty()) {
                    onUpdateGroup(groupId, selectedMemberIds.toList())
                }
                editingGroupId = null
                showMembersDialog = false
            }
        )
    }
}

@Composable
private fun NewGroupFields(
    name: String,
    selectedCount: Int,
    canSelectMembers: Boolean,
    canCreate: Boolean,
    onNameChange: (String) -> Unit,
    onSelectMembers: () -> Unit,
    onCreate: () -> Unit
) {
    OutlinedTextField(
        value = name, onValueChange = onNameChange, modifier = Modifier.fillMaxWidth(),
        label = { Text("Nombre del grupo") }, singleLine = true
    )
    OutlinedButton(onClick = onSelectMembers, enabled = canSelectMembers) {
        Text("Integrantes: $selectedCount seleccionados")
    }
    Button(onClick = onCreate, enabled = canCreate) { Text("Crear grupo") }
}
