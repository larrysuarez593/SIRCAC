package com.larrysuarez.sirca

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun PantallaLogin(
    cargando: Boolean,
    mensaje: String?,
    mensajeEsExito: Boolean = false,
    restaurando: Boolean,
    modifier: Modifier = Modifier,
    onIngresar: (dni: String, caja: String, pin: CharArray) -> Unit,
    onMostrarRegistro: () -> Unit,
    onRestaurar: (Uri, CharArray) -> Unit
) {
    var dni by remember { mutableStateOf("") }
    var caja by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var mostrarDialogoRestauracion by remember { mutableStateOf(false) }
    var archivoRespaldo by remember { mutableStateOf<Uri?>(null) }
    var contrasenaRespaldo by remember { mutableStateOf("") }
    var errorRespaldo by remember { mutableStateOf<String?>(null) }
    val selectorRespaldo = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            archivoRespaldo = uri
            mostrarDialogoRestauracion = true
        }
    }
    val ocupado = cargando || restaurando

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "SIRCA",
            modifier = Modifier.pointerInput(onMostrarRegistro) {
                awaitEachGesture {
                    val puntero = awaitFirstDown(requireUnconsumed = false)
                    withTimeoutOrNull(5_000L) {
                        waitForUpOrCancellation()
                    }
                    if (SystemClock.uptimeMillis() - puntero.uptimeMillis >= 5_000L) {
                        onMostrarRegistro()
                    }
                }
            },
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(8.dp))
        Text("Ingresa a tu Caja Rural", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = dni,
            onValueChange = { dni = it },
            label = { Text("Documento de identidad") },
            singleLine = true,
            enabled = !ocupado,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = caja,
            onValueChange = { caja = it },
            label = { Text("Nombre de la caja") },
            singleLine = true,
            enabled = !ocupado,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { valor ->
                if (valor.length <= 6 && valor.all { it.isDigit() }) pin = valor
            },
            label = { Text("PIN") },
            singleLine = true,
            enabled = !ocupado,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                val pinIngresado = pin.toCharArray()
                pin = ""
                onIngresar(dni.trim(), caja.trim(), pinIngresado)
            },
            enabled = !ocupado && dni.isNotBlank() && caja.isNotBlank() && pin.length in 4..6,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (ocupado) {
                CircularProgressIndicator()
            } else {
                Text("Ingresar")
            }
        }

        if (mensaje != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                mensaje,
                color = if (mensajeEsExito) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "Si aún no tienes una cuenta, solicita el registro a la administración de tu caja.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = { selectorRespaldo.launch(arrayOf("application/octet-stream", "*/*")) },
            enabled = !ocupado
        ) { Text("Restaurar copia cifrada") }
    }

    if (mostrarDialogoRestauracion) {
        AlertDialog(
            onDismissRequest = {
                mostrarDialogoRestauracion = false
                archivoRespaldo = null
                contrasenaRespaldo = ""
                errorRespaldo = null
            },
            title = { Text("Restaurar copia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ingresa la contraseña que se usó al crear el archivo.")
                    OutlinedTextField(
                        value = contrasenaRespaldo,
                        onValueChange = { contrasenaRespaldo = it },
                        label = { Text("Contraseña de la copia") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (errorRespaldo != null) {
                        Text(errorRespaldo!!, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !restaurando && contrasenaRespaldo.length >= 12,
                    onClick = {
                        val uri = archivoRespaldo
                        if (uri != null) onRestaurar(uri, contrasenaRespaldo.toCharArray())
                        contrasenaRespaldo = ""
                        archivoRespaldo = null
                        mostrarDialogoRestauracion = false
                    }
                ) {
                    if (restaurando) CircularProgressIndicator() else Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    mostrarDialogoRestauracion = false
                    archivoRespaldo = null
                    contrasenaRespaldo = ""
                    errorRespaldo = null
                }) { Text("Cancelar") }
            }
        )
    }
}
