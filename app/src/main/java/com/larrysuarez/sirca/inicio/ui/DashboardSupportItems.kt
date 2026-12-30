package com.larrysuarez.sirca.inicio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.larrysuarez.sirca.comun.ui.componentes.EstadoVacio
import com.larrysuarez.sirca.actividades.ui.PantallaActividades
import com.larrysuarez.sirca.caja.ui.componentes.MovimientoFila
import com.larrysuarez.sirca.aportes.ui.componentes.TarjetaAhorros
import com.larrysuarez.sirca.comun.telemetria.ui.componentes.TarjetaLogsDiagnostico
import com.larrysuarez.sirca.respaldo.ui.componentes.TarjetaRespaldoDatos
import com.larrysuarez.sirca.sincronizacion.ui.TarjetaSincronizacion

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
            item {
                TarjetaLogsDiagnostico(onExportar = actions.onExportarLogs)
            }
            item {
                TarjetaSincronizacion(
                    sincronizando = state.sincronizando,
                    mensaje = state.mensajeSincronizacion,
                    onSincronizarAhora = actions.onSincronizarAhora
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
                Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                EstadoVacio("Todavía no hay movimientos registrados.")
            }
        } else if (destinoSeleccionado == DestinoPrincipal.CAJA) {
            items(state.movimientos, key = { "movimiento-${it.id}" }) { movimiento ->
                MovimientoFila(movimiento)
            }
        }
    
}
