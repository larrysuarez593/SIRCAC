package com.larrysuarez.sirca.sincronizacion.datos.remotos

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Programa la sincronización periódica y bajo demanda de cambios pendientes mediante WorkManager.
 */
class ProgramadorSincronizacion(context: Context) {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    private val restriccionesRed = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun programarPeriodica() {
        val request = PeriodicWorkRequestBuilder<SincronizarPendientesWorker>(15, TimeUnit.MINUTES)
            .setConstraints(restriccionesRed)
            .build()
        workManager.enqueueUniquePeriodicWork(
            NOMBRE_PERIODICA,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun sincronizarAhora() {
        val request = OneTimeWorkRequestBuilder<SincronizarPendientesWorker>()
            .setConstraints(restriccionesRed)
            .build()
        workManager.enqueueUniqueWork(
            NOMBRE_INMEDIATA,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        private const val NOMBRE_PERIODICA = "sirca_sync_periodica"
        private const val NOMBRE_INMEDIATA = "sirca_sync_inmediata"
    }
}
