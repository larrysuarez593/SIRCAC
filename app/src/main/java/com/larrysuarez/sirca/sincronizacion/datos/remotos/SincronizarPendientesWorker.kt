package com.larrysuarez.sirca.sincronizacion.datos.remotos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.larrysuarez.sirca.core.di.SIRCAApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Worker de WorkManager que ejecuta la sincronización de cambios pendientes con Supabase.
 */
class SincronizarPendientesWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val app = applicationContext as SIRCAApplication
            app.container.sincronizarPendientesUseCase.ejecutar()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
