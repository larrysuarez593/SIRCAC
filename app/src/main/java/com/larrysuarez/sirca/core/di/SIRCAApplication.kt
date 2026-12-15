package com.larrysuarez.sirca.core.di

import android.app.Application
import com.larrysuarez.sirca.domain.telemetry.NivelEvento

/** Android bootstrap; dependencias de la aplicación viven en [AppContainer]. */
class SIRCAApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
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
