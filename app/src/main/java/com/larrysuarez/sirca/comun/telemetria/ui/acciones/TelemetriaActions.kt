package com.larrysuarez.sirca.comun.telemetria.ui.acciones

import com.larrysuarez.sirca.navegacion.MainActivity
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.comun.telemetria.NivelEvento
import com.larrysuarez.sirca.reportes.exportacion.ExportadorReportes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun MainActivity.exportarLogsDiagnostico() {
    if (!puedeRespaldarDatos) return
    val inicio = SystemClock.elapsedRealtime()
    aplicacion.registradorEventos.registrar(NivelEvento.INFO, "diagnostico", "Exportación de logs solicitada")
    lifecycleScope.launch {
        val archivo = prepararArchivoDiagnostico(inicio)
        if (archivo == null) mostrarErrorExportacionDiagnostico()
        else compartirArchivoDiagnostico(archivo)
    }
}

private suspend fun MainActivity.prepararArchivoDiagnostico(inicio: Long): File? = try {
    withContext(Dispatchers.IO) {
        aplicacion.registradorEventos.registrarConDuracion(
            NivelEvento.INFO,
            "diagnostico",
            "Exportación de logs preparada",
            SystemClock.elapsedRealtime() - inicio
        )
        val eventos = aplicacion.registradorEventos.exportarJsonl()
        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: "desconocida"
        File(cacheDir, "diagnostico/sirca-diagnostico.txt").apply {
            parentFile?.mkdirs()
            writeText(contenidoDiagnostico(version, eventos), Charsets.UTF_8)
        }
    }
} catch (exception: Exception) {
    aplicacion.registradorEventos.registrar(
        NivelEvento.ERROR,
        "diagnostico",
        "No se pudo preparar el archivo de diagnóstico"
    )
    null
}

private fun contenidoDiagnostico(version: String, eventos: String): String =
    "SIRCAC $version\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
        "Dispositivo ${Build.MODEL}\n\nEventos JSONL:\n$eventos"

private fun MainActivity.compartirArchivoDiagnostico(archivo: File) {
    try {
        ExportadorReportes.compartirArchivo(this, archivo, "text/plain", "Compartir diagnóstico SIRCAC")
    } catch (exception: Exception) {
        mostrarErrorExportacionDiagnostico()
    }
}

private fun MainActivity.mostrarErrorExportacionDiagnostico() {
    Toast.makeText(this, "No se pudo exportar el diagnóstico.", Toast.LENGTH_LONG).show()
}

internal inline fun MainActivity.registrarOperacionDiagnostico(modulo: String, operacion: () -> Unit) {
    val inicio = SystemClock.elapsedRealtime()
    try {
        operacion()
        aplicacion.registradorEventos.registrarConDuracion(
            NivelEvento.INFO,
            modulo,
            "Operación completada",
            SystemClock.elapsedRealtime() - inicio
        )
    } catch (exception: Exception) {
        aplicacion.registradorEventos.registrar(NivelEvento.ERROR, modulo, "Falló una operación")
        throw exception
    }
}
