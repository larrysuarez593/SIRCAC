package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.caja.ui.acciones.cerrarObservacionLiquidez

import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioMovimientosCaja

internal fun MainActivity.observarCajaActiva(caja: String, socioId: String) {
    cerrarObservacionLiquidez()
    iniciarEstadoProcesamientoCaja()
    suscribirObservadorLiquidez(caja, socioId)
}

private fun MainActivity.iniciarEstadoProcesamientoCaja() {
    saldoCaja = null
    carteraActiva = null
    proximoVencimiento = null
    cargandoProximoVencimiento = true
    errorProximoVencimiento = false
    prestamosSocio = emptyList()
    cargandoPrestamos = true
    errorPrestamos = false
    puedeSolicitarPrestamo = false
    mensajeSolicitudPrestamo = null
    errorSolicitudPrestamo = false
    puedeAprobarPrestamos = false
    solicitudesPendientes = emptyList()
    nombresSociosPorPrestamo = emptyMap()
    cargandoSolicitudesPendientes = true
    errorSolicitudesPendientes = false
    cargandoVotoPrestamoId = null
    mensajeVotoPrestamo = null
    errorVotoPrestamo = false
    puedeValidarExpedientes = false
    expedientesAprobados = emptyList()
    cargandoExpedientesAprobados = true
    errorExpedientesAprobados = false
    cargandoPapeleoPrestamoId = null
    mensajePapeleoPrestamo = null
    errorPapeleoPrestamo = false
    puedeDesembolsarPrestamos = false
    prestamosEnPapeleo = emptyList()
    cargandoPrestamosEnPapeleo = true
    errorPrestamosEnPapeleo = false
    cargandoDesembolsoPrestamoId = null
    mensajeDesembolsoPrestamo = null
    errorDesembolsoPrestamo = false
    prestamosParaCobro = emptyList()
    cargandoPrestamosParaCobro = true
    errorPrestamosParaCobro = false
    cargandoPagoPrestamoId = null
    mensajePagoPrestamo = null
    errorPagoPrestamo = false
    saldoCustodia = null
    efectivoEnTransito = null
    transferenciasCustodia = emptyList()
    nombresCustodios = emptyMap()
    custodiosActivos = emptyList()
    puedeCustodiar = false
    tieneSaldoApertura = false
    mensajeCustodia = null
    errorCustodia = false
    procesandoCustodia = false
    puedeRegistrarArqueo = false
    arqueosCaja = emptyList()
    nombresOperadoresArqueo = emptyMap()
    cargandoArqueos = true
    procesandoArqueo = false
    mensajeArqueo = null
    errorArqueo = false
    puedeGestionarSocios = false
    puedeRegistrarAhorros = false
    puedeGestionarActividades = false
    actividadesCaja = emptyList()
    resumenesActividad = emptyList()
    gruposTurno = emptyList()
    configuracionRotacion = ConfiguracionRotacion(0L, false)
    cargosActividad = emptyList()
    pagosActividad = emptyList()
    gastosActividad = emptyList()
    repartoActividad = null
    actividadDetalleId = null
    cargandoDetalleActividad = false
    cargandoActividades = true
    procesandoActividad = false
    mensajeActividad = null
    errorActividad = false
    aportesCaja = emptyList()
    totalAportesCaja = null
    cargandoAportes = true
    procesandoAporte = false
    mensajeAporte = null
    errorAporte = false
    sociosCaja = emptyList()
    cargosAsignables = emptyList()
    cargandoSociosCaja = true
    procesandoSocio = false
    mensajeGestionSocios = null
    errorGestionSocios = false
    puedeRespaldarDatos = false
    mensajeRespaldo = null
    errorRespaldo = false
    movimientos = emptyList()
    errorCaja = null
    errorLiquidez = false
}

private fun MainActivity.suscribirObservadorLiquidez(caja: String, socioId: String) {
    suscripcionLiquidez = aplicacion.repositorioMovimientosCaja.observarLiquidezCaja(
        caja,
        ejecutorConsultas,
        ejecutorPrincipal,
        object : RepositorioMovimientosCaja.ObservadorLiquidezCaja {
            override fun alActualizar(saldo: Dinero) {
                if (actividadDestruida || nombreCaja != caja || socioIdActivo != socioId) return
                saldoCaja = saldo.toString()
                errorLiquidez = false
                cargarDatosCaja(caja, socioId)
            }

            override fun alError(error: RuntimeException) {
                if (!actividadDestruida && nombreCaja == caja && socioIdActivo == socioId) {
                    errorLiquidez = true
                    cargarDatosCaja(caja, socioId)
                }
            }
        }
    )
}
