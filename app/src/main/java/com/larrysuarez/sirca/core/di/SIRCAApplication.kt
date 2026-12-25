package com.larrysuarez.sirca.core.di

import android.app.Application
import com.larrysuarez.sirca.domain.comun.telemetria.NivelEvento

/** Android bootstrap; dependencias de la aplicación viven en [AppContainer]. */
class SIRCAApplication : Application() {
    @Volatile private var contenedor: AppContainer? = null

    val container: AppContainer
        get() = contenedor ?: synchronized(this) {
            contenedor ?: AppContainer(this).also { contenedor = it }
        }

    /** Descarta repositorios ligados a una base cerrada tras restaurar un respaldo. */
    fun reiniciarContenedor() = synchronized(this) { contenedor = null }

    override fun onCreate() {
        super.onCreate()
        container.programadorSincronizacion.programarPeriodica()
        val manejadorAnterior = Thread.getDefaultUncaughtExceptionHandler() ?: return
        Thread.setDefaultUncaughtExceptionHandler { hilo, error ->
            try {
                container.registradorEventos.registrar(
                    NivelEvento.ERROR,
                    "aplicacion",
                    "Excepción no controlada: ${error.javaClass.simpleName}"
                )
                container.registradorEventos.exportarJsonl()
            } finally {
                manejadorAnterior.uncaughtException(hilo, error)
            }
        }
    }
}
