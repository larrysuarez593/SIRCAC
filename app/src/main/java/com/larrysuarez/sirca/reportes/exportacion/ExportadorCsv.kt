package com.larrysuarez.sirca.reportes.exportacion

import android.content.Context
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportadorCsv {
    private val FORMULA_INICIAL = setOf('=', '+', '-', '@', '\t', '\r', '\n')
    private val NUMERO_NEGATIVO = Regex("-\\d+(\\.\\d+)?")

    fun exportarActividades(context: Context, resumenes: List<ResumenActividad>): File {
        return exportarActividades(context.cacheDir, resumenes)
    }

    fun exportarActividades(carpetaBase: File, resumenes: List<ResumenActividad>): File {
        return escribir(carpetaBase, "reporte_actividades.csv",
            listOf("Actividad", "Tipo", "Fecha", "Grupo", "Estado", "Cargos (L)",
                "Recibido (L)", "Compensado (L)", "Pendiente (L)", "Gastos (L)", "Resultado neto (L)"),
            resumenes.map { resumen ->
                val actividad = resumen.actividad
                listOf(actividad.nombre, actividad.tipo.name,
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .format(Date(actividad.fechaMillis)), actividad.grupoResponsable,
                    actividad.estado.name, resumen.totalCargos, resumen.totalRecibido,
                    resumen.totalCompensado, resumen.pendiente, resumen.totalGastos,
                    resumen.resultadoNeto)
            })
    }

    fun exportarMovimientos(context: Context, movimientos: List<MovimientoCaja>,
                            nombresSocios: Map<String, String>): File {
        return exportarMovimientos(context.cacheDir, movimientos, nombresSocios)
    }

    fun exportarMovimientos(carpetaBase: File, movimientos: List<MovimientoCaja>,
                            nombresSocios: Map<String, String>): File {
        val fecha = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val filas = movimientos.map { movimiento ->
            listOf(movimiento.id, fecha.format(Date(movimiento.fechaMillis)), movimiento.tipo,
                nombresSocios[movimiento.socioId] ?: movimiento.socioId,
                movimiento.monto.toString(), movimiento.prestamoId.orEmpty(), movimiento.registradoPor)
        }
        return escribir(carpetaBase, "libro_diario.csv",
            listOf("ID Movimiento", "Fecha", "Tipo", "Socio", "Monto (L)", "Préstamo", "Registrado Por"),
            filas)
    }

    private fun escribir(carpetaBase: File, nombre: String, encabezados: List<String>,
                         filas: List<List<String?>>): File {
        val carpeta = File(carpetaBase, "exportaciones")
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw IllegalStateException("No se pudo crear la carpeta de exportaciones")
        }
        val archivo = File(carpeta, nombre)
        FileOutputStream(archivo).use { salida ->
            salida.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(salida, StandardCharsets.UTF_8).use { writer ->
                writer.appendLine(encabezados.joinToString(",") { celda(it) })
                filas.forEach { fila -> writer.appendLine(fila.joinToString(",") { celda(it) }) }
            }
        }
        return archivo
    }

    private fun celda(valor: String?): String {
        val texto = valor.orEmpty()
        val primerNoEspacio = texto.trimStart().firstOrNull()
        val esFormula = (texto.firstOrNull() in FORMULA_INICIAL || primerNoEspacio in FORMULA_INICIAL)
            && !NUMERO_NEGATIVO.matches(texto.trim())
        val seguro = if (esFormula) "'$texto" else texto
        return "\"${seguro.replace("\"", "\"\"")}\""
    }
}
