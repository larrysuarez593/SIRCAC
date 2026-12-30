package com.larrysuarez.sirca.reportes.ui.acciones

import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.reportes.exportacion.ExportadorCsv
import com.larrysuarez.sirca.reportes.exportacion.ExportadorReportes
import com.larrysuarez.sirca.reportes.exportacion.GeneradorReciboPagoPdf
import com.larrysuarez.sirca.navegacion.MainActivity
import com.larrysuarez.sirca.comun.telemetria.ui.acciones.registrarOperacionDiagnostico
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.compartirReciboPdf() {
        val archivo = ultimoPdfReciboGenerado ?: return
        GeneradorReciboPagoPdf.compartirPdf(this, archivo)
    }

internal fun MainActivity.compartirReciboWhatsApp() {
        val recibo = ultimoReciboGenerado ?: return
        GeneradorReciboPagoPdf.compartirWhatsApp(this, recibo)
    }

internal fun MainActivity.exportarLibroDiarioCsv() {
        val listaMovimientos = movimientos
        if (listaMovimientos.isEmpty()) return
        registrarOperacionDiagnostico("reporte-libro-diario") {
            val mapaNombres = sociosCaja.associate { it.id to it.nombre }
            val archivoCsv = ExportadorCsv.exportarMovimientos(this, listaMovimientos, mapaNombres)
            ExportadorReportes.compartirArchivo(this, archivoCsv, "text/csv", "Compartir Libro Diario (CSV)")
        }
    }

internal fun MainActivity.exportarReporteActividades(resumenes: List<ResumenActividad>) {
        if (!puedeGestionarActividades || resumenes.isEmpty()) return
        registrarOperacionDiagnostico("reporte-actividades") {
            val archivo = ExportadorCsv.exportarActividades(this, resumenes)
            ExportadorReportes.compartirArchivo(this, archivo, "text/csv", "Compartir Reporte de Actividades")
        }
    }

internal fun MainActivity.generarPagarePdf(prestamoId: String) {
        val cajaActiva = nombreCaja ?: return
        if (socioIdActivo == null) return
        val activity = this
        lifecycleScope.launch {
            val resultado = withContext(Dispatchers.IO) {
                val caja = aplicacion.repositorioDatosCaja.obtener().orElse(null)
                val prest = aplicacion.repositorioPrestamos.obtenerPorId(prestamoId).orElse(null)
                if (caja != null && prest != null && prest.nombreCaja.equals(cajaActiva, ignoreCase = true)) {
                    Pair(caja, prest)
                } else {
                    null
                }
            }
            if (resultado == null) return@launch
            val datosCaja = resultado.first
            val prestamo = resultado.second
            val socioDeudor = sociosCaja.firstOrNull { it.id == prestamo.socioId }
            if (socioDeudor == null) {
                mensaje = "No se pudo generar el pagaré: faltan los datos del deudor."
                return@launch
            }
            val deudorNombre = socioDeudor.nombre
            val deudorDni = socioDeudor.dni
            val archivoPagare = ExportadorReportes.generarPdfPagare(
                activity,
                datosCaja,
                prestamo,
                deudorNombre,
                deudorDni,
                "Fiador Asignado",
                "0000-0000-00000"
            )
            ExportadorReportes.compartirArchivo(activity, archivoPagare, "application/pdf", "Compartir Pagaré Legal")
        }
    }
