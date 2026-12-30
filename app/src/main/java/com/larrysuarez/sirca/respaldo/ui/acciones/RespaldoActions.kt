package com.larrysuarez.sirca.respaldo.ui.acciones

import com.larrysuarez.sirca.navegacion.MainActivity
import android.net.Uri
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.core.di.SIRCAApplication
import com.larrysuarez.sirca.data.local.backup.RespaldoDatosManager
import com.larrysuarez.sirca.acceso.seguridad.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.domain.comun.telemetria.NivelEvento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal fun MainActivity.exportarRespaldo(destino: Uri, contrasena: CharArray) {
    if (!puedeRespaldarDatos || procesandoRespaldo) {
        contrasena.fill('\u0000')
        return
    }
    procesandoRespaldo = true
    mensajeRespaldo = "Creando copia cifrada…"
    errorRespaldo = false
    lifecycleScope.launch {
        val errorMsg = ejecutarExportacionRespaldo(destino, contrasena)
        procesandoRespaldo = false
        procesarResultadoExportacion(errorMsg)
    }
}

private suspend fun MainActivity.ejecutarExportacionRespaldo(
    destino: Uri,
    contrasena: CharArray
): String? {
    val inicio = android.os.SystemClock.elapsedRealtime()
    return try {
    withContext(Dispatchers.IO) {
        RespaldoDatosManager.exportar(
            applicationContext,
            aplicacion.baseDatos,
            destino,
            contrasena,
            crearMetadatosRespaldo()
        )
    }
    aplicacion.registradorEventos.registrarConDuracion(
        NivelEvento.INFO,
        "respaldo",
        "Exportación de respaldo completada",
        android.os.SystemClock.elapsedRealtime() - inicio
    )
    null
} catch (exception: Exception) {
    contrasena.fill('\u0000')
    aplicacion.registradorEventos.registrar(NivelEvento.ERROR, "respaldo", "Falló la exportación de respaldo")
    exception.message ?: "Error inesperado"
}
}

private fun MainActivity.procesarResultadoExportacion(errorMsg: String?) {
    if (errorMsg == null) {
        mensajeRespaldo = "Copia creada. Consérvala junto con su contraseña."
        errorRespaldo = false
    } else {
        mensajeRespaldo = "No se pudo crear la copia: $errorMsg"
        errorRespaldo = true
    }
}

internal fun MainActivity.restaurarRespaldo(origen: Uri, contrasena: CharArray) {
    if (procesandoRespaldo || nombreSocio != null) {
        contrasena.fill('\u0000')
        return
    }
    procesandoRespaldo = true
    mensaje = "Validando y restaurando la copia…"
    mensajeEsExito = false
    lifecycleScope.launch {
        val errorMsg = ejecutarImportacionRespaldo(origen, contrasena)
        procesandoRespaldo = false
        procesarResultadoImportacion(errorMsg)
    }
}

private suspend fun MainActivity.ejecutarImportacionRespaldo(
    origen: Uri,
    contrasena: CharArray
): String? = try {
    withContext(Dispatchers.IO) {
        RespaldoDatosManager.importar(applicationContext, origen, contrasena)
    }
    aplicacion.registradorEventos.registrar(NivelEvento.INFO, "respaldo", "Restauración de respaldo completada")
    null
} catch (exception: Exception) {
    contrasena.fill('\u0000')
    aplicacion.registradorEventos.registrar(NivelEvento.ERROR, "respaldo", "Falló la restauración de respaldo")
    exception.message ?: "Error inesperado"
} finally {
    (application as SIRCAApplication).reiniciarContenedor()
}

private fun MainActivity.procesarResultadoImportacion(errorMsg: String?) {
    if (errorMsg == null) {
        mensaje = "Copia restaurada. Ya puedes iniciar sesión."
        mensajeEsExito = true
    } else {
        mensaje = "No se pudo restaurar la copia: $errorMsg"
        mensajeEsExito = false
    }
}

internal fun MainActivity.crearMetadatosRespaldo(): String {
    val caja = nombreCaja ?: throw IllegalStateException("No hay una caja activa")
    val datosCaja = aplicacion.repositorioDatosCaja.obtener()
        .orElseThrow { IllegalStateException("Faltan los datos institucionales de la caja") }
    val credenciales = RepositorioCredencialesPinCifrado(applicationContext)
    val hashes = JSONObject()
    aplicacion.repositorioSocios.listarPorCaja(caja).forEach { socio ->
        val hash = credenciales.obtenerHash(socio.id)
        if (hash != null) hashes.put(socio.id, hash)
    }
    val datos = JSONObject()
        .put("nombre", datosCaja.nombre)
        .put("rtn", datosCaja.rtn)
        .put("ubicacion", datosCaja.ubicacion)
        .put("telefono", datosCaja.telefono)
    return JSONObject()
        .put("version", 1)
        .put("datosCaja", datos)
        .put("hashesPin", hashes)
        .toString()
}
