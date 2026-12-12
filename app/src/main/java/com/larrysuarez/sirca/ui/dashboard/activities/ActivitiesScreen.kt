package com.larrysuarez.sirca.ui.dashboard.activities

import com.larrysuarez.sirca.ui.dashboard.activities.components.ActivityCreationCard

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.CalculadorRotacionGrupos
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.core.util.Dinero
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun PantallaActividades(
    actividades: List<ActividadCaja>,
    resumenes: List<ResumenActividad>,
    grupos: List<GrupoTurno>,
    configuracionRotacion: ConfiguracionRotacion,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    error: Boolean,
    socios: List<Socio>,
    cargos: List<CargoActividad>,
    pagos: List<PagoActividad>,
    gastos: List<GastoActividad>,
    cargandoDetalle: Boolean,
    onSeleccionar: (String) -> Unit,
    onCrearCargo: (String, String, String, Int, String) -> Unit,
    onRegistrarPago: (String, String, String, String) -> Unit,
    onRegistrarGasto: (String, String, String, String, Long) -> Unit,
    onCrear: (String, ActividadCaja.Tipo, String, Long, String, ActividadCaja.AsignacionGrupo) -> Unit,
    onCrearGrupo: (String, List<String>) -> Unit,
    onActualizarGrupo: (String, List<String>) -> Unit,
    onMoverGrupo: (String, Int) -> Unit,
    onConfigurarRotacion: (Long, Boolean) -> Unit,
    onExportarReporte: (List<ResumenActividad>) -> Unit
) {
    val contexto = LocalContext.current
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(ActividadCaja.Tipo.COMIDA) }
    var asignacionAutomatica by remember { mutableStateOf(false) }
    var fechaMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var actividadSeleccionadaId by remember { mutableStateOf<String?>(null) }
    var mostrarGrupos by remember { mutableStateOf(false) }
    var periodoReporte by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var grupoReporte by remember { mutableStateOf("") }
    var nombreNuevoGrupo by remember { mutableStateOf("") }
    var sociosGrupo by remember { mutableStateOf(setOf<String>()) }
    var editarIntegrantes by remember { mutableStateOf(false) }
    var grupoEditandoId by remember { mutableStateOf<String?>(null) }
    var fechaInicioRotacion by remember(configuracionRotacion) {
        mutableLongStateOf(configuracionRotacion.mesInicioMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    val actividadesFiltradas = resumenes.filter { resumen ->
        val anio = Calendar.getInstance().apply { timeInMillis = resumen.actividad.fechaMillis }
            .get(Calendar.YEAR)
        val coincideAnio = periodoReporte.isBlank() || periodoReporte.toIntOrNull() == anio
        val coincideGrupo = grupoReporte.isBlank() || resumen.actividad.grupoResponsable
            .contains(grupoReporte.trim(), ignoreCase = true)
        coincideAnio && coincideGrupo
    }
    val totalRecibidoFiltrado = actividadesFiltradas.fold(Dinero.de("0.00")) { total, item ->
        total.sumar(Dinero.de(item.totalRecibido))
    }
    val totalGastosFiltrado = actividadesFiltradas.fold(Dinero.de("0.00")) { total, item ->
        total.sumar(Dinero.de(item.totalGastos))
    }
    val totalPendienteFiltrado = actividadesFiltradas.fold(Dinero.de("0.00")) { total, item ->
        total.sumar(Dinero.de(item.pendiente))
    }
    val fechaTexto = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(fechaMillis))
    val grupoSugerido = remember(grupos, configuracionRotacion, fechaMillis) {
        if (!configuracionRotacion.activa) null else CalculadorRotacionGrupos.sugerir(
            grupos, configuracionRotacion.mesInicioMillis, fechaMillis
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ActivityCreationCard(
                name = nombre,
                description = descripcion,
                group = grupo,
                type = tipo,
                dateText = fechaTexto,
                groups = grupos,
                rotationEnabled = configuracionRotacion.activa,
                suggestedGroup = grupoSugerido,
                processing = procesando,
                message = mensaje,
                hasError = error,
                automaticAssignment = asignacionAutomatica,
                onNameChange = { nombre = it },
                onDescriptionChange = { descripcion = it },
                onGroupChange = { grupo = it; asignacionAutomatica = false },
                onTypeChange = { tipo = it },
                onShowGroups = { mostrarGrupos = true },
                onSelectDate = {
                    val calendario = Calendar.getInstance().apply { timeInMillis = fechaMillis }
                    DatePickerDialog(contexto, { _, anio, mes, dia ->
                        fechaMillis = Calendar.getInstance().apply {
                            set(anio, mes, dia, 12, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    }, calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH),
                        calendario.get(Calendar.DAY_OF_MONTH)).show()
                },
                onUseSuggestedGroup = {
                    grupo = grupoSugerido?.nombre.orEmpty()
                    asignacionAutomatica = true
                },
                onCreate = { modo ->
                    onCrear(nombre.trim(), tipo, descripcion.trim(), fechaMillis, grupo.trim(), modo)
                    nombre = ""
                    descripcion = ""
                    grupo = ""
                }
            )
        }
        item {
            val miembrosPorId = socios.associate { it.id to it.nombre }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Grupos y turnos", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nombreNuevoGrupo, onValueChange = { nombreNuevoGrupo = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Nombre del grupo") }, singleLine = true
                    )
                    OutlinedButton(onClick = { editarIntegrantes = true }, enabled = socios.isNotEmpty()) {
                        Text("Integrantes: ${sociosGrupo.size} seleccionados")
                    }
                    Button(
                        onClick = {
                            onCrearGrupo(nombreNuevoGrupo.trim(), sociosGrupo.toList())
                            nombreNuevoGrupo = ""
                            sociosGrupo = emptySet()
                        },
                        enabled = !procesando && nombreNuevoGrupo.isNotBlank() && sociosGrupo.isNotEmpty()
                    ) { Text("Crear grupo") }
                    if (grupos.isEmpty()) Text("Crea los grupos y ordena sus turnos mensuales.")
                    grupos.forEachIndexed { index, grupoTurno ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${grupoTurno.ordenRotacion}. ${grupoTurno.nombre}")
                                Text(grupoTurno.sociosIds.mapNotNull { miembrosPorId[it] }.joinToString(", "))
                            }
                            OutlinedButton(onClick = { onMoverGrupo(grupoTurno.id, -1) }, enabled = index > 0) {
                                Text("↑")
                            }
                            OutlinedButton(onClick = { onMoverGrupo(grupoTurno.id, 1) }, enabled = index < grupos.lastIndex) {
                                Text("↓")
                            }
                            OutlinedButton(onClick = {
                                grupoEditandoId = grupoTurno.id
                                sociosGrupo = grupoTurno.sociosIds.toSet()
                                editarIntegrantes = true
                            }, enabled = !procesando) { Text("Editar") }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Rotación automática mensual")
                            Text("Inicio: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(fechaInicioRotacion))}")
                        }
                        Switch(
                            checked = configuracionRotacion.activa,
                            onCheckedChange = { onConfigurarRotacion(fechaInicioRotacion, it) },
                            enabled = grupos.isNotEmpty() && !procesando
                        )
                    }
                    OutlinedButton(onClick = {
                        val calendario = Calendar.getInstance().apply { timeInMillis = fechaInicioRotacion }
                        DatePickerDialog(
                            contexto,
                            { _, anio, mes, dia ->
                                fechaInicioRotacion = Calendar.getInstance().apply {
                                    set(anio, mes, dia, 0, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                    set(Calendar.DAY_OF_MONTH, 1)
                                }.timeInMillis
                                onConfigurarRotacion(fechaInicioRotacion, configuracionRotacion.activa)
                            },
                            calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH),
                            calendario.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) { Text("Elegir mes de inicio") }
                }
            }
        }
        val actividadSeleccionada = actividades.firstOrNull { it.id == actividadSeleccionadaId }
        if (actividadSeleccionada != null) {
            item(key = "detalle-${actividadSeleccionada.id}") {
                DetalleActividadCaja(
                    actividad = actividadSeleccionada,
                    socios = socios,
                    cargos = cargos,
                    pagos = pagos,
                    gastos = gastos,
                    resumen = resumenes.firstOrNull { it.actividad.id == actividadSeleccionada.id },
                    cargando = cargandoDetalle,
                    mensaje = mensaje,
                    error = error,
                    onVolver = { actividadSeleccionadaId = null },
                    onCrearCargo = { socioId, concepto, cantidad, precio ->
                        onCrearCargo(actividadSeleccionada.id, socioId, concepto, cantidad, precio)
                    },
                    onRegistrarPago = { socioId, monto, observacion ->
                        onRegistrarPago(actividadSeleccionada.id, socioId, monto, observacion)
                    },
                    onRegistrarGasto = { concepto, monto, pagadoPor, fechaMillis ->
                        onRegistrarGasto(actividadSeleccionada.id, concepto, monto, pagadoPor, fechaMillis)
                    }
                )
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reporte de actividades", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = periodoReporte,
                            onValueChange = { periodoReporte = it.filter(Char::isDigit).take(4) },
                            modifier = Modifier.weight(1f), label = { Text("Año") }, singleLine = true
                        )
                        OutlinedTextField(
                            value = grupoReporte, onValueChange = { grupoReporte = it },
                            modifier = Modifier.weight(1f), label = { Text("Grupo") }, singleLine = true
                        )
                    }
                    Text("Cargos, recibido, pendientes, gastos y resultado neto por actividad.")
                    Text("Recibido L $totalRecibidoFiltrado · Gastos L $totalGastosFiltrado")
                    Text("Pendiente L $totalPendienteFiltrado · Neto L ${totalRecibidoFiltrado.restar(totalGastosFiltrado)}")
                    OutlinedButton(
                        onClick = { onExportarReporte(actividadesFiltradas) },
                        enabled = actividadesFiltradas.isNotEmpty()
                    ) { Text("Exportar CSV") }
                }
            }
        }
        item { Text("Actividades registradas", style = MaterialTheme.typography.titleMedium) }
        when {
            cargando -> item { CircularProgressIndicator() }
            actividadesFiltradas.isEmpty() -> item { Text("No hay actividades para esos filtros.") }
            else -> items(actividadesFiltradas.map { it.actividad }, key = { it.id }) { actividad ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(actividad.nombre, style = MaterialTheme.typography.titleSmall)
                        Text("${actividad.tipo.etiqueta()} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(actividad.fechaMillis))}")
                        if (actividad.grupoResponsable.isNotBlank()) {
                            Text("Grupo: ${actividad.grupoResponsable} · ${if (actividad.asignacionGrupo == ActividadCaja.AsignacionGrupo.ROTACION) "Rotación" else "Manual"}")
                        }
                        Text(if (actividad.estado == ActividadCaja.Estado.ABIERTA) "Abierta" else "Cerrada")
                        if (actividad.descripcion.isNotBlank()) Text(actividad.descripcion)
                        actividadesFiltradas.firstOrNull { it.actividad.id == actividad.id }?.let { resumen ->
                            Text("Cobrado L ${resumen.totalCargos} · recibido L ${resumen.totalRecibido}")
                            Text("Pendiente L ${resumen.pendiente} · gastos L ${resumen.totalGastos}")
                            Text("Resultado neto L ${resumen.resultadoNeto}")
                        }
                        OutlinedButton(onClick = {
                            actividadSeleccionadaId = actividad.id
                            onSeleccionar(actividad.id)
                        }) { Text("Ver detalle y saldos") }
                    }
                }
            }
        }
    }
    if (mostrarGrupos) {
        AlertDialog(
            onDismissRequest = { mostrarGrupos = false },
            title = { Text("Seleccionar grupo responsable") },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(grupos, key = { it.id }) { grupoTurno ->
                        TextButton(onClick = {
                            grupo = grupoTurno.nombre
                            asignacionAutomatica = false
                            mostrarGrupos = false
                        }) { Text("${grupoTurno.ordenRotacion}. ${grupoTurno.nombre}") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { mostrarGrupos = false }) { Text("Cancelar") } }
        )
    }
    if (editarIntegrantes) {
        AlertDialog(
            onDismissRequest = { editarIntegrantes = false },
            title = { Text(if (grupoEditandoId == null) "Integrantes del grupo nuevo" else "Editar integrantes") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(socios, key = { it.id }) { socio ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(
                                checked = socio.id in sociosGrupo,
                                onCheckedChange = { marcado ->
                                    sociosGrupo = if (marcado) sociosGrupo + socio.id else sociosGrupo - socio.id
                                }
                            )
                            Text(socio.nombre)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val idGrupo = grupoEditandoId
                    if (idGrupo != null && sociosGrupo.isNotEmpty()) {
                        onActualizarGrupo(idGrupo, sociosGrupo.toList())
                    }
                    grupoEditandoId = null
                    editarIntegrantes = false
                }, enabled = grupoEditandoId == null || sociosGrupo.isNotEmpty()) {
                    Text(if (grupoEditandoId == null) "Listo" else "Guardar")
                }
            }
        )
    }
}

