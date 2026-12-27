package com.larrysuarez.sirca.acceso.ui.acciones

import android.os.SystemClock
import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.caja.ui.acciones.cerrarObservacionLiquidez
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

internal fun MainActivity.cerrarSesion() {
    cerrarObservacionLiquidez()
    vigilanciaSesion?.cancel()
    vigilanciaSesion = null
    aplicacion.gestorSesion.cerrar()
    authSupabase.cerrar()
    accesoRemoto = false
    limpiarEstadoGeneral()
    limpiarEstadoPrestamos()
    limpiarEstadoCustodiaYArqueo()
    limpiarEstadoSociosYActividades()
}

private fun MainActivity.limpiarEstadoGeneral() {
    nombreSocio = null
    nombreCaja = null
    socioIdActivo = null
    dniActivo = null
    mensaje = null
    mensajeEsExito = false
    saldoCaja = null
    carteraActiva = null
    proximoVencimiento = null
    cargandoProximoVencimiento = false
    errorProximoVencimiento = false
    movimientos = emptyList()
    errorCaja = null
    errorLiquidez = false
}

private fun MainActivity.limpiarEstadoPrestamos() {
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
}

private fun MainActivity.limpiarEstadoCustodiaYArqueo() {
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
}

private fun MainActivity.limpiarEstadoSociosYActividades() {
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
}

internal fun MainActivity.vigilarVencimientoSesion() {
    vigilanciaSesion?.cancel()
    vigilanciaSesion = lifecycleScope.launch {
        var ultimaRevision = SystemClock.elapsedRealtime()
        while (true) {
            delay(10_000L.milliseconds)
            if (!authSupabase.activa() || aplicacion.gestorSesion.obtenerSesionActiva(SystemClock.elapsedRealtime()).isEmpty) {
                cerrarSesion()
                mensaje = "La sesión se cerró por inactividad. Ingresa de nuevo."
                break
            }

            val ahora = SystemClock.elapsedRealtime()
            if (ahora - ultimaRevision < 60_000L) continue
            ultimaRevision = ahora
            val socio = socioIdActivo ?: continue
            val dni = dniActivo ?: continue
            val caja = nombreCaja ?: continue
            val autorizado = try {
                withContext(Dispatchers.IO) { authSupabase.autoriza(dni, caja) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            // Una consulta anterior puede terminar después de cerrar o cambiar de sesión.
            if (autorizado == false && socioIdActivo == socio && dniActivo == dni && nombreCaja == caja) {
                cerrarSesion()
                mensaje = "Tu acceso a esta caja fue desactivado. Ingresa de nuevo."
                break
            }
        }
    }
}
