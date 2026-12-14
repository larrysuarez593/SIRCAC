package com.larrysuarez.sirca.ui.dashboard

import com.larrysuarez.sirca.ui.dashboard.activities.PantallaActividades
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaGestionSocios
import com.larrysuarez.sirca.ui.dashboard.components.*
import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.core.util.Dinero
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import androidx.compose.foundation.lazy.LazyListScope

internal fun LazyListScope.dashboardSupportItems(
    state: DashboardUiState,
    actions: DashboardActions,
    destinoSeleccionado: DestinoPrincipal
) {        if (destinoSeleccionado == DestinoPrincipal.GESTION && state.puedeRespaldarDatos) {
            item {
                TarjetaRespaldoDatos(
                    procesando = state.procesandoRespaldo,
                    mensaje = state.mensajeRespaldo,
                    esError = state.errorRespaldo,
                    onExportar = actions.onExportarRespaldo
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.AHORROS && state.puedeRegistrarAhorros) {
            item {
                TarjetaAhorros(
                    socios = state.sociosCaja,
                    aportes = state.aportesCaja,
                    totalAportes = state.totalAportesCaja,
                    cargando = state.cargandoAportes,
                    procesando = state.procesandoAporte,
                    mensaje = state.mensajeAporte,
                    esError = state.errorAporte,
                    onRegistrar = actions.onRegistrarAporte
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.ACTIVIDADES && state.puedeGestionarActividades) {
            item {
                PantallaActividades(
                    actividades = state.actividades,
                    resumenes = state.resumenesActividad,
                    grupos = state.gruposTurno,
                    configuracionRotacion = state.configuracionRotacion,
                    socios = state.sociosCaja,
                    cargos = state.cargosActividad,
                    pagos = state.pagosActividad,
                    gastos = state.gastosActividad,
                    reparto = state.repartoActividad,
                    cargandoDetalle = state.cargandoDetalleActividad,
                    cargando = state.cargandoActividades,
                    procesando = state.procesandoActividad,
                    mensaje = state.mensajeActividad,
                    error = state.errorActividad,
                    onSeleccionar = actions.onSeleccionarActividad,
                    onCrearCargo = actions.onRegistrarCargoActividad,
                    onRegistrarPago = actions.onRegistrarPagoActividad,
                    onRegistrarGasto = actions.onRegistrarGastoActividad,
                    onAplicarReparto = actions.onAplicarRepartoActividad,
                    onCerrarActividad = actions.onCerrarActividad,
                    onCrear = actions.onCrearActividad,
                    onCrearGrupo = actions.onCrearGrupoTurno,
                    onActualizarGrupo = actions.onActualizarGrupoTurno,
                    onMoverGrupo = actions.onMoverGrupoTurno,
                    onConfigurarRotacion = actions.onConfigurarRotacion,
                    onExportarReporte = actions.onExportarReporteActividades
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA) item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium)
                if (state.movimientos.isNotEmpty()) {
                    OutlinedButton(onClick = actions.onExportarLibroDiarioCsv) {
                        Text("Exportar CSV")
                    }
                }
            }
        }
        if (state.error != null && destinoSeleccionado == DestinoPrincipal.CAJA) {
            item { Text(state.error, color = MaterialTheme.colorScheme.error) }
        }
        if (destinoSeleccionado == DestinoPrincipal.CAJA && state.movimientos.isEmpty()) {
            item {
                Text("Todavía no hay movimientos registrados.", style = MaterialTheme.typography.bodyMedium)
            }
        } else if (destinoSeleccionado == DestinoPrincipal.CAJA) {
            items(state.movimientos, key = { "movimiento-${it.id}" }) { movimiento ->
                MovimientoFila(movimiento)
            }
        }
    
}
