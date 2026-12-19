package com.larrysuarez.sirca.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.ui.components.TarjetaHeroMonto
import com.larrysuarez.sirca.ui.components.TarjetaMetrica
import com.larrysuarez.sirca.ui.components.formatoLempiras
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
        TarjetaHeroMonto(
            titulo = "Liquidez de caja",
            monto = state.saldoCaja,
            cargando = state.saldoCaja == null && state.error == null,
            noDisponible = state.saldoCaja == null && state.error != null
        )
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
        val vencimiento = when {
            state.cargandoProximoVencimiento -> "…"
            state.errorProximoVencimiento -> "No disponible"
            state.proximoVencimiento == null -> "Sin cuotas pendientes"
            else -> DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(Date(state.proximoVencimiento))
        }
        val cartera = when {
            state.carteraActiva != null -> formatoLempiras(state.carteraActiva)
            state.error == null -> "…"
            else -> "No disponible"
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaMetrica("Cartera activa", cartera, Modifier.weight(1f))
            TarjetaMetrica("Próximo vencimiento", vencimiento, Modifier.weight(1f))
        }
    }
}
