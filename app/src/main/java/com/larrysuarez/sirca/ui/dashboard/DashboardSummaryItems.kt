package com.larrysuarez.sirca.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaArqueoCaja
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaCustodiaEfectivo
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaGestionSocios
import java.text.DateFormat
import java.util.Date

internal fun LazyListScope.dashboardSummaryItems(
    state: DashboardUiState,
    actions: DashboardActions,
    destinoSeleccionado: DestinoPrincipal
) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Liquidez de caja", style = MaterialTheme.typography.titleMedium)
                    if (state.saldoCaja == null) {
                        if (state.error == null) CircularProgressIndicator()
                        else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(
                            "L ${state.saldoCaja}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA && state.puedeCustodiar) {
            item {
                TarjetaCustodiaEfectivo(
                    socioId = state.socioIdActivo.orEmpty(),
                    tieneSaldoApertura = state.tieneSaldoApertura,
                    saldo = state.saldoCustodia,
                    enTransito = state.efectivoEnTransito,
                    transferencias = state.transferenciasCustodia,
                    nombres = state.nombresCustodios,
                    custodios = state.custodiosActivos,
                    mensaje = state.mensajeCustodia,
                    error = state.errorCustodia,
                    procesando = state.procesandoCustodia,
                    onEnviar = actions.onIniciarTransferencia,
                    onRegistrarApertura = actions.onRegistrarSaldoApertura,
                    onConfirmar = actions.onConfirmarTransferencia,
                    onCancelar = actions.onCancelarTransferencia
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA && state.puedeRegistrarArqueo) {
            item {
                TarjetaArqueoCaja(
                    arqueos = state.arqueosCaja,
                    nombresOperadores = state.nombresOperadoresArqueo,
                    cargando = state.cargandoArqueos,
                    procesando = state.procesandoArqueo,
                    mensaje = state.mensajeArqueo,
                    error = state.errorArqueo,
                    onRealizar = actions.onRealizarArqueo
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.GESTION && state.puedeGestionarSocios) {
            item {
                TarjetaGestionSocios(
                    socioIdActual = state.socioIdActivo.orEmpty(),
                    socios = state.sociosCaja,
                    cargosAsignables = state.cargosAsignables,
                    cargando = state.cargandoSociosCaja,
                    procesando = state.procesandoSocio,
                    mensaje = state.mensajeGestionSocios,
                    error = state.errorGestionSocios,
                    onRegistrar = actions.onRegistrarSocio,
                    onCambiarCargo = actions.onCambiarCargoSocio,
                    onCambiarEstado = actions.onCambiarEstadoSocio
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.INICIO) item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Próximo vencimiento", style = MaterialTheme.typography.titleMedium)
                    if (state.cargandoProximoVencimiento) {
                        CircularProgressIndicator()
                    } else if (state.errorProximoVencimiento) {
                        Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else if (state.proximoVencimiento == null) {
                        Text("No hay cuotas pendientes.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        val fecha = DateFormat.getDateInstance(DateFormat.MEDIUM)
                            .format(Date(state.proximoVencimiento))
                        Text(
                            "Vence el $fecha",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.INICIO) item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Cartera activa", style = MaterialTheme.typography.titleMedium)
                    if (state.carteraActiva == null) {
                        if (state.error == null) CircularProgressIndicator()
                        else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(
                            "L ${state.carteraActiva}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }


}
