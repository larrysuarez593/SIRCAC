package com.larrysuarez.sirca.caja.ui.componentes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo
import com.larrysuarez.sirca.comun.ui.componentes.EtiquetaEstado
import com.larrysuarez.sirca.comun.ui.componentes.FilaDato
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta
import com.larrysuarez.sirca.comun.ui.componentes.TonoEstado
import com.larrysuarez.sirca.comun.ui.componentes.formatoLempiras

@Composable
internal fun TarjetaCustodiaEfectivo(
    socioId: String,
    tieneSaldoApertura: Boolean,
    saldo: String?,
    enTransito: String?,
    transferencias: List<TransferenciaEfectivo>,
    nombres: Map<String, String>,
    custodios: List<Pair<String, String>>,
    mensaje: String?,
    error: Boolean,
    procesando: Boolean,
    onEnviar: (String, String) -> Unit,
    onRegistrarApertura: (String) -> Unit,
    onConfirmar: (String) -> Unit,
    onCancelar: (String) -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var apertura by remember { mutableStateOf("") }
    var mostrarFormulario by remember { mutableStateOf(false) }

    BackHandler(enabled = mostrarFormulario) {
        mostrarFormulario = false
    }

    if (mostrarFormulario) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { mostrarFormulario = false }) {
                Text("← Volver a custodia de efectivo")
            }
            Tarjeta(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Registrar movimiento de custodia", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    if (!tieneSaldoApertura) {
                        Text("Registra una sola vez el efectivo que ya tienes al iniciar el control.")
                        OutlinedTextField(
                            value = apertura,
                            onValueChange = { apertura = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Saldo físico inicial (L)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        Button(onClick = { onRegistrarApertura(apertura); apertura = "" },
                            enabled = !procesando && apertura.isNotBlank()) {
                            Text("Registrar saldo inicial")
                        }
                    }
                    if (custodios.isNotEmpty()) {
                        OutlinedTextField(
                            value = monto,
                            onValueChange = { monto = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Monto a entregar (L)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        custodios.forEach { (id, nombre) ->
                            Button(onClick = { onEnviar(id, monto); monto = "" },
                                enabled = !procesando && monto.isNotBlank()) {
                                Text("Enviar efectivo a $nombre")
                            }
                        }
                    }
                    if (mensaje != null) Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
            }
        }
    } else {
        Tarjeta(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Efectivo bajo tu custodia", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                FilaDato("Disponible", if (saldo == null) "No disponible" else formatoLempiras(saldo))
                FilaDato(
                    "En tránsito en la caja",
                    if (enTransito == null) "No disponible" else formatoLempiras(enTransito)
                )
                if (!tieneSaldoApertura || custodios.isNotEmpty()) {
                    Button(onClick = { mostrarFormulario = true }) {
                        Text("Registrar movimiento")
                    }
                }
                if (mensaje != null && !error) {
                    Text(mensaje, color = MaterialTheme.colorScheme.primary)
                }
                if (transferencias.isEmpty()) {
                    Text("No hay transferencias registradas.")
                } else {
                    transferencias.forEach { transferencia ->
                        val soyRemitente = transferencia.remitenteId == socioId
                        val contraparte = if (soyRemitente) transferencia.destinatarioId else transferencia.remitenteId
                        Text("L ${transferencia.monto} · ${if (soyRemitente) "Para" else "De"} ${nombres[contraparte] ?: "directivo"}")
                        when (transferencia.estado) {
                            TransferenciaEfectivo.Estado.PENDIENTE -> {
                                Text(if (soyRemitente) "Pendiente de confirmación del receptor" else "Efectivo pendiente de recepción")
                                if (soyRemitente) {
                                TextButton(onClick = { onCancelar(transferencia.id) }, enabled = !procesando) {
                                    Text("Cancelar si aún no entregaste el efectivo")
                                }
                            } else {
                                Button(onClick = { onConfirmar(transferencia.id) }, enabled = !procesando) {
                                    Text("Confirmar recepción")
                                }
                            }
                        }
                            TransferenciaEfectivo.Estado.RECIBIDA -> EtiquetaEstado("Recibida", TonoEstado.EXITO)
                            TransferenciaEfectivo.Estado.CANCELADA -> EtiquetaEstado("Cancelada", TonoEstado.NEUTRO)
                    }
                }
            }
        }
    }
    }
}
