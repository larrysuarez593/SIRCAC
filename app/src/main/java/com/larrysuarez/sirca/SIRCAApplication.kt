package com.larrysuarez.sirca

import android.app.Application
import com.larrysuarez.sirca.data.local.AppDatabase
import com.larrysuarez.sirca.data.local.RepositorioMovimientosCajaRoom
import com.larrysuarez.sirca.data.local.RepositorioPrestamosRoom
import com.larrysuarez.sirca.data.local.RepositorioSociosRoom
import com.larrysuarez.sirca.data.local.RepositorioCustodiaEfectivoRoom
import com.larrysuarez.sirca.data.local.RepositorioArqueosCajaRoom
import com.larrysuarez.sirca.data.local.RepositorioAportesRoom
import com.larrysuarez.sirca.data.local.RepositorioActividadesRoom
import com.larrysuarez.sirca.data.local.RepositorioGruposRoom
import com.larrysuarez.sirca.data.security.AlmacenIntentosPinCifrado
import com.larrysuarez.sirca.data.security.DatosCajaManager
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.domain.security.AutenticarPinUseCase
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
import com.larrysuarez.sirca.domain.security.ConfigurarPinUseCase
import com.larrysuarez.sirca.domain.security.GestorSesion
import com.larrysuarez.sirca.domain.security.HashPin
import com.larrysuarez.sirca.domain.security.LimitadorIntentos
import com.larrysuarez.sirca.domain.model.CrearVotoAprobacionUseCase
import com.larrysuarez.sirca.domain.model.SolicitarPrestamoUseCase
import com.larrysuarez.sirca.domain.model.RegistrarVotoAprobacionUseCase
import com.larrysuarez.sirca.domain.model.PasarPrestamoAPapeleoUseCase
import com.larrysuarez.sirca.domain.model.DesembolsarPrestamoUseCase
import com.larrysuarez.sirca.domain.model.RegistrarPagoPrestamoUseCase
import com.larrysuarez.sirca.domain.model.RechazarPrestamoUseCase
import com.larrysuarez.sirca.domain.model.GestionarCustodiaEfectivoUseCase
import com.larrysuarez.sirca.domain.model.RepositorioArqueosCaja
import com.larrysuarez.sirca.domain.model.RepositorioAportes
import com.larrysuarez.sirca.domain.model.RegistrarAporteUseCase
import com.larrysuarez.sirca.domain.model.RealizarArqueoCajaUseCase
import com.larrysuarez.sirca.domain.model.GestionarSociosUseCase
import com.larrysuarez.sirca.domain.model.RepositorioMovimientosCaja
import com.larrysuarez.sirca.domain.model.RepositorioDatosCaja
import com.larrysuarez.sirca.domain.model.RegistrarCajaInicialUseCase
import com.larrysuarez.sirca.domain.finanzas.DevengoMora
import com.larrysuarez.sirca.domain.finanzas.ImputadorPago
import com.larrysuarez.sirca.domain.finanzas.ReglasCaja

/** Punto de composición de dependencias que deben vivir mientras se ejecuta la app. */
class SIRCAApplication : Application() {

    /** Mantiene la identidad activa solo en memoria durante este proceso. */
    val gestorSesion: GestorSesion by lazy {
        GestorSesion()
    }

    /** Base Room cifrada que conserva los perfiles locales de socios. */
    val baseDatos: AppDatabase by lazy {
        AppDatabase.obtener(this)
    }

    /** Repositorio local que consulta cargos desde la tabla de socios. */
    val repositorioSocios: RepositorioSociosRoom by lazy {
        RepositorioSociosRoom(baseDatos.socioDao())
    }

    /** Datos institucionales cifrados de la caja configurada en este dispositivo. */
    val repositorioDatosCaja: RepositorioDatosCaja by lazy {
        DatosCajaManager(this)
    }

    /** Repositorio cifrado que conserva saldos y votos de aprobación de préstamos. */
    val repositorioPrestamos: RepositorioPrestamosRoom by lazy {
        RepositorioPrestamosRoom(baseDatos)
    }

    /** Repositorio de historial de movimientos para caja y préstamo. */
    val repositorioMovimientosCaja: RepositorioMovimientosCaja by lazy {
        RepositorioMovimientosCajaRoom(baseDatos)
    }

    val repositorioCustodiaEfectivo: RepositorioCustodiaEfectivoRoom by lazy {
        RepositorioCustodiaEfectivoRoom(baseDatos)
    }

    val repositorioArqueosCaja: RepositorioArqueosCaja by lazy {
        RepositorioArqueosCajaRoom(baseDatos)
    }

    val repositorioAportes: RepositorioAportes by lazy {
        RepositorioAportesRoom(baseDatos)
    }

    /** Guarda las actividades sin mezclarlas con aportes ni movimientos de préstamos. */
    val repositorioActividades: RepositorioActividadesRoom by lazy {
        RepositorioActividadesRoom(baseDatos)
    }

    /** Catálogo de grupos, integrantes y turnos mensuales de la caja. */
    val repositorioGrupos: RepositorioGruposRoom by lazy {
        RepositorioGruposRoom(baseDatos)
    }

    val registrarAporteUseCase: RegistrarAporteUseCase by lazy {
        RegistrarAporteUseCase(repositorioAportes, repositorioSocios, gestorSesion)
    }

    val gestionarCustodiaEfectivoUseCase: GestionarCustodiaEfectivoUseCase by lazy {
        GestionarCustodiaEfectivoUseCase(repositorioCustodiaEfectivo, repositorioSocios, gestorSesion)
    }

    val realizarArqueoCajaUseCase: RealizarArqueoCajaUseCase by lazy {
        RealizarArqueoCajaUseCase(
            repositorioArqueosCaja, repositorioSocios, gestorSesion
        )
    }

    val gestionarSociosUseCase: GestionarSociosUseCase by lazy {
        GestionarSociosUseCase(
            repositorioSocios, gestorSesion, configurarPinUseCase, repositorioCustodiaEfectivo
        )
    }

    /** Se comparte el mismo limitador entre las pantallas que autentican socios. */
    val limitadorIntentosPin: LimitadorIntentos by lazy {
        LimitadorIntentos(AlmacenIntentosPinCifrado(this))
    }

    /** Autenticador local que combina credenciales cifradas y bloqueo progresivo. */
    val autenticarPinUseCase: AutenticarPinUseCase by lazy {
        AutenticarPinUseCase(
            RepositorioCredencialesPinCifrado(this),
            HashPin(),
            limitadorIntentosPin
        )
    }

    /** Inicio de sesión por documento, caja y PIN validado contra el catálogo local. */
    val autenticarSocioUseCase: AutenticarSocioUseCase by lazy {
        AutenticarSocioUseCase(repositorioSocios, autenticarPinUseCase, gestorSesion)
    }

    /** Configura una sola vez el PIN inicial de cada socio. */
    val configurarPinUseCase: ConfigurarPinUseCase by lazy {
        ConfigurarPinUseCase(
            RepositorioCredencialesPinCifrado(this),
            HashPin()
        )
    }

    /** Alta única de la caja local y de su cuenta fundadora presidencial. */
    val registrarCajaInicialUseCase: RegistrarCajaInicialUseCase by lazy {
        RegistrarCajaInicialUseCase(repositorioSocios, repositorioDatosCaja, configurarPinUseCase)
    }

    /** Autoriza votos con sesión vigente y cargo leído de la base cifrada. */
    val crearVotoAprobacionUseCase: CrearVotoAprobacionUseCase by lazy {
        CrearVotoAprobacionUseCase(repositorioSocios, gestorSesion)
    }

    /** Registra solicitudes con permisos y perfiles verificados desde la base cifrada. */
    val solicitarPrestamoUseCase: SolicitarPrestamoUseCase by lazy {
        SolicitarPrestamoUseCase(repositorioSocios, repositorioPrestamos, gestorSesion)
    }

    /** Persiste los votos y aplica el quórum del comité al llegar al mínimo requerido. */
    val registrarVotoAprobacionUseCase: RegistrarVotoAprobacionUseCase by lazy {
        RegistrarVotoAprobacionUseCase(
            repositorioPrestamos,
            repositorioSocios,
            crearVotoAprobacionUseCase,
            gestorSesion
        )
    }

    /** Autoriza el pase a papeleo con el permiso directivo vigente. */
    val pasarPrestamoAPapeleoUseCase: PasarPrestamoAPapeleoUseCase by lazy {
        PasarPrestamoAPapeleoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion)
    }

    /** Desembolsa créditos y concilia el egreso con el libro de caja atómicamente. */
    val desembolsarPrestamoUseCase: DesembolsarPrestamoUseCase by lazy {
        DesembolsarPrestamoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion)
    }

    /** Procesa mora, prelación de pago e ingreso de caja con las reglas estándar. */
    val registrarPagoPrestamoUseCase: RegistrarPagoPrestamoUseCase by lazy {
        RegistrarPagoPrestamoUseCase(
            repositorioPrestamos,
            repositorioSocios,
            gestorSesion,
            autenticarPinUseCase,
            DevengoMora(ReglasCaja.ESTANDAR),
            ImputadorPago()
        )
    }

    /** Permite anular solicitudes y aprobaciones con validación directiva vigente. */
    val rechazarPrestamoUseCase: RechazarPrestamoUseCase by lazy {
        RechazarPrestamoUseCase(repositorioPrestamos, repositorioSocios, gestorSesion)
    }
}
