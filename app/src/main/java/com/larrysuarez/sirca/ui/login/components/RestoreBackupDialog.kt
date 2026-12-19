package com.larrysuarez.sirca.ui.login.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun RestoreBackupDialog(
    password: String,
    restoring: Boolean,
    error: String?,
    onPasswordChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onRestore: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restaurar copia") },
        text = { RestorePasswordForm(password, error, onPasswordChange) },
        confirmButton = {
            TextButton(enabled = !restoring && password.length >= 12, onClick = onRestore) {
                if (restoring) CircularProgressIndicator() else Text("Restaurar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun RestorePasswordForm(
    password: String,
    error: String?,
    onPasswordChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Ingresa la contraseña que se usó al crear el archivo.")
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Contraseña de la copia") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
    }
}
