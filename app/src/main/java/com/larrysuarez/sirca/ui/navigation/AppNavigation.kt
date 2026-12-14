package com.larrysuarez.sirca.ui.navigation

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
import com.larrysuarez.sirca.core.di.SIRCAApplication
import com.larrysuarez.sirca.core.di.AppContainer
import com.larrysuarez.sirca.ui.reportes.ExportadorReportes
import com.larrysuarez.sirca.ui.reportes.ExportadorCsv
import com.larrysuarez.sirca.ui.reportes.GeneradorReciboPagoPdf
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.model.DatosCaja
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.domain.repository.RepositorioMovimientosCaja
import com.larrysuarez.sirca.domain.security.Permiso
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso
import com.larrysuarez.sirca.data.local.RespaldoDatosManager
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.core.util.Dinero
import com.larrysuarez.sirca.ui.theme.SIRCATheme
import com.larrysuarez.sirca.ui.dashboard.PantallaPrincipal
import com.larrysuarez.sirca.ui.dashboard.DashboardUiState
import com.larrysuarez.sirca.ui.dashboard.DashboardActions
import com.larrysuarez.sirca.ui.onboarding.PantallaRegistroCaja
import com.larrysuarez.sirca.ui.login.LoginScreen
import com.larrysuarez.sirca.ui.login.LoginViewModel
import androidx.activity.viewModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

@Composable
internal fun MainActivity.AppNavigation() {
            SIRCATheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val socio = nombreSocio
                    val caja = nombreCaja
                    if (modoRegistro) {
                        PantallaRegistroCaja(
                            cargando = cargando,
                            mensaje = mensaje,
                            modifier = Modifier.padding(innerPadding),
                            onCancelar = {
                                modoRegistro = false
                                mensaje = null
                                mensajeEsExito = false
                            },
                            onRegistrar = ::registrarCajaInicial
                        )
                    } else if (socio != null && caja != null) {
                        PantallaPrincipal(
                            state = DashboardUiState(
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
                                cargandoDetalleActividad = cargandoDetalleActividad,
                                cargandoActividades = cargandoActividades,
                                procesandoActividad = procesandoActividad,
                                mensajeActividad = mensajeActividad,
                                errorActividad = errorActividad,
                                puedeRespaldarDatos = puedeRespaldarDatos,
                                procesandoRespaldo = procesandoRespaldo,
                                mensajeRespaldo = mensajeRespaldo,
                                errorRespaldo = errorRespaldo,
                                error = errorCaja
                            ),
                            actions = DashboardActions(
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
                                onExportarReporteActividades = this::exportarReporteActividades,
                                onCrearActividad = this::crearActividad,
                                onCrearGrupoTurno = this::crearGrupoTurno,
                                onActualizarGrupoTurno = this::actualizarGrupoTurno,
                                onMoverGrupoTurno = this::moverGrupoTurno,
                                onConfigurarRotacion = this::configurarRotacion,
                                onExportarRespaldo = this::exportarRespaldo,
                                onCerrarSesion = this::cerrarSesion
                            ),
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        LoginScreen(
                            viewModel = loginViewModel,
                            cargando = cargando,
                            restaurando = procesandoRespaldo,
                            mensaje = mensaje,
                            mensajeEsExito = mensajeEsExito,
                            modifier = Modifier.padding(innerPadding),
                            onIngresar = ::iniciarSesion,
                            onRestaurar = ::restaurarRespaldo,
                            onMostrarRegistro = {
                                modoRegistro = true
                                mensaje = null
                                mensajeEsExito = false
                            }
                        )
                    }
                }
            }
        
}
