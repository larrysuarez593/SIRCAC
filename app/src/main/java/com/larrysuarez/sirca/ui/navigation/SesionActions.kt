package com.larrysuarez.sirca.ui.navigation

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.repository.RepositorioMovimientosCaja
import com.larrysuarez.sirca.core.util.Dinero
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun MainActivity.cerrarSesion() {
        cerrarObservacionLiquidez()
        vigilanciaSesion?.cancel()
        vigilanciaSesion = null
        aplicacion.gestorSesion.cerrar()
        nombreSocio = null
        nombreCaja = null
        socioIdActivo = null
        mensaje = null
        mensajeEsExito = false
        saldoCaja = null
        carteraActiva = null
        proximoVencimiento = null
        cargandoProximoVencimiento = false
        errorProximoVencimiento = false
        prestamosSocio = emptyList()
        cargandoPrestamos = false
        errorPrestamos = false
        puedeSolicitarPrestamo = false
        cargandoSolicitudPrestamo = false
        mensajeSolicitudPrestamo = null
        errorSolicitudPrestamo = false
        puedeAprobarPrestamos = false
        solicitudesPendientes = emptyList()
        nombresSociosPorPrestamo = emptyMap()
        cargandoSolicitudesPendientes = false
        errorSolicitudesPendientes = false
        cargandoVotoPrestamoId = null
        mensajeVotoPrestamo = null
        errorVotoPrestamo = false
        puedeValidarExpedientes = false
        expedientesAprobados = emptyList()
        cargandoExpedientesAprobados = false
        errorExpedientesAprobados = false
        cargandoPapeleoPrestamoId = null
        mensajePapeleoPrestamo = null
        errorPapeleoPrestamo = false
        puedeDesembolsarPrestamos = false
        prestamosEnPapeleo = emptyList()
        cargandoPrestamosEnPapeleo = false
        errorPrestamosEnPapeleo = false
        cargandoDesembolsoPrestamoId = null
        mensajeDesembolsoPrestamo = null
        errorDesembolsoPrestamo = false
        prestamosParaCobro = emptyList()
        cargandoPrestamosParaCobro = false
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
        cargandoArqueos = false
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
        actividadDetalleId = null
        cargandoDetalleActividad = false
        cargandoActividades = false
        procesandoActividad = false
        mensajeActividad = null
        errorActividad = false
        aportesCaja = emptyList()
        totalAportesCaja = null
        cargandoAportes = false
        procesandoAporte = false
        mensajeAporte = null
        errorAporte = false
        sociosCaja = emptyList()
        cargosAsignables = emptyList()
        cargandoSociosCaja = false
        procesandoSocio = false
        mensajeGestionSocios = null
        errorGestionSocios = false
        puedeRespaldarDatos = false
        procesandoRespaldo = false
        mensajeRespaldo = null
        errorRespaldo = false
        movimientos = emptyList()
        errorCaja = null
        errorLiquidez = false
    }

internal fun MainActivity.vigilarVencimientoSesion() {
        vigilanciaSesion?.cancel()
        vigilanciaSesion = lifecycleScope.launch {
            while (true) {
                delay(10_000L)
                if (aplicacion.gestorSesion.obtenerSesionActiva(SystemClock.elapsedRealtime()).isEmpty) {
                    cerrarSesion()
                    mensaje = "La sesión se cerró por inactividad. Ingresa de nuevo."
                    break
                }
            }
        }
    }

internal fun MainActivity.observarCajaActiva(caja: String, socioId: String) {
        cerrarObservacionLiquidez()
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
