package com.larrysuarez.sirca.core.di

import android.content.Context
import com.larrysuarez.sirca.data.local.*
import com.larrysuarez.sirca.data.security.AlmacenIntentosPinCifrado
import com.larrysuarez.sirca.data.security.DatosCajaManager
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.domain.finanzas.DevengoMora
import com.larrysuarez.sirca.domain.finanzas.ImputadorPago
import com.larrysuarez.sirca.domain.finanzas.ReglasCaja
import com.larrysuarez.sirca.domain.model.*
import com.larrysuarez.sirca.domain.repository.*
import com.larrysuarez.sirca.domain.security.*
import com.larrysuarez.sirca.domain.usecase.actividad.*
import com.larrysuarez.sirca.domain.usecase.caja.*
import com.larrysuarez.sirca.domain.usecase.prestamo.*
import com.larrysuarez.sirca.domain.usecase.socio.*

/** Composition root Android: crea una instancia compartida de cada adaptador y UseCase. */
class AppContainer(private val context: Context) {
    val gestorSesion: GestorSesion by lazy { GestorSesion() }
    val baseDatos: AppDatabase by lazy { AppDatabase.obtener(context) }
    val repositorioSocios: RepositorioSociosRoom by lazy { RepositorioSociosRoom(baseDatos.socioDao()) }
    val repositorioDatosCaja: RepositorioDatosCaja by lazy { DatosCajaManager(context) }
    val repositorioPrestamos: RepositorioPrestamosRoom by lazy { RepositorioPrestamosRoom(baseDatos) }
    val repositorioMovimientosCaja: RepositorioMovimientosCaja by lazy { RepositorioMovimientosCajaRoom(baseDatos) }
    val repositorioCustodiaEfectivo: RepositorioCustodiaEfectivoRoom by lazy { RepositorioCustodiaEfectivoRoom(baseDatos) }
    val repositorioArqueosCaja: RepositorioArqueosCajaRoom by lazy { RepositorioArqueosCajaRoom(baseDatos) }
    val repositorioAportes: RepositorioAportes by lazy { RepositorioAportesRoom(baseDatos) }
    val repositorioActividades: RepositorioActividadesRoom by lazy { RepositorioActividadesRoom(baseDatos) }
    val repositorioGrupos: RepositorioGruposRoom by lazy { RepositorioGruposRoom(baseDatos) }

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
        RegistrarCajaInicialUseCase(repositorioSocios, repositorioDatosCaja, configurarPinUseCase)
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
}
