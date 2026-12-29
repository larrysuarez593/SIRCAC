package com.larrysuarez.sirca.acceso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja

@Composable
fun PantallaRegistroCaja(
    cargando: Boolean,
    mensaje: String?,
    modifier: Modifier = Modifier,
    onCancelar: () -> Unit,
    onRegistrar: (
        datos: DatosCaja,
        dni: String,
        nombrePresidente: String,
        telefonoPresidente: String,
        pin: CharArray
    ) -> Unit
) {
    var nombreCaja by remember { mutableStateOf("") }
    var rtn by remember { mutableStateOf("") }
    var ubicacion by remember { mutableStateOf("") }
    var telefonoCaja by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var nombrePresidente by remember { mutableStateOf("") }
    var telefonoPresidente by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmarPin by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Registrar caja rural", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Esta configuración solo se puede hacer una vez en una instalación vacía.",
            style = MaterialTheme.typography.bodyMedium
        )
        CampoRegistro(nombreCaja, { nombreCaja = it }, "Nombre de la caja", cargando)
        CampoRegistro(rtn, { rtn = it }, "RTN", cargando)
        CampoRegistro(ubicacion, { ubicacion = it }, "Ubicación", cargando)
        CampoRegistro(telefonoCaja, { telefonoCaja = it }, "Teléfono de la caja", cargando)
        Spacer(Modifier.height(6.dp))
        Text("Cuenta de presidencia", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        CampoRegistro(dni, { dni = it }, "Documento de identidad", cargando)
        CampoRegistro(nombrePresidente, { nombrePresidente = it }, "Nombre completo", cargando)
        CampoRegistro(telefonoPresidente, { telefonoPresidente = it }, "Teléfono", cargando)
        CampoRegistro(
            pin,
            { valor -> if (valor.length <= 6 && valor.all { it.isDigit() }) pin = valor },
            "PIN (4 a 6 dígitos)",
            cargando,
            esPin = true
        )
        CampoRegistro(
            confirmarPin,
            { valor -> if (valor.length <= 6 && valor.all { it.isDigit() }) confirmarPin = valor },
            "Confirmar PIN",
            cargando,
            esPin = true
        )

        val mensajeVisible = errorLocal ?: mensaje
        if (mensajeVisible != null) {
            Text(mensajeVisible, color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
                if (pin != confirmarPin) {
                    errorLocal = "Los PIN no coinciden."
                    return@Button
                }
                errorLocal = null
                val pinIngresado = pin.toCharArray()
                pin = ""
                confirmarPin = ""
                onRegistrar(
                    DatosCaja(nombreCaja, rtn, ubicacion, telefonoCaja),
                    dni.trim(),
                    nombrePresidente.trim(),
                    telefonoPresidente.trim(),
                    pinIngresado
                )
            },
            enabled = !cargando && camposCompletos(
                nombreCaja, rtn, ubicacion, telefonoCaja, dni,
                nombrePresidente, telefonoPresidente, pin, confirmarPin
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (cargando) CircularProgressIndicator() else Text("Crear caja y cuenta")
        }
        TextButton(onClick = onCancelar, enabled = !cargando) {
            Text("Volver al inicio de sesión")
        }
    }
}

@Composable
private fun CampoRegistro(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    cargando: Boolean,
    esPin: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        enabled = !cargando,
        visualTransformation = if (esPin) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = if (esPin) KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun camposCompletos(vararg valores: String): Boolean =
    valores.all { it.isNotBlank() } && valores.takeLast(2).all { it.length in 4..6 }
