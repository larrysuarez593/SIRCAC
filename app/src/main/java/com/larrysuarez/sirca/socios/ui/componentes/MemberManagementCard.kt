package com.larrysuarez.sirca.socios.ui.componentes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo
import com.larrysuarez.sirca.comun.ui.componentes.EtiquetaEstado
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta
import com.larrysuarez.sirca.comun.ui.componentes.TonoEstado

@Composable
fun TarjetaGestionSocios(
    socioIdActual: String,
    socios: List<Socio>,
    cargosAsignables: List<Cargo>,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    error: Boolean,
    onRegistrar: (String, String, String, Cargo, CharArray) -> Unit,
    onCambiarCargo: (String, Cargo) -> Unit,
    onCambiarEstado: (String, Boolean) -> Unit
) {
    var dni by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmarPin by remember { mutableStateOf("") }
    var errorPin by remember { mutableStateOf(false) }
    var cargo by remember(cargosAsignables) {
        mutableStateOf(if (Cargo.SOCIO_COMUN in cargosAsignables) Cargo.SOCIO_COMUN
        else cargosAsignables.firstOrNull() ?: Cargo.SOCIO_COMUN)
    }
    var menuCargo by remember { mutableStateOf(false) }
    var mostrarFormulario by remember { mutableStateOf(false) }

    BackHandler(enabled = mostrarFormulario) {
        mostrarFormulario = false
    }

    if (mostrarFormulario) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { mostrarFormulario = false }) {
                Text("← Volver a gestión de socios")
            }
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Registrar socio", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(dni, { dni = it }, Modifier.fillMaxWidth(), label = { Text("Documento de identidad") }, singleLine = true)
                    OutlinedTextField(nombre, { nombre = it }, Modifier.fillMaxWidth(), label = { Text("Nombre completo") }, singleLine = true)
                    OutlinedTextField(telefono, { telefono = it }, Modifier.fillMaxWidth(), label = { Text("Teléfono (opcional)") }, singleLine = true)
                    Text("Cargo para la nueva cuenta")
                    Button(onClick = { menuCargo = true }, enabled = !procesando) { Text(etiquetaCargo(cargo)) }
                    DropdownMenu(expanded = menuCargo, onDismissRequest = { menuCargo = false }, containerColor = MaterialTheme.colorScheme.surface) {
                        cargosAsignables.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(etiquetaCargo(opcion)) },
                                onClick = { cargo = opcion; menuCargo = false }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 6 && it.all { digito -> digito.isDigit() }) {
                                pin = it
                                errorPin = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("PIN inicial (4 a 6 dígitos)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = confirmarPin,
                        onValueChange = {
                            if (it.length <= 6 && it.all { digito -> digito.isDigit() }) {
                                confirmarPin = it
                                errorPin = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Confirmar PIN inicial") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (errorPin) Text("Los PIN no coinciden.", color = MaterialTheme.colorScheme.error)
                    Button(
                        onClick = {
                            if (pin != confirmarPin) {
                                errorPin = true
                                return@Button
                            }
                            val pinNuevo = pin.toCharArray()
                            pin = ""
                            confirmarPin = ""
                            onRegistrar(dni.trim(), nombre.trim(), telefono.trim(), cargo, pinNuevo)
                        },
                        enabled = !procesando && dni.isNotBlank() && nombre.isNotBlank()
                            && pin.length in 4..6 && confirmarPin.length in 4..6
                    ) { Text(if (procesando) "Guardando…" else "Registrar socio") }
                    if (mensaje != null) {
                        Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    } else {
        Tarjeta(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Socios y cargos", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Button(onClick = { mostrarFormulario = true }) {
                    Text("Registrar socio")
                }
                if (mensaje != null && !error) {
                    Text(mensaje, color = MaterialTheme.colorScheme.primary)
                }
                Text("Miembros de esta caja", style = MaterialTheme.typography.titleSmall)
            if (cargando) Text("Cargando socios…")
            else if (socios.isEmpty()) Text("No hay socios registrados.")
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                socios.forEach { socio ->
                    var desplegado by remember(socio.id) { mutableStateOf(false) }
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(socio.nombre, style = MaterialTheme.typography.titleSmall)
                            EtiquetaEstado(
                                if (socio.esActivo()) "Activo" else "Inactivo",
                                if (socio.esActivo()) TonoEstado.EXITO else TonoEstado.NEUTRO
                            )
                        }
                        Text(
                            "${com.larrysuarez.sirca.comun.util.formatearDni(socio.dni)} · ${etiquetaCargo(socio.cargo)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (socio.id != socioIdActual) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { desplegado = true }, enabled = !procesando) {
                                    Text("Cambiar cargo")
                                }
                                DropdownMenu(expanded = desplegado, onDismissRequest = { desplegado = false }, containerColor = MaterialTheme.colorScheme.surface) {
                                    cargosAsignables.forEach { opcion ->
                                        DropdownMenuItem(
                                            text = { Text(etiquetaCargo(opcion)) },
                                            onClick = {
                                                desplegado = false
                                                if (opcion != socio.cargo) onCambiarCargo(socio.id, opcion)
                                            }
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { onCambiarEstado(socio.id, !socio.esActivo()) },
                                    enabled = !procesando
                                ) { Text(if (socio.esActivo()) "Desactivar" else "Reactivar") }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

private fun etiquetaCargo(cargo: Cargo): String = when (cargo) {
    Cargo.PRESIDENTE -> "Presidente"
    Cargo.VICEPRESIDENTE -> "Vicepresidente"
    Cargo.TESORERO -> "Tesorero"
    Cargo.COMITE_CREDITO -> "Comité de Crédito"
    Cargo.COMITE_FISCALIZACION -> "Comité de Fiscalización"
    Cargo.SECRETARIO -> "Secretario"
    Cargo.SOCIO_COMUN -> "Socio común"
}
