package com.larrysuarez.sirca.actividades.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.actividades.modelo.CalculadorRotacionGrupos
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.comun.ui.componentes.SelectorFechaDialog
import com.larrysuarez.sirca.actividades.ui.componentes.ActivityCreationCard
import com.larrysuarez.sirca.actividades.ui.componentes.ActivityGroupManagementSection
import com.larrysuarez.sirca.actividades.ui.componentes.ActivityGroupPickerDialog
import com.larrysuarez.sirca.actividades.ui.componentes.ActivityHistoryItem
import com.larrysuarez.sirca.actividades.ui.componentes.ActivityReportSection
import com.larrysuarez.sirca.actividades.ui.componentes.DetalleActividadCaja
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun PantallaActividades(
    actividades: List<ActividadCaja>, resumenes: List<ResumenActividad>, grupos: List<GrupoTurno>,
    configuracionRotacion: ConfiguracionRotacion, cargando: Boolean, procesando: Boolean,
    mensaje: String?, error: Boolean, socios: List<Socio>, cargos: List<CargoActividad>,
    pagos: List<PagoActividad>, gastos: List<GastoActividad>, reparto: RepartoActividad?,
    cargandoDetalle: Boolean,
    onSeleccionar: (String) -> Unit,
    onCrearCargo: (String, String, String, Int, String, String, String) -> Unit,
    onRegistrarPago: (String, String, String, String) -> Unit,
    onRegistrarGasto: (String, String, String, String, Long) -> Unit,
    onAplicarReparto: (String, Boolean) -> Unit,
    onCerrarActividad: (String) -> Unit,
    onCrear: (String, ActividadCaja.Tipo, String, Long, String, ActividadCaja.AsignacionGrupo, String) -> Unit,
    onCrearGrupo: (String, List<String>) -> Unit,
    onActualizarGrupo: (String, List<String>) -> Unit,
    onMoverGrupo: (String, Int) -> Unit,
    onConfigurarRotacion: (Long, Boolean) -> Unit,
    onExportarReporte: (List<ResumenActividad>) -> Unit
) {
    val contexto = LocalContext.current
    val formulario = remember { FormularioActividad() }
    var actividadSeleccionadaId by remember { mutableStateOf<String?>(null) }
    var mostrarGrupos by remember { mutableStateOf(false) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var mostrarGestionGrupos by remember { mutableStateOf(false) }
    var periodoReporte by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var grupoReporte by remember { mutableStateOf("") }
    val reporte = remember(resumenes, periodoReporte, grupoReporte) {
        crearResumenReporteActividades(resumenes, periodoReporte, grupoReporte)
    }
    val grupoSugerido = obtenerGrupoSugerido(grupos, configuracionRotacion, formulario.fechaMillis)

    BackHandler(enabled = mostrarFormulario || mostrarGestionGrupos) {
        mostrarFormulario = false
        mostrarGestionGrupos = false
    }

    if (mostrarFormulario) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { mostrarFormulario = false }) {
                Text("← Volver a actividades")
            }
            ActivityCreationCard(
                name = formulario.nombre,
                description = formulario.descripcion,
                defaultUnitPrice = formulario.precioPredeterminado,
                group = formulario.grupo,
                type = formulario.tipo,
                dateText = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(formulario.fechaMillis)),
                groups = grupos,
                rotationEnabled = configuracionRotacion.activa,
                suggestedGroup = grupoSugerido,
                processing = procesando,
                message = mensaje,
                hasError = error,
                automaticAssignment = formulario.asignacionAutomatica,
                onNameChange = { formulario.nombre = it },
                onDescriptionChange = { formulario.descripcion = it },
                onDefaultUnitPriceChange = { formulario.precioPredeterminado = it },
                onGroupChange = { formulario.grupo = it; formulario.asignacionAutomatica = false },
                onTypeChange = { formulario.tipo = it },
                onShowGroups = { mostrarGrupos = true },
                onSelectDate = { mostrarSelectorFecha = true },
                onUseSuggestedGroup = {
                    formulario.grupo = grupoSugerido?.nombre.orEmpty()
                    formulario.asignacionAutomatica = true
                },
                onCreate = { modo -> formulario.crear(modo, onCrear) }
            )
        }
    } else if (mostrarGestionGrupos) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { mostrarGestionGrupos = false }) {
                Text("← Volver a actividades")
            }
            ActivityGroupManagementSection(
                groups = grupos, members = socios, rotation = configuracionRotacion, processing = procesando,
                onCreateGroup = onCrearGrupo, onUpdateGroup = onActualizarGrupo,
                onMoveGroup = onMoverGrupo, onConfigureRotation = onConfigurarRotacion
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { mostrarFormulario = true }) {
                    Text("Registrar actividad")
                }
                Button(onClick = { mostrarGestionGrupos = true }) {
                    Text("Crear grupo")
                }
            }
            if (mensaje != null && !error) {
                Text(mensaje, color = MaterialTheme.colorScheme.primary)
            }
            DetalleActividadSeleccionada(
                actividad = actividades.firstOrNull { it.id == actividadSeleccionadaId },
                resumenes = resumenes, socios = socios, cargos = cargos, pagos = pagos, gastos = gastos,
                reparto = reparto, cargando = cargandoDetalle, mensaje = mensaje, error = error,
                onVolver = { actividadSeleccionadaId = null }, onCrearCargo = onCrearCargo,
                onRegistrarPago = onRegistrarPago, onRegistrarGasto = onRegistrarGasto,
                onAplicarReparto = onAplicarReparto, onCerrarActividad = onCerrarActividad
            )
            ActivityReportSection(
                year = periodoReporte, group = grupoReporte, report = reporte,
                onYearChange = { periodoReporte = it.filter(Char::isDigit).take(4) },
                onGroupChange = { grupoReporte = it }, onExport = onExportarReporte
            )
            ActivityHistoryHeading(cargando, reporte.actividades.isNotEmpty())
            reporte.actividades.forEach { resumen ->
                ActivityHistoryItem(resumen) {
                    actividadSeleccionadaId = resumen.actividad.id
                    onSeleccionar(resumen.actividad.id)
                }
            }
        }
    }
    if (mostrarGrupos) ActivityGroupPickerDialog(
        groups = grupos,
        onSelect = { formulario.seleccionarGrupo(it); mostrarGrupos = false },
        onDismiss = { mostrarGrupos = false }
    )
    if (mostrarSelectorFecha) SelectorFechaDialog(
        fechaInicialMillis = formulario.fechaMillis,
        onSeleccionar = { formulario.fechaMillis = it },
        onCerrar = { mostrarSelectorFecha = false }
    )
}

private class FormularioActividad {
    var nombre by mutableStateOf("")
    var descripcion by mutableStateOf("")
    var precioPredeterminado by mutableStateOf("0.00")
    var grupo by mutableStateOf("")
    var tipo by mutableStateOf(ActividadCaja.Tipo.COMIDA)
    var asignacionAutomatica by mutableStateOf(false)
    var fechaMillis by mutableLongStateOf(System.currentTimeMillis())

    fun seleccionarGrupo(nombreGrupo: String) {
        grupo = nombreGrupo
        asignacionAutomatica = false
    }

    fun crear(
        modo: ActividadCaja.AsignacionGrupo,
        onCrear: (String, ActividadCaja.Tipo, String, Long, String, ActividadCaja.AsignacionGrupo, String) -> Unit
    ) {
        onCrear(nombre.trim(), tipo, descripcion.trim(), fechaMillis, grupo.trim(), modo, precioPredeterminado)
        nombre = ""
        descripcion = ""
        grupo = ""
        precioPredeterminado = "0.00"
    }
}

@Composable
private fun DetalleActividadSeleccionada(
    actividad: ActividadCaja?, resumenes: List<ResumenActividad>, socios: List<Socio>,
    cargos: List<CargoActividad>, pagos: List<PagoActividad>, gastos: List<GastoActividad>,
    reparto: RepartoActividad?, cargando: Boolean, mensaje: String?, error: Boolean, onVolver: () -> Unit,
    onCrearCargo: (String, String, String, Int, String, String, String) -> Unit,
    onRegistrarPago: (String, String, String, String) -> Unit,
    onRegistrarGasto: (String, String, String, String, Long) -> Unit,
    onAplicarReparto: (String, Boolean) -> Unit,
    onCerrarActividad: (String) -> Unit
) {
    if (actividad == null) return
    DetalleActividadCaja(
        actividad = actividad, socios = socios, cargos = cargos, pagos = pagos, gastos = gastos,
        reparto = reparto,
        resumen = resumenes.firstOrNull { it.actividad.id == actividad.id },
        cargando = cargando, mensaje = mensaje, error = error, onVolver = onVolver,
        onCrearCargo = { socioId, concepto, cantidad, precio, pagoInicial, obs ->
            onCrearCargo(actividad.id, socioId, concepto, cantidad, precio, pagoInicial, obs)
        },
        onRegistrarPago = { socioId, monto, observacion ->
            onRegistrarPago(actividad.id, socioId, monto, observacion)
        },
        onRegistrarGasto = { concepto, monto, pagadoPor, fecha ->
            onRegistrarGasto(actividad.id, concepto, monto, pagadoPor, fecha)
        },
        onAplicarReparto = { acumular -> onAplicarReparto(actividad.id, acumular) },
        onCerrarActividad = { onCerrarActividad(actividad.id) }
    )
}

@Composable
private fun ActivityHistoryHeading(cargando: Boolean, hasActivities: Boolean) {
    Column {
        Text("Actividades registradas", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        when {
            cargando -> CircularProgressIndicator()
            !hasActivities -> Text("No hay actividades para esos filtros.")
        }
    }
}

@Composable
private fun obtenerGrupoSugerido(
    grupos: List<GrupoTurno>, configuracion: ConfiguracionRotacion, fechaMillis: Long
): GrupoTurno? = remember(grupos, configuracion, fechaMillis) {
    if (!configuracion.activa) null else CalculadorRotacionGrupos.sugerir(
        grupos, configuracion.mesInicioMillis, fechaMillis
    )
}
