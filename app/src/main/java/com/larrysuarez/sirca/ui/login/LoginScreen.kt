package com.larrysuarez.sirca.ui.login

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.ui.login.components.RestoreBackupDialog

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    cargando: Boolean,
    restaurando: Boolean,
    mensaje: String?,
    mensajeEsExito: Boolean,
    onIngresar: (String, String, CharArray) -> Unit,
    onMostrarRegistro: () -> Unit,
    onRestaurar: (Uri, CharArray) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = viewModel.uiState
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        viewModel.seleccionarRespaldo(it)
    }
    val ocupado = cargando || restaurando
    var verPin by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SIRCAC", modifier = Modifier.pointerInput(onMostrarRegistro) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                withTimeoutOrNull(5_000L) { waitForUpOrCancellation() }
                if (SystemClock.uptimeMillis() - down.uptimeMillis >= 5_000L) onMostrarRegistro()
            }
        }, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Ingresa a tu Caja Rural", style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(state.dni, { valor -> viewModel.cambiarDni(valor.filter(Char::isDigit).take(13)) },
            label = { Text("Documento de identidad") },
            singleLine = true, enabled = !ocupado,
            visualTransformation = com.larrysuarez.sirca.comun.util.DniVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(state.caja, viewModel::cambiarCaja, label = { Text("Nombre de la caja") },
            singleLine = true, enabled = !ocupado, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(state.pin, viewModel::cambiarPin, label = { Text("PIN") }, singleLine = true,
            enabled = !ocupado,
            visualTransformation = if (verPin) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { verPin = !verPin }) { Text(if (verPin) "Ocultar" else "Ver") } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Button(onClick = { viewModel.ingresar(onIngresar) },
            enabled = !ocupado && viewModel.puedeIngresar(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (ocupado) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary) else Text("Ingresar")
        }
        LoginNotice(mensaje, mensajeEsExito)
        Spacer(Modifier.height(20.dp))
        Text("Si aún no tienes una cuenta, solicita el registro a la administración de tu caja.",
            style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { selector.launch(arrayOf("application/octet-stream", "*/*")) },
            enabled = !ocupado) { Text("Restaurar copia cifrada") }
    }
    if (state.mostrarRestauracion) {
        RestoreBackupDialog(state.contrasenaRespaldo, restaurando, state.errorRespaldo,
            viewModel::cambiarContrasenaRespaldo, viewModel::cerrarRestauracion
        ) { viewModel.restaurar(onRestaurar) }
    }
}

@Composable
private fun LoginNotice(mensaje: String?, esExito: Boolean) {
    if (mensaje != null) {
        Spacer(Modifier.height(16.dp))
        Text(mensaje, color = if (esExito) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
    }
}
