package com.larrysuarez.sirca.respaldo.ui.componentes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta

@Composable
internal fun TarjetaRespaldoDatos(
    procesando: Boolean,
    mensaje: String?,
    esError: Boolean,
    onExportar: (Uri, CharArray) -> Unit
) {
    var mostrarDialogo by remember { mutableStateOf(false) }
    var contrasena by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }
    var contrasenaPendiente by remember { mutableStateOf<CharArray?>(null) }

    val selectorDestino = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val valor = contrasenaPendiente
        contrasenaPendiente = null
        if (uri != null && valor != null) {
            onExportar(uri, valor)
        } else {
            valor?.fill('\u0000')
        }
    }

    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Exporta una copia cifrada de la base local. Conserva el archivo y su contraseña en lugares seguros.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = {
                    errorLocal = null
                    contrasena = ""
                    confirmacion = ""
                    mostrarDialogo = true
                },
                enabled = !procesando
            ) {
                if (procesando) CircularProgressIndicator()
                else Text("Crear copia cifrada")
            }
            if (mensaje != null) {
                Text(
                    mensaje,
                    color = if (esError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = {
                mostrarDialogo = false
                contrasena = ""
                confirmacion = ""
            },
            title = { Text("Proteger copia de seguridad") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Usa al menos 12 caracteres y guarda la contraseña en un lugar seguro.")
                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = { contrasena = it },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    OutlinedTextField(
                        value = confirmacion,
                        onValueChange = { confirmacion = it },
                        label = { Text("Confirmar contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    if (errorLocal != null) {
                        Text(errorLocal!!, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            contrasena.length < 12 -> errorLocal =
                                "La contraseña debe tener al menos 12 caracteres."
                            contrasena != confirmacion -> errorLocal =
                                "Las contraseñas no coinciden."
                            else -> {
                                contrasenaPendiente = contrasena.toCharArray()
                                mostrarDialogo = false
                                selectorDestino.launch("SIRCAC-respaldo.sirca")
                                contrasena = ""
                                confirmacion = ""
                            }
                        }
                    }
                ) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarDialogo = false
                        contrasena = ""
                        confirmacion = ""
                    }
                ) { Text("Cancelar") }
            }
        )
    }
}
