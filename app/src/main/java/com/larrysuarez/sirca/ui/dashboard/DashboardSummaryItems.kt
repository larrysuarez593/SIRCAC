package com.larrysuarez.sirca.ui.dashboard

import androidx.compose.foundation.lazy.LazyListScope
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaArqueoCaja
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaCustodiaEfectivo
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaGestionSocios

internal fun LazyListScope.dashboardSummaryItems(
    state: DashboardUiState,
    actions: DashboardActions,
    destinoSeleccionado: DestinoPrincipal,
    inicio: AccionesInicio
) {
    if (destinoSeleccionado == DestinoPrincipal.INICIO) dashboardInicioItems(state, inicio)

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
}