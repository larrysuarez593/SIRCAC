package com.larrysuarez.sirca.core.di

import android.content.Context
import com.larrysuarez.sirca.BuildConfig
import com.larrysuarez.sirca.data.local.AppDatabase
import com.larrysuarez.sirca.actividades.datos.locales.RepositorioActividadesRoom
import com.larrysuarez.sirca.aportes.datos.locales.RepositorioAportesRoom
import com.larrysuarez.sirca.caja.datos.locales.RepositorioArqueosCajaRoom
import com.larrysuarez.sirca.caja.datos.locales.RepositorioCustodiaEfectivoRoom
import com.larrysuarez.sirca.actividades.datos.locales.RepositorioGruposRoom
import com.larrysuarez.sirca.caja.datos.locales.RepositorioMovimientosCajaRoom
import com.larrysuarez.sirca.prestamos.datos.locales.RepositorioPrestamosRoom
import com.larrysuarez.sirca.socios.datos.locales.RepositorioSociosRoom
import com.larrysuarez.sirca.sincronizacion.datos.locales.RepositorioSincronizacionRoom
import com.larrysuarez.sirca.sincronizacion.datos.remotos.ClienteSupabaseHttps
import com.larrysuarez.sirca.sincronizacion.datos.remotos.ProgramadorSincronizacion
import com.larrysuarez.sirca.acceso.seguridad.AlmacenTokenDispositivoCifrado
import com.larrysuarez.sirca.domain.sincronizacion.casosdeuso.EmparejarDispositivoUseCase
import com.larrysuarez.sirca.domain.sincronizacion.casosdeuso.EncolarCambioSyncUseCase
import com.larrysuarez.sirca.domain.sincronizacion.casosdeuso.ProcesarAcuseSyncUseCase
import com.larrysuarez.sirca.domain.sincronizacion.casosdeuso.SincronizarPendientesUseCase
import com.larrysuarez.sirca.acceso.seguridad.AlmacenIntentosPinCifrado
import com.larrysuarez.sirca.caja.datos.locales.DatosCajaManager
import com.larrysuarez.sirca.acceso.seguridad.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.comun.telemetria.RegistradorEventosArchivo
import com.larrysuarez.sirca.domain.comun.telemetria.RegistradorEventos
import java.io.File
import com.larrysuarez.sirca.domain.prestamos.reglas.DevengoMora
import com.larrysuarez.sirca.domain.prestamos.reglas.ImputadorPago
import com.larrysuarez.sirca.domain.caja.reglas.ReglasCaja
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioActividades
import com.larrysuarez.sirca.domain.aportes.contratos.RepositorioAportes
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioDatosCaja
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioGrupos
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioMovimientosCaja
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarSocioUseCase
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion
import com.larrysuarez.sirca.domain.acceso.seguridad.HashPin
import com.larrysuarez.sirca.domain.acceso.seguridad.LimitadorIntentos
import com.larrysuarez.sirca.domain.actividades.casosdeuso.GestionarActividadesUseCase
import com.larrysuarez.sirca.domain.actividades.casosdeuso.GestionarGruposTurnoUseCase
import com.larrysuarez.sirca.domain.caja.casosdeuso.GestionarCustodiaEfectivoUseCase
import com.larrysuarez.sirca.domain.caja.casosdeuso.RealizarArqueoCajaUseCase
import com.larrysuarez.sirca.domain.aportes.casosdeuso.RegistrarAporteUseCase
import com.larrysuarez.sirca.domain.caja.casosdeuso.RegistrarCajaInicialUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.CrearVotoAprobacionUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.DesembolsarPrestamoUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.PasarPrestamoAPapeleoUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.RechazarPrestamoUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.RegistrarPagoPrestamoUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.RegistrarVotoAprobacionUseCase
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.SolicitarPrestamoUseCase
import com.larrysuarez.sirca.domain.socios.casosdeuso.GestionarSociosUseCase

/** Composition root Android: crea una instancia compartida de cada adaptador y UseCase. */
class AppContainer(private val context: Context) {
    val registradorEventos: RegistradorEventos by lazy {
        RegistradorEventosArchivo(File(context.filesDir, "logs"))
    }
    val gestorSesion: GestorSesion by lazy { GestorSesion() }
    val baseDatos: AppDatabase by lazy { AppDatabase.obtener(context) }
    val repositorioSocios: RepositorioSociosRoom by lazy {
        RepositorioSociosRoom(baseDatos.socioDao(), encolarCambioSyncUseCase)
    }
    val repositorioDatosCaja: RepositorioDatosCaja by lazy { DatosCajaManager(context) }
    val repositorioPrestamos: RepositorioPrestamosRoom by lazy { RepositorioPrestamosRoom(baseDatos) }
    val repositorioMovimientosCaja: RepositorioMovimientosCaja by lazy { RepositorioMovimientosCajaRoom(baseDatos) }
    val repositorioCustodiaEfectivo: RepositorioCustodiaEfectivoRoom by lazy { RepositorioCustodiaEfectivoRoom(baseDatos) }
    val repositorioArqueosCaja: RepositorioArqueosCajaRoom by lazy { RepositorioArqueosCajaRoom(baseDatos) }
    val repositorioAportes: RepositorioAportes by lazy {
        RepositorioAportesRoom(baseDatos, encolarCambioSyncUseCase)
    }
    val repositorioActividades: RepositorioActividades by lazy { RepositorioActividadesRoom(baseDatos) }
    val repositorioGrupos: RepositorioGrupos by lazy { RepositorioGruposRoom(baseDatos) }

    val gestionarActividadesUseCase by lazy {
        GestionarActividadesUseCase(repositorioActividades, repositorioSocios, gestorSesion)
    }
    val gestionarGruposTurnoUseCase by lazy {
        GestionarGruposTurnoUseCase(repositorioGrupos, repositorioSocios, gestorSesion)
    }

    val registrarAporteUseCase by lazy {
        RegistrarAporteUseCase(repositorioAportes, repositorioSocios, gestorSesion)
    }
    val gestionarCustodiaEfectivoUseCase by lazy {
        GestionarCustodiaEfectivoUseCase(repositorioCustodiaEfectivo, repositorioSocios, gestorSesion)
    }
    val realizarArqueoCajaUseCase by lazy {
        RealizarArqueoCajaUseCase(repositorioArqueosCaja, repositorioSocios, gestorSesion)
    }
    val gestionarSociosUseCase by lazy {
        GestionarSociosUseCase(repositorioSocios, gestorSesion, configurarPinUseCase, repositorioCustodiaEfectivo)
    }
    val limitadorIntentosPin by lazy { LimitadorIntentos(AlmacenIntentosPinCifrado(context)) }
    val autenticarPinUseCase by lazy {
        AutenticarPinUseCase(RepositorioCredencialesPinCifrado(context), HashPin(), limitadorIntentosPin)
    }
    val autenticarSocioUseCase by lazy {
        AutenticarSocioUseCase(repositorioSocios, autenticarPinUseCase, gestorSesion)
    }
    val configurarPinUseCase by lazy {
        ConfigurarPinUseCase(RepositorioCredencialesPinCifrado(context), HashPin())
    }
    val registrarCajaInicialUseCase by lazy {
        RegistrarCajaInicialUseCase(repositorioSocios, repositorioDatosCaja, configurarPinUseCase, autenticarPinUseCase)
    }
    val crearVotoAprobacionUseCase by lazy { CrearVotoAprobacionUseCase(repositorioSocios, gestorSesion) }
    val solicitarPrestamoUseCase by lazy {
        SolicitarPrestamoUseCase(repositorioSocios, repositorioPrestamos, gestorSesion)
    }
    val registrarVotoAprobacionUseCase by lazy {
        RegistrarVotoAprobacionUseCase(repositorioPrestamos, repositorioSocios, crearVotoAprobacionUseCase, gestorSesion)
    }
    val pasarPrestamoAPapeleoUseCase by lazy {
        PasarPrestamoAPapeleoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion)
    }
    val desembolsarPrestamoUseCase by lazy {
        DesembolsarPrestamoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion)
    }
    val registrarPagoPrestamoUseCase by lazy {
        RegistrarPagoPrestamoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion,
            autenticarPinUseCase, DevengoMora(ReglasCaja.ESTANDAR), ImputadorPago())
    }
    val rechazarPrestamoUseCase by lazy {
        RechazarPrestamoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion)
    }

    val repositorioSincronizacion by lazy {
        RepositorioSincronizacionRoom(baseDatos.cambioPendienteDao())
    }
    val encolarCambioSyncUseCase by lazy { EncolarCambioSyncUseCase(repositorioSincronizacion) }
    val procesarAcuseSyncUseCase by lazy { ProcesarAcuseSyncUseCase(repositorioSincronizacion) }
    val almacenTokenDispositivo by lazy { AlmacenTokenDispositivoCifrado(context) }
    val clienteSincronizacionRemota by lazy {
        ClienteSupabaseHttps(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY)
    }
    val sincronizarPendientesUseCase by lazy {
        SincronizarPendientesUseCase(
            repositorioSincronizacion,
            almacenTokenDispositivo,
            clienteSincronizacionRemota,
            procesarAcuseSyncUseCase
        )
    }
    val programadorSincronizacion by lazy { ProgramadorSincronizacion(context) }
    val emparejarDispositivoUseCase by lazy {
        EmparejarDispositivoUseCase(clienteSincronizacionRemota, almacenTokenDispositivo)
    }
}
