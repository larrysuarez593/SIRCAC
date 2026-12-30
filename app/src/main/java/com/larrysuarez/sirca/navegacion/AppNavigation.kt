package com.larrysuarez.sirca.navegacion

import com.larrysuarez.sirca.comun.telemetria.ui.acciones.exportarLogsDiagnostico
import com.larrysuarez.sirca.respaldo.ui.acciones.exportarRespaldo
import com.larrysuarez.sirca.respaldo.ui.acciones.restaurarRespaldo
import com.larrysuarez.sirca.socios.ui.acciones.cambiarCargoSocio
import com.larrysuarez.sirca.socios.ui.acciones.cambiarEstadoSocio
import com.larrysuarez.sirca.socios.ui.acciones.registrarSocio
import com.larrysuarez.sirca.aportes.ui.acciones.registrarAporte
import com.larrysuarez.sirca.caja.ui.acciones.realizarArqueo
import com.larrysuarez.sirca.caja.ui.acciones.registrarCajaInicial
import com.larrysuarez.sirca.caja.ui.acciones.registrarSaldoAperturaEfectivo
import com.larrysuarez.sirca.caja.ui.acciones.iniciarTransferenciaEfectivo
import com.larrysuarez.sirca.caja.ui.acciones.confirmarTransferenciaEfectivo
import com.larrysuarez.sirca.caja.ui.acciones.cancelarTransferenciaEfectivo

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.larrysuarez.sirca.acceso.ui.acciones.cerrarSesion
import com.larrysuarez.sirca.acceso.ui.acciones.iniciarSesion
import com.larrysuarez.sirca.acceso.ui.acciones.ingresarSupabase
import com.larrysuarez.sirca.actividades.ui.acciones.actualizarGrupoTurno
import com.larrysuarez.sirca.actividades.ui.acciones.aplicarRepartoActividad
import com.larrysuarez.sirca.actividades.ui.acciones.cerrarActividad
import com.larrysuarez.sirca.actividades.ui.acciones.configurarRotacion
import com.larrysuarez.sirca.actividades.ui.acciones.crearActividad
import com.larrysuarez.sirca.actividades.ui.acciones.crearGrupoTurno
import com.larrysuarez.sirca.actividades.ui.acciones.moverGrupoTurno
import com.larrysuarez.sirca.actividades.ui.acciones.registrarCargoActividad
import com.larrysuarez.sirca.actividades.ui.acciones.registrarGastoActividad
import com.larrysuarez.sirca.actividades.ui.acciones.registrarPagoActividad
import com.larrysuarez.sirca.actividades.ui.acciones.seleccionarActividad
import com.larrysuarez.sirca.prestamos.ui.acciones.desembolsarPrestamo
import com.larrysuarez.sirca.prestamos.ui.acciones.limpiarMensajeSolicitudPrestamo
import com.larrysuarez.sirca.prestamos.ui.acciones.pasarPrestamoAPapeleo
import com.larrysuarez.sirca.prestamos.ui.acciones.registrarPagoPrestamo
import com.larrysuarez.sirca.prestamos.ui.acciones.registrarVotoPrestamo
import com.larrysuarez.sirca.prestamos.ui.acciones.solicitarPrestamo
import com.larrysuarez.sirca.reportes.ui.acciones.compartirReciboPdf
import com.larrysuarez.sirca.reportes.ui.acciones.compartirReciboWhatsApp
import com.larrysuarez.sirca.reportes.ui.acciones.exportarLibroDiarioCsv
import com.larrysuarez.sirca.reportes.ui.acciones.exportarReporteActividades
import com.larrysuarez.sirca.reportes.ui.acciones.generarPagarePdf
import com.larrysuarez.sirca.inicio.ui.DashboardActions
import com.larrysuarez.sirca.inicio.ui.DashboardUiState
import com.larrysuarez.sirca.inicio.ui.PantallaPrincipal
import com.larrysuarez.sirca.acceso.ui.LoginScreen
import com.larrysuarez.sirca.acceso.ui.PantallaRegistroCaja
import com.larrysuarez.sirca.comun.ui.tema.SIRCATheme

@Composable
internal fun MainActivity.AppNavigation() {
    LaunchedEffect(accesoRemoto) {
        if (accesoRemoto) {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                if (!authSupabase.activa()) {
                    cerrarSesion()
                    modoRegistro = false
                    mensaje = "La sesión remota venció. Ingresa de nuevo."
                    break
                }
            }
        }
    }
    SIRCATheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize().imePadding(),
                containerColor = Color.Transparent
            ) { innerPadding ->
                RenderContenidoNavegacion(innerPadding)
            }
        }
    }
}

@Composable
private fun MainActivity.RenderContenidoNavegacion(innerPadding: PaddingValues) {
    val socio = nombreSocio
    val caja = nombreCaja
    when {
        !accesoRemoto -> com.larrysuarez.sirca.acceso.ui.PantallaAccesoSupabase(
            cargando, mensaje, ::ingresarSupabase
        )
        modoRegistro -> RenderRegistroCaja(innerPadding)
        socio != null && caja != null && authSupabase.activa() -> RenderPrincipal(socio, caja, innerPadding)
        socio != null -> LaunchedEffect(Unit) { cerrarSesion() }
        else -> RenderLogin(innerPadding)
    }
}

@Composable
private fun MainActivity.RenderRegistroCaja(padding: PaddingValues) {
    PantallaRegistroCaja(
        cargando = cargando,
        mensaje = mensaje,
        modifier = Modifier.padding(padding),
        onCancelar = {
            modoRegistro = false
            mensaje = null
            mensajeEsExito = false
        },
        onRegistrar = ::registrarCajaInicial
    )
}

@Composable
private fun MainActivity.RenderPrincipal(socio: String, caja: String, padding: PaddingValues) {
    LaunchedEffect(Unit) {
        sincronizacionViewModel.comprobarVinculacion()
    }
    PantallaPrincipal(
        state = buildDashboardUiState(socio, caja),
        actions = buildDashboardActions(),
        modifier = Modifier.padding(padding)
    )
}

@Composable
private fun MainActivity.RenderLogin(padding: PaddingValues) {
    LoginScreen(
        viewModel = loginViewModel,
        cargando = cargando,
        restaurando = procesandoRespaldo,
        mensaje = mensaje,
        mensajeEsExito = mensajeEsExito,
        modifier = Modifier.padding(padding),
        onIngresar = ::iniciarSesion,
        onRestaurar = ::restaurarRespaldo,
        onMostrarRegistro = {
            modoRegistro = true
            mensaje = null
            mensajeEsExito = false
        }
    )
}

private fun MainActivity.buildDashboardActions(): DashboardActions = DashboardActions(
    onSolicitarPrestamo = this::solicitarPrestamo,
    onEditarSolicitudPrestamo = this::limpiarMensajeSolicitudPrestamo,
    onRegistrarVoto = this::registrarVotoPrestamo,
    onPasarAPapeleo = this::pasarPrestamoAPapeleo,
    onDesembolsarPrestamo = this::desembolsarPrestamo,
    onRegistrarPago = this::registrarPagoPrestamo,
    onIniciarTransferencia = this::iniciarTransferenciaEfectivo,
    onRegistrarSaldoApertura = this::registrarSaldoAperturaEfectivo,
    onConfirmarTransferencia = this::confirmarTransferenciaEfectivo,
    onCancelarTransferencia = this::cancelarTransferenciaEfectivo,
    onRealizarArqueo = this::realizarArqueo,
    onRegistrarSocio = this::registrarSocio,
    onCambiarCargoSocio = this::cambiarCargoSocio,
    onCambiarEstadoSocio = this::cambiarEstadoSocio,
    onCompartirReciboPdf = this::compartirReciboPdf,
    onCompartirReciboWhatsApp = this::compartirReciboWhatsApp,
    onExportarLibroDiarioCsv = this::exportarLibroDiarioCsv,
    onGenerarPagarePdf = this::generarPagarePdf,
    onRegistrarAporte = this::registrarAporte,
    onSeleccionarActividad = this::seleccionarActividad,
    onRegistrarCargoActividad = this::registrarCargoActividad,
    onRegistrarPagoActividad = this::registrarPagoActividad,
    onRegistrarGastoActividad = this::registrarGastoActividad,
    onAplicarRepartoActividad = this::aplicarRepartoActividad,
    onCerrarActividad = this::cerrarActividad,
    onExportarReporteActividades = this::exportarReporteActividades,
    onCrearActividad = this::crearActividad,
    onCrearGrupoTurno = this::crearGrupoTurno,
    onActualizarGrupoTurno = this::actualizarGrupoTurno,
    onMoverGrupoTurno = this::moverGrupoTurno,
    onConfigurarRotacion = this::configurarRotacion,
    onExportarRespaldo = this::exportarRespaldo,
    onExportarLogs = this::exportarLogsDiagnostico,
    onSincronizarAhora = { sincronizacionViewModel.solicitarSincronizacion() },
    onCerrarSesion = this::cerrarSesion
)

private fun MainActivity.buildDashboardUiState(socio: String, caja: String): DashboardUiState =
    DashboardUiState(
        nombreSocio = socio,
        nombreCaja = caja,
        saldoCaja = saldoCaja,
        carteraActiva = carteraActiva,
        proximoVencimiento = proximoVencimiento,
        cargandoProximoVencimiento = cargandoProximoVencimiento,
        errorProximoVencimiento = errorProximoVencimiento,
        prestamos = prestamosSocio,
        cargandoPrestamos = cargandoPrestamos,
        errorPrestamos = errorPrestamos,
        puedeSolicitarPrestamo = puedeSolicitarPrestamo,
        cargandoSolicitudPrestamo = cargandoSolicitudPrestamo,
        mensajeSolicitudPrestamo = mensajeSolicitudPrestamo,
        errorSolicitudPrestamo = errorSolicitudPrestamo,
        puedeAprobarPrestamos = puedeAprobarPrestamos,
        solicitudesPendientes = solicitudesPendientes,
        nombresSociosPorPrestamo = nombresSociosPorPrestamo,
        cargandoSolicitudesPendientes = cargandoSolicitudesPendientes,
        errorSolicitudesPendientes = errorSolicitudesPendientes,
        socioIdActivo = socioIdActivo,
        cargandoVotoPrestamoId = cargandoVotoPrestamoId,
        mensajeVotoPrestamo = mensajeVotoPrestamo,
        errorVotoPrestamo = errorVotoPrestamo,
        puedeValidarExpedientes = puedeValidarExpedientes,
        expedientesAprobados = expedientesAprobados,
        cargandoExpedientesAprobados = cargandoExpedientesAprobados,
        errorExpedientesAprobados = errorExpedientesAprobados,
        cargandoPapeleoPrestamoId = cargandoPapeleoPrestamoId,
        mensajePapeleoPrestamo = mensajePapeleoPrestamo,
        errorPapeleoPrestamo = errorPapeleoPrestamo,
        puedeDesembolsarPrestamos = puedeDesembolsarPrestamos,
        prestamosEnPapeleo = prestamosEnPapeleo,
        cargandoPrestamosEnPapeleo = cargandoPrestamosEnPapeleo,
        errorPrestamosEnPapeleo = errorPrestamosEnPapeleo,
        cargandoDesembolsoPrestamoId = cargandoDesembolsoPrestamoId,
        mensajeDesembolsoPrestamo = mensajeDesembolsoPrestamo,
        errorDesembolsoPrestamo = errorDesembolsoPrestamo,
        prestamosParaCobro = prestamosParaCobro,
        cargandoPrestamosParaCobro = cargandoPrestamosParaCobro,
        errorPrestamosParaCobro = errorPrestamosParaCobro,
        cargandoPagoPrestamoId = cargandoPagoPrestamoId,
        mensajePagoPrestamo = mensajePagoPrestamo,
        errorPagoPrestamo = errorPagoPrestamo,
        puedeCustodiar = puedeCustodiar,
        tieneSaldoApertura = tieneSaldoApertura,
        saldoCustodia = saldoCustodia,
        efectivoEnTransito = efectivoEnTransito,
        transferenciasCustodia = transferenciasCustodia,
        nombresCustodios = nombresCustodios,
        custodiosActivos = custodiosActivos,
        mensajeCustodia = mensajeCustodia,
        errorCustodia = errorCustodia,
        procesandoCustodia = procesandoCustodia,
        puedeRegistrarArqueo = puedeRegistrarArqueo,
        arqueosCaja = arqueosCaja,
        nombresOperadoresArqueo = nombresOperadoresArqueo,
        cargandoArqueos = cargandoArqueos,
        procesandoArqueo = procesandoArqueo,
        mensajeArqueo = mensajeArqueo,
        errorArqueo = errorArqueo,
        puedeGestionarSocios = puedeGestionarSocios,
        sociosCaja = sociosCaja,
        cargosAsignables = cargosAsignables,
        cargandoSociosCaja = cargandoSociosCaja,
        procesandoSocio = procesandoSocio,
        mensajeGestionSocios = mensajeGestionSocios,
        errorGestionSocios = errorGestionSocios,
        movimientos = movimientos,
        ultimoReciboGenerado = ultimoReciboGenerado,
        puedeRegistrarAhorros = puedeRegistrarAhorros,
        aportesCaja = aportesCaja,
        totalAportesCaja = totalAportesCaja,
        cargandoAportes = cargandoAportes,
        procesandoAporte = procesandoAporte,
        mensajeAporte = mensajeAporte,
        errorAporte = errorAporte,
        puedeGestionarActividades = puedeGestionarActividades,
        actividades = actividadesCaja,
        resumenesActividad = resumenesActividad,
        gruposTurno = gruposTurno,
        configuracionRotacion = configuracionRotacion,
        cargosActividad = cargosActividad,
        pagosActividad = pagosActividad,
        gastosActividad = gastosActividad,
        repartoActividad = repartoActividad,
        cargandoDetalleActividad = cargandoDetalleActividad,
        cargandoActividades = cargandoActividades,
        procesandoActividad = procesandoActividad,
        mensajeActividad = mensajeActividad,
        errorActividad = errorActividad,
        puedeRespaldarDatos = puedeRespaldarDatos,
        procesandoRespaldo = procesandoRespaldo,
        mensajeRespaldo = mensajeRespaldo,
        errorRespaldo = errorRespaldo,
        estadoSincronizacion = sincronizacionViewModel.estado,
        error = errorCaja
    )
