package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.core.di.SIRCAApplication
import com.larrysuarez.sirca.core.di.AppContainer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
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
import com.larrysuarez.sirca.domain.model.RepositorioMovimientosCaja
import com.larrysuarez.sirca.domain.security.Permiso
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso
import com.larrysuarez.sirca.data.local.RespaldoDatosManager
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.core.util.Dinero
import com.larrysuarez.sirca.ui.theme.SIRCATheme
import com.larrysuarez.sirca.ui.dashboard.PantallaPrincipal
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

internal fun MainActivity.cargarDatosCaja(caja: String, socioId: String) {
        ejecutorConsultas.execute {
            var historial = emptyList<MovimientoCaja>()
            var saldoCartera: String? = null
            var siguienteFecha: Long? = null
            var errorProximo = false
            var prestamos = emptyList<Prestamo>()
            var errorPrestamosLocal = false
            var puedeSolicitar = false
            var puedeAprobar = false
            var puedeValidar = false
            var puedeDesembolsar = false
            var saldoDeCustodia: String? = null
            var enTransito: String? = null
            var historialCustodia = emptyList<TransferenciaEfectivo>()
            var custodios = emptyList<Pair<String, String>>()
            var nombresCustodiosCaja = emptyMap<String, String>()
            var aperturaRegistrada = false
            var errorCustodiaLocal = false
            var puedeArqueo = false
            var arqueosRecientes = emptyList<ArqueoCaja>()
            var nombresOperadores = emptyMap<String, String>()
            var errorArqueosLocal = false
            var puedeGestion = false
            var puedeAhorro = false
            var puedeActividades = false
            var actividades = emptyList<ActividadCaja>()
            var resumenes = emptyList<ResumenActividad>()
            var grupos = emptyList<GrupoTurno>()
            var configRotacion = ConfiguracionRotacion(0L, false)
            var errorActividadesLocal = false
            var puedeRespaldar = false
            var miembrosCaja = emptyList<Socio>()
            var cargosPermitidos = emptyList<Cargo>()
            var errorSociosLocal = false
            var solicitudesPorAprobar = emptyList<Prestamo>()
            var errorSolicitudes = false
            var prestamosAprobados = emptyList<Prestamo>()
            var errorExpedientes = false
            var prestamosListosParaDesembolso = emptyList<Prestamo>()
            var errorDesembolsos = false
            var prestamosDesembolsados = emptyList<Prestamo>()
            var errorPagos = false
            var nombresSocios = emptyMap<String, String>()
            val errores = mutableListOf<String>()
            try {
                historial = aplicacion.repositorioMovimientosCaja.listarPorCaja(caja, 30)
            } catch (exception: RuntimeException) {
                errores.add("No se pudo cargar el historial de movimientos.")
            }
            try {
                saldoCartera = aplicacion.repositorioPrestamos
                    .calcularCarteraActivaCaja(caja)
                    .toString()
            } catch (exception: RuntimeException) {
                errores.add("No se pudo calcular la cartera activa.")
            }
            try {
                prestamos = aplicacion.repositorioPrestamos.listarPorSocio(socioId)
            } catch (exception: RuntimeException) {
                errorPrestamosLocal = true
                errores.add("No se pudieron consultar tus préstamos.")
            }
            try {
                val cargo = aplicacion.repositorioSocios.obtenerCargoActivo(socioId).orElse(null)
                puedeSolicitar = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_PRESTAMOS)
                puedeAprobar = PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)
                puedeValidar = PoliticaDeAcceso.puede(cargo, Permiso.VALIDAR_EXPEDIENTE)
                puedeDesembolsar = PoliticaDeAcceso.puede(cargo, Permiso.CUSTODIAR_EFECTIVO)
                puedeArqueo = PoliticaDeAcceso.puede(cargo, Permiso.VER_REPORTES)
                puedeGestion = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_SOCIOS)
                puedeAhorro = PoliticaDeAcceso.puede(cargo, Permiso.REGISTRAR_AHORROS)
                puedeActividades = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_ACTIVIDADES)
                puedeRespaldar = PoliticaDeAcceso.puede(cargo, Permiso.RESPALDAR_DATOS)
                if (puedeGestion && cargo != null) {
                    cargosPermitidos = Cargo.values().filter {
                        PoliticaDeAcceso.puedeAsignarCargo(cargo, it)
                    }
                }
            } catch (exception: RuntimeException) {
                puedeSolicitar = false
                puedeAprobar = false
                puedeValidar = false
                puedeDesembolsar = false
                puedeAhorro = false
                puedeActividades = false
                puedeRespaldar = false
                errores.add("No se pudieron verificar tus permisos.")
            }
            if (puedeGestion) {
                try {
                    miembrosCaja = aplicacion.repositorioSocios.listarPorCaja(caja)
                } catch (exception: RuntimeException) {
                    errorSociosLocal = true
                    errores.add("No se pudo cargar el catálogo de socios.")
                }
            }
            var aportesRecientes = emptyList<Aporte>()
            var totalAportes: String? = null
            var errorAportesLocal = false
            if (puedeAhorro) {
                try {
                    aportesRecientes = aplicacion.repositorioAportes.listarPorCaja(caja, 30)
                    totalAportes = aplicacion.repositorioAportes.totalPorCaja(caja).toString()
                } catch (exception: RuntimeException) {
                    errorAportesLocal = true
                    errores.add("No se pudo consultar el historial de ahorros.")
                }
            }
            if (puedeActividades) {
                try {
                    resumenes = aplicacion.repositorioActividades.listarResumenPorCaja(caja)
                    actividades = resumenes.map { it.actividad }
                    grupos = aplicacion.repositorioGrupos.listar(caja)
                    configRotacion = aplicacion.repositorioGrupos.obtenerConfiguracion(caja)
                } catch (exception: RuntimeException) {
                    errorActividadesLocal = true
                    errores.add("No se pudieron cargar las actividades.")
                }
            }
            if (puedeArqueo) {
                try {
                    arqueosRecientes = aplicacion.repositorioArqueosCaja.listarPorCaja(caja, 20)
                    nombresOperadores = arqueosRecientes.associate { arqueo ->
                        arqueo.realizadoPor to aplicacion.repositorioSocios.obtenerPorId(arqueo.realizadoPor)
                            .map { it.nombre }.orElse("Directivo")
                    }
                } catch (exception: RuntimeException) {
                    errorArqueosLocal = true
                    errores.add("No se pudo consultar el historial de arqueos.")
                }
            }
            if (puedeDesembolsar) {
                try {
                    aperturaRegistrada = aplicacion.repositorioCustodiaEfectivo
                        .tieneSaldoApertura(caja, socioId)
                    saldoDeCustodia = aplicacion.repositorioCustodiaEfectivo
                        .calcularSaldoDisponible(caja, socioId).toString()
                    enTransito = aplicacion.repositorioCustodiaEfectivo
                        .calcularEfectivoEnTransito(caja).toString()
                    historialCustodia = aplicacion.repositorioCustodiaEfectivo
                        .listarPorCustodio(caja, socioId)
                    val activos = aplicacion.repositorioSocios.listarCustodiosActivosPorCaja(caja)
                    custodios = activos.filter { it.id != socioId }.map { it.id to it.nombre }
                    nombresCustodiosCaja = activos.associate { it.id to it.nombre }
                } catch (exception: RuntimeException) {
                    errorCustodiaLocal = true
                    errores.add("No se pudo cargar la custodia de efectivo.")
                }
            }
            if (puedeAprobar || puedeValidar || puedeDesembolsar) {
                try {
                    val prestamosCaja = aplicacion.repositorioPrestamos.listarPorCaja(caja)
                    if (puedeAprobar) {
                        solicitudesPorAprobar = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.SOLICITADO }
                    }
                    if (puedeValidar) {
                        prestamosAprobados = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.APROBADO }
                    }
                    if (puedeDesembolsar) {
                        prestamosListosParaDesembolso = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.EN_PAPELEO }
                        prestamosDesembolsados = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.DESEMBOLSADO }
                    }
                    val prestamosARevisar = solicitudesPorAprobar +
                        prestamosAprobados +
                        prestamosListosParaDesembolso +
                        prestamosDesembolsados
                    nombresSocios = prestamosARevisar.associate { prestamo ->
                        val nombre = try {
                            aplicacion.repositorioSocios.obtenerPorId(prestamo.socioId)
                                .map { it.nombre }
                                .orElse("Socio sin nombre")
                        } catch (exception: RuntimeException) {
                            "Socio sin nombre"
                        }
                        prestamo.id to nombre
                    }
                } catch (exception: RuntimeException) {
                    if (puedeAprobar) {
                        errorSolicitudes = true
                        errores.add("No se pudieron cargar las solicitudes del comité.")
                    }
                    if (puedeValidar) {
                        errorExpedientes = true
                        errores.add("No se pudieron cargar los expedientes aprobados.")
                    }
                    if (puedeDesembolsar) {
                        errorDesembolsos = true
                        errorPagos = true
                        errores.add("No se pudieron cargar los préstamos listos para desembolso.")
                    }
                }
            }
            try {
                siguienteFecha = aplicacion.repositorioPrestamos
                    .obtenerProximoVencimientoPorSocio(socioId)
                    .map { it.proximoVencimiento }
                    .orElse(null)
            } catch (exception: RuntimeException) {
                errorProximo = true
                errores.add("No se pudo consultar el próximo vencimiento.")
            }
            ejecutorPrincipal.execute {
                if (!actividadDestruida && nombreCaja == caja && socioIdActivo == socioId) {
                    movimientos = historial
                    carteraActiva = saldoCartera
                    proximoVencimiento = siguienteFecha
                    cargandoProximoVencimiento = false
                    errorProximoVencimiento = errorProximo
                    prestamosSocio = prestamos
                    cargandoPrestamos = false
                    errorPrestamos = errorPrestamosLocal
                    puedeSolicitarPrestamo = puedeSolicitar
                    puedeAprobarPrestamos = puedeAprobar
                    puedeValidarExpedientes = puedeValidar
                    puedeDesembolsarPrestamos = puedeDesembolsar
                    puedeCustodiar = puedeDesembolsar
                    puedeRegistrarArqueo = puedeArqueo
                    puedeGestionarSocios = puedeGestion
                    puedeRegistrarAhorros = puedeAhorro
                    puedeGestionarActividades = puedeActividades
                    actividadesCaja = actividades
                    resumenesActividad = resumenes
                    gruposTurno = grupos
                    configuracionRotacion = configRotacion
                    cargandoActividades = false
                    if (errorActividadesLocal && !procesandoActividad) {
                        mensajeActividad = "No se pudieron cargar las actividades."
                        errorActividad = true
                    }
                    aportesCaja = aportesRecientes
                    totalAportesCaja = totalAportes
                    cargandoAportes = false
                    if (errorAportesLocal && !procesandoAporte) {
                        mensajeAporte = "No se pudo cargar el historial de ahorros."
                        errorAporte = true
                    }
                    puedeRespaldarDatos = puedeRespaldar
                    sociosCaja = miembrosCaja
                    cargosAsignables = cargosPermitidos
                    cargandoSociosCaja = false
                    if (errorSociosLocal && !procesandoSocio) {
                        mensajeGestionSocios = "No se pudo cargar el catálogo de socios."
                        errorGestionSocios = true
                    }
                    arqueosCaja = arqueosRecientes
                    nombresOperadoresArqueo = nombresOperadores
                    cargandoArqueos = false
                    if (errorArqueosLocal && !procesandoArqueo) {
                        mensajeArqueo = "No se pudo cargar el historial de arqueos."
                        errorArqueo = true
                    }
                    solicitudesPendientes = solicitudesPorAprobar
                    nombresSociosPorPrestamo = nombresSocios
                    cargandoSolicitudesPendientes = false
                    errorSolicitudesPendientes = errorSolicitudes
                    expedientesAprobados = prestamosAprobados
                    cargandoExpedientesAprobados = false
                    errorExpedientesAprobados = errorExpedientes
                    prestamosEnPapeleo = prestamosListosParaDesembolso
                    cargandoPrestamosEnPapeleo = false
                    errorPrestamosEnPapeleo = errorDesembolsos
                    prestamosParaCobro = prestamosDesembolsados
                    saldoCustodia = saldoDeCustodia
                    efectivoEnTransito = enTransito
                    transferenciasCustodia = historialCustodia
                    custodiosActivos = custodios
                    tieneSaldoApertura = puedeDesembolsar && aperturaRegistrada
                    nombresCustodios = nombresCustodiosCaja
                    if (errorCustodiaLocal) {
                        mensajeCustodia = "No se pudo consultar el saldo de custodia."
                        errorCustodia = true
                    } else if (!procesandoCustodia) {
                        errorCustodia = false
                    }
                    cargandoPrestamosParaCobro = false
                    errorPrestamosParaCobro = errorPagos
                    if (errorLiquidez) {
                        errores.add("No se pudo actualizar la información de caja.")
                    }
                    errorCaja = errores.takeIf { it.isNotEmpty() }?.joinToString(" ")
                }
            }
        }
    }

