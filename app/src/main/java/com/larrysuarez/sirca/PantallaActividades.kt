package com.larrysuarez.sirca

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
    var fechaMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var actividadSeleccionadaId by remember { mutableStateOf<String?>(null) }
    var mostrarGrupos by remember { mutableStateOf(false) }
    var periodoReporte by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var grupoReporte by remember { mutableStateOf("") }
    var nombreNuevoGrupo by remember { mutableStateOf("") }
    var sociosGrupo by remember { mutableStateOf(setOf<String>()) }
    var editarIntegrantes by remember { mutableStateOf(false) }
    var grupoEditandoId by remember { mutableStateOf<String?>(null) }
    var fechaInicioRotacion by remember(configuracionRotacion) {
        mutableStateOf(configuracionRotacion.mesInicioMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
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
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nueva actividad", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nombre, onValueChange = { nombre = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Nombre") },
                        singleLine = true
                    )
                    OutlinedButton(onClick = { mostrarGrupos = true }, enabled = grupos.isNotEmpty()) {
                        Text("Elegir grupo registrado")
                    }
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
                        value = grupo, onValueChange = { grupo = it; asignacionAutomatica = false },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Grupo responsable (manual)") },
                        singleLine = true
                    )
                    if (configuracionRotacion.activa) {
                        Text(if (grupoSugerido == null) "Configura la rotación para asignar turnos automáticamente."
                            else "Turno del mes: ${grupoSugerido.nombre}")
                        if (grupoSugerido != null) {
                            OutlinedButton(onClick = {
                                grupo = grupoSugerido.nombre
                                asignacionAutomatica = true
                            }) { Text("Usar turno automático") }
                        }
                    }
                    Button(
                        onClick = {
                            val modo = if (asignacionAutomatica) ActividadCaja.AsignacionGrupo.ROTACION
                            else ActividadCaja.AsignacionGrupo.MANUAL
                            onCrear(nombre.trim(), tipo, descripcion.trim(), fechaMillis, grupo.trim(), modo)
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

@Composable
private fun DetalleActividadCaja(
    actividad: ActividadCaja,
    socios: List<Socio>,
    cargos: List<CargoActividad>,
    pagos: List<PagoActividad>,
    gastos: List<GastoActividad>,
    resumen: ResumenActividad?,
    cargando: Boolean,
    mensaje: String?,
    error: Boolean,
    onVolver: () -> Unit,
    onCrearCargo: (String, String, Int, String) -> Unit,
    onRegistrarPago: (String, String, String) -> Unit,
    onRegistrarGasto: (String, String, String, Long) -> Unit
) {
    val contexto = LocalContext.current
    var socioSeleccionado by remember(socios) { mutableStateOf(socios.firstOrNull()?.id.orEmpty()) }
    var mostrarSocios by remember { mutableStateOf(false) }
    var concepto by remember { mutableStateOf("Plato de comida") }
    var cantidad by remember { mutableStateOf("1") }
    var precio by remember { mutableStateOf("") }
    var montoPago by remember { mutableStateOf("") }
    var observacionPago by remember { mutableStateOf("") }
    var conceptoGasto by remember { mutableStateOf("") }
    var montoGasto by remember { mutableStateOf("") }
    var pagadoPor by remember { mutableStateOf("") }
    var fechaGasto by remember { mutableStateOf(System.currentTimeMillis()) }
    val nombres = socios.associate { it.id to it.nombre }
    val totalCargos = cargos.fold(Dinero.de("0.00")) { total, cargo -> total.sumar(Dinero.de(cargo.monto)) }
    val totalPagos = pagos.fold(Dinero.de("0.00")) { total, pago -> total.sumar(Dinero.de(pago.monto)) }
    val pendiente = totalCargos.restar(totalPagos)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(actividad.nombre, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onVolver) { Text("Cerrar detalle") }
            }
            Text("Total cobrado: L ${totalCargos} · Recibido: L ${totalPagos}")
            Text("Pendiente: L $pendiente", style = MaterialTheme.typography.titleSmall)
            if (resumen != null) {
                Text("Gastos pagados: L ${resumen.totalGastos} · Resultado neto: L ${resumen.resultadoNeto}")
            }

            Text("Registrar participación", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { mostrarSocios = true }, enabled = socios.isNotEmpty()) {
                Text(nombres[socioSeleccionado] ?: "Seleccionar socio")
            }
            OutlinedTextField(
                value = concepto, onValueChange = { concepto = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Concepto") }, singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cantidad, onValueChange = { cantidad = it.filter(Char::isDigit) },
                    modifier = Modifier.weight(1f), label = { Text("Cantidad") }, singleLine = true
                )
                OutlinedTextField(
                    value = precio, onValueChange = { precio = it },
                    modifier = Modifier.weight(1f), label = { Text("Precio unitario (L)") }, singleLine = true
                )
            }
            Button(
                onClick = {
                    onCrearCargo(socioSeleccionado, concepto.trim(), cantidad.toIntOrNull() ?: 0, precio)
                    cantidad = "1"
                    precio = ""
                },
                enabled = !cargando && actividad.estado == ActividadCaja.Estado.ABIERTA &&
                    socioSeleccionado.isNotBlank() && concepto.isNotBlank() &&
                    (cantidad.toIntOrNull() ?: 0) > 0 && precio.isNotBlank()
            ) { Text("Agregar cargo") }

            Text("Registrar pago", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = montoPago, onValueChange = { montoPago = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Monto recibido (L)") }, singleLine = true
            )
            OutlinedTextField(
                value = observacionPago, onValueChange = { observacionPago = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Observación (opcional)") }
            )
            Button(
                onClick = {
                    onRegistrarPago(socioSeleccionado, montoPago, observacionPago)
                    montoPago = ""
                    observacionPago = ""
                },
                enabled = !cargando && socioSeleccionado.isNotBlank() && montoPago.isNotBlank()
            ) { Text("Registrar pago") }
            Text("Registrar gasto pagado", style = MaterialTheme.typography.titleSmall)
            Text("El gasto se descuenta de la liquidez de caja.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = conceptoGasto, onValueChange = { conceptoGasto = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Concepto del gasto") }, singleLine = true
            )
            OutlinedTextField(
                value = montoGasto, onValueChange = { montoGasto = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Monto pagado (L)") }, singleLine = true
            )
            OutlinedTextField(
                value = pagadoPor, onValueChange = { pagadoPor = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Quién pagó") }, singleLine = true
            )
            OutlinedButton(onClick = {
                val calendario = Calendar.getInstance().apply { timeInMillis = fechaGasto }
                DatePickerDialog(
                    contexto,
                    { _, anio, mes, dia ->
                        fechaGasto = Calendar.getInstance().apply {
                            set(anio, mes, dia, 12, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    },
                    calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH),
                    calendario.get(Calendar.DAY_OF_MONTH)
                ).show()
            }) {
                Text("Fecha del gasto: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(fechaGasto))}")
            }
            Button(
                onClick = {
                    onRegistrarGasto(conceptoGasto.trim(), montoGasto, pagadoPor.trim(), fechaGasto)
                    conceptoGasto = ""
                    montoGasto = ""
                    pagadoPor = ""
                },
                enabled = !cargando && actividad.estado == ActividadCaja.Estado.ABIERTA &&
                    conceptoGasto.isNotBlank() && montoGasto.isNotBlank() && pagadoPor.isNotBlank()
            ) { Text("Guardar gasto") }
            if (mensaje != null) {
                Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
            if (cargando) CircularProgressIndicator()

            Text("Saldos por socio", style = MaterialTheme.typography.titleSmall)
            val idsSocios = (cargos.map { it.socioId } + pagos.map { it.socioId }).distinct()
            if (idsSocios.isEmpty()) Text("Todavía no hay participantes registrados.")
            idsSocios.forEach { id ->
                val adeudado = cargos.filter { it.socioId == id }
                    .fold(Dinero.de("0.00")) { total, cargo -> total.sumar(Dinero.de(cargo.monto)) }
                val abonado = pagos.filter { it.socioId == id }
                    .fold(Dinero.de("0.00")) { total, pago -> total.sumar(Dinero.de(pago.monto)) }
                Text("${nombres[id] ?: "Socio"}: cargo L $adeudado · pagado L $abonado · pendiente L ${adeudado.restar(abonado)}")
            }
            if (cargos.isNotEmpty()) {
                Text("Cargos", style = MaterialTheme.typography.titleSmall)
                cargos.forEach { cargo ->
                    Text("${nombres[cargo.socioId] ?: "Socio"} · ${cargo.concepto}: ${cargo.cantidad} × L ${cargo.precioUnitario} = L ${cargo.monto}")
                }
            }
            if (pagos.isNotEmpty()) {
                Text("Pagos recibidos", style = MaterialTheme.typography.titleSmall)
                pagos.forEach { pago ->
                    Text("${nombres[pago.socioId] ?: "Socio"} · L ${pago.monto}${if (pago.observacion.isBlank()) "" else " · ${pago.observacion}"}")
                }
            }
            if (gastos.isNotEmpty()) {
                Text("Gastos", style = MaterialTheme.typography.titleSmall)
                gastos.forEach { gasto ->
                    Text("${gasto.concepto} · L ${gasto.monto} · pagado por ${gasto.pagadoPor}")
                }
            }
        }
    }
    if (mostrarSocios) {
        AlertDialog(
            onDismissRequest = { mostrarSocios = false },
            title = { Text("Seleccionar socio") },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(socios, key = { it.id }) { socio ->
                        TextButton(onClick = {
                            socioSeleccionado = socio.id
                            mostrarSocios = false
                        }) { Text(socio.nombre) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { mostrarSocios = false }) { Text("Cancelar") } }
        )
    }
}

private fun ActividadCaja.Tipo.etiqueta(): String = when (this) {
    ActividadCaja.Tipo.COMIDA -> "Comida"
    ActividadCaja.Tipo.RIFA -> "Rifa"
    ActividadCaja.Tipo.OTRA -> "Otra"
}
