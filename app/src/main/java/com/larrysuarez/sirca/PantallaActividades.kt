package com.larrysuarez.sirca

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.ActividadCaja
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun PantallaActividades(
    actividades: List<ActividadCaja>,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    error: Boolean,
    onCrear: (String, ActividadCaja.Tipo, String, Long, String) -> Unit
) {
    val contexto = LocalContext.current
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(ActividadCaja.Tipo.COMIDA) }
    var fechaMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val fechaTexto = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(fechaMillis))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nueva actividad", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nombre, onValueChange = { nombre = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Nombre") },
                        singleLine = true
                    )
                    Text("Tipo de actividad", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActividadCaja.Tipo.values().forEach { opcion ->
                            if (tipo == opcion) Button(onClick = { tipo = opcion }) {
                                Text(opcion.etiqueta())
                            } else OutlinedButton(onClick = { tipo = opcion }) {
                                Text(opcion.etiqueta())
                            }
                        }
                    }
                    OutlinedTextField(
                        value = descripcion, onValueChange = { descripcion = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Descripción") }
                    )
                    OutlinedButton(onClick = {
                        val calendario = Calendar.getInstance().apply { timeInMillis = fechaMillis }
                        DatePickerDialog(
                            contexto,
                            { _, anio, mes, dia ->
                                fechaMillis = Calendar.getInstance().apply {
                                    set(anio, mes, dia, 12, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }.timeInMillis
                            },
                            calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH),
                            calendario.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) { Text("Fecha: $fechaTexto") }
                    OutlinedTextField(
                        value = grupo, onValueChange = { grupo = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Grupo responsable") },
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            onCrear(nombre.trim(), tipo, descripcion.trim(), fechaMillis, grupo.trim())
                            nombre = ""
                            descripcion = ""
                            grupo = ""
                        },
                        enabled = !procesando && nombre.isNotBlank()
                    ) {
                        if (procesando) CircularProgressIndicator()
                        else Text("Crear actividad")
                    }
                    if (mensaje != null) {
                        Text(
                            mensaje,
                            color = if (error) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item { Text("Actividades registradas", style = MaterialTheme.typography.titleMedium) }
        when {
            cargando -> item { CircularProgressIndicator() }
            actividades.isEmpty() -> item { Text("Todavía no hay actividades.") }
            else -> items(actividades, key = { it.id }) { actividad ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(actividad.nombre, style = MaterialTheme.typography.titleSmall)
                        Text("${actividad.tipo.etiqueta()} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(actividad.fechaMillis))}")
                        if (actividad.grupoResponsable.isNotBlank()) {
                            Text("Grupo: ${actividad.grupoResponsable}")
                        }
                        Text(if (actividad.estado == ActividadCaja.Estado.ABIERTA) "Abierta" else "Cerrada")
                        if (actividad.descripcion.isNotBlank()) Text(actividad.descripcion)
                    }
                }
            }
        }
    }
}

private fun ActividadCaja.Tipo.etiqueta(): String = when (this) {
    ActividadCaja.Tipo.COMIDA -> "Comida"
    ActividadCaja.Tipo.RIFA -> "Rifa"
    ActividadCaja.Tipo.OTRA -> "Otra"
}
