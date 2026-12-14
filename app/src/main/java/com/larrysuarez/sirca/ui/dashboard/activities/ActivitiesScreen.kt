package com.larrysuarez.sirca.ui.dashboard.activities

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CalculadorRotacionGrupos
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.RepartoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.ui.dashboard.activities.components.ActivityCreationCard
import com.larrysuarez.sirca.ui.dashboard.activities.components.ActivityGroupManagementSection
import com.larrysuarez.sirca.ui.dashboard.activities.components.ActivityGroupPickerDialog
import com.larrysuarez.sirca.ui.dashboard.activities.components.ActivityHistoryItem
import com.larrysuarez.sirca.ui.dashboard.activities.components.ActivityReportSection
import com.larrysuarez.sirca.ui.dashboard.activities.components.DetalleActividadCaja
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
    var periodoReporte by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var grupoReporte by remember { mutableStateOf("") }
    val reporte = remember(resumenes, periodoReporte, grupoReporte) {
        crearResumenReporteActividades(resumenes, periodoReporte, grupoReporte)
    }
    val grupoSugerido = obtenerGrupoSugerido(grupos, configuracionRotacion, formulario.fechaMillis)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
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
                onSelectDate = { contexto.mostrarSelectorFecha(formulario.fechaMillis) { formulario.fechaMillis = it } },
                onUseSuggestedGroup = {
                    formulario.grupo = grupoSugerido?.nombre.orEmpty()
                    formulario.asignacionAutomatica = true
                },
                onCreate = { modo -> formulario.crear(modo, onCrear) }
            )
        }
        item {
            ActivityGroupManagementSection(
                groups = grupos, members = socios, rotation = configuracionRotacion, processing = procesando,
                onCreateGroup = onCrearGrupo, onUpdateGroup = onActualizarGrupo,
                onMoveGroup = onMoverGrupo, onConfigureRotation = onConfigurarRotacion
            )
        }
        item {
            DetalleActividadSeleccionada(
                actividad = actividades.firstOrNull { it.id == actividadSeleccionadaId },
                resumenes = resumenes, socios = socios, cargos = cargos, pagos = pagos, gastos = gastos,
                reparto = reparto, cargando = cargandoDetalle, mensaje = mensaje, error = error,
                onVolver = { actividadSeleccionadaId = null }, onCrearCargo = onCrearCargo,
                onRegistrarPago = onRegistrarPago, onRegistrarGasto = onRegistrarGasto,
                onAplicarReparto = onAplicarReparto, onCerrarActividad = onCerrarActividad
            )
        }
        item {
            ActivityReportSection(
                year = periodoReporte, group = grupoReporte, report = reporte,
                onYearChange = { periodoReporte = it.filter(Char::isDigit).take(4) },
                onGroupChange = { grupoReporte = it }, onExport = onExportarReporte
            )
        }
        item { ActivityHistoryHeading(cargando, reporte.actividades.isNotEmpty()) }
        items(reporte.actividades, key = { it.actividad.id }) { resumen ->
            ActivityHistoryItem(resumen) {
                actividadSeleccionadaId = resumen.actividad.id
                onSeleccionar(resumen.actividad.id)
            }
        }
    }
    if (mostrarGrupos) ActivityGroupPickerDialog(
        groups = grupos,
        onSelect = { formulario.seleccionarGrupo(it); mostrarGrupos = false },
        onDismiss = { mostrarGrupos = false }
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
        Text("Actividades registradas", style = MaterialTheme.typography.titleMedium)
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

private fun Context.mostrarSelectorFecha(fechaInicial: Long, onSelected: (Long) -> Unit) {
    val calendario = Calendar.getInstance().apply { timeInMillis = fechaInicial }
    DatePickerDialog(this, { _, anio, mes, dia ->
        val fecha = Calendar.getInstance().apply {
            set(anio, mes, dia, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        onSelected(fecha)
    }, calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH), calendario.get(Calendar.DAY_OF_MONTH)).show()
}
