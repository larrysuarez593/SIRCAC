package com.larrysuarez.sirca

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.larrysuarez.sirca.domain.finanzas.CalculadoraCuota
import com.larrysuarez.sirca.domain.finanzas.CalendarioPagos
import com.larrysuarez.sirca.domain.finanzas.ReglasCaja
import com.larrysuarez.sirca.domain.model.DatosCaja
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.ResumenActividad
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportadorReportes {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f

    fun exportarActividadesCsv(context: Context, resumenes: List<ResumenActividad>): File {
        val carpeta = File(context.cacheDir, "exportaciones").apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("No se pudo crear la carpeta de exportaciones")
        }
        val archivo = File(carpeta, "reporte_actividades.csv")
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        FileOutputStream(archivo).use { fos ->
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                val encabezados = listOf(
                    "Actividad", "Tipo", "Fecha", "Grupo", "Estado",
                    "Cargos (L)", "Recibido (L)", "Pendiente (L)", "Gastos (L)", "Resultado neto (L)"
                )
                writer.write(encabezados.joinToString(",") { celda(it) } + "\n")
                resumenes.forEach { resumen ->
                    val actividad = resumen.actividad
                    val fila = listOf(
                        actividad.nombre,
                        actividad.tipo.name,
                        formatoFecha.format(Date(actividad.fechaMillis)),
                        actividad.grupoResponsable,
                        actividad.estado.name,
                        resumen.totalCargos,
                        resumen.totalRecibido,
                        resumen.pendiente,
                        resumen.totalGastos,
                        resumen.resultadoNeto
                    )
                    writer.write(fila.joinToString(",") { celda(it) } + "\n")
                }
            }
        }
        return archivo
    }

    fun exportarMovimientosCsv(
        context: Context,
        movimientos: List<MovimientoCaja>,
        nombresSocios: Map<String, String>
    ): File = exportarMovimientosCsv(context.cacheDir, movimientos, nombresSocios)

    fun exportarMovimientosCsv(
        carpetaBase: File,
        movimientos: List<MovimientoCaja>,
        nombresSocios: Map<String, String>
    ): File {
        val carpeta = File(carpetaBase, "exportaciones").apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("No se pudo crear la carpeta de exportaciones")
        }
        val archivo = File(carpeta, "libro_diario.csv")
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        FileOutputStream(archivo).use { fos ->
            // Inyectar BOM UTF-8 para reconocimiento automático en MS Excel
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                val encabezados = listOf(
                    "ID Movimiento",
                    "Fecha",
                    "Tipo",
                    "Socio",
                    "Monto (L)",
                    "Préstamo",
                    "Registrado Por"
                )
                writer.write(encabezados.joinToString(",") { celda(it) } + "\n")

                movimientos.forEach { mov ->
                    val fecha = dateFormat.format(Date(mov.fechaMillis))
                    val socio = nombresSocios[mov.socioId] ?: mov.socioId
                    val fila = listOf(
                        mov.id,
                        fecha,
                        mov.tipo,
                        socio,
                        mov.monto.toString(),
                        mov.prestamoId,
                        mov.registradoPor
                    )
                    writer.write(fila.joinToString(",") { celda(it) } + "\n")
                }
            }
        }
        return archivo
    }

    private fun celda(v: String): String {
        val seguro = if (v.isNotEmpty() && v[0] in "=+-@") "'$v" else v
        return "\"" + seguro.replace("\"", "\"\"") + "\""
    }

    fun generarPdfPagare(
        context: Context,
        datosCaja: DatosCaja,
        prestamo: Prestamo,
        deudorNombre: String,
        deudorDni: String,
        fiadorNombre: String,
        fiadorDni: String
    ): File {
        val documento = PdfDocument()
        try {
            val pagina = documento.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            )
            val canvas = pagina.canvas
            val regular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val negrita = Paint(regular).apply {
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val titulo = Paint(negrita).apply { textSize = 18f }

            var y = 50f
            canvas.drawText(datosCaja.nombre, MARGIN, y, titulo)
            y += 20f
            listOf("RTN: ${datosCaja.rtn}", datosCaja.ubicacion, "Teléfono: ${datosCaja.telefono}")
                .forEach { texto ->
                    canvas.drawText(texto, MARGIN, y, regular)
                    y += 15f
                }
            y += 10f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, regular)
            y += 25f

            canvas.drawText("PAGARÉ LEGAL E INSTITUCIONAL", MARGIN, y, negrita)
            y += 20f

            val textoLegal = "Por este pagaré, el suscrito deudor $deudorNombre con DNI $deudorDni, " +
                "promete pagar incondicionalmente a la ${datosCaja.nombre} la cantidad de L ${prestamo.montoBase} " +
                "a un plazo de ${prestamo.plazoMeses} meses con una tasa global del 2%. " +
                "Firma como fiador solidario $fiadorNombre con DNI $fiadorDni."

            wrap(textoLegal, regular, PAGE_WIDTH - 2 * MARGIN).forEach { linea ->
                canvas.drawText(linea, MARGIN, y, regular)
                y += 15f
            }

            y += 20f
            canvas.drawText("TABLA DE AMORTIZACIÓN", MARGIN, y, negrita)
            y += 18f

            // Encabezados de Tabla
            val colX = floatArrayOf(MARGIN, MARGIN + 40f, MARGIN + 140f, MARGIN + 230f, MARGIN + 320f, MARGIN + 410f)
            canvas.drawText("N°", colX[0], y, negrita)
            canvas.drawText("Vencimiento", colX[1], y, negrita)
            canvas.drawText("Cuota (L)", colX[2], y, negrita)
            canvas.drawText("Interés (L)", colX[3], y, negrita)
            canvas.drawText("Capital (L)", colX[4], y, negrita)
            canvas.drawText("Saldo (L)", colX[5], y, negrita)
            y += 8f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, regular)
            y += 14f

            val calendario = CalendarioPagos(CalculadoraCuota(ReglasCaja.ESTANDAR))
            val fechaInicio = if (prestamo.fechaSolicitudMillis > 0L) prestamo.fechaSolicitudMillis else System.currentTimeMillis()
            val cuotas = calendario.tabla(prestamo.montoBase, prestamo.plazoMeses, fechaInicio)
            val df = DateFormat.getDateInstance(DateFormat.SHORT, Locale.Builder().setLanguage("es").setRegion("HN").build())

            cuotas.forEach { cuota ->
                val fechaStr = df.format(Date(cuota.vence))
                canvas.drawText("${cuota.numero}", colX[0], y, regular)
                canvas.drawText(fechaStr, colX[1], y, regular)
                canvas.drawText("${cuota.cuota}", colX[2], y, regular)
                canvas.drawText("${cuota.interes}", colX[3], y, regular)
                canvas.drawText("${cuota.capital}", colX[4], y, regular)
                canvas.drawText("${cuota.saldo}", colX[5], y, regular)
                y += 14f
            }

            y += 45f
            // Líneas de firma
            canvas.drawLine(MARGIN, y, MARGIN + 200f, y, regular)
            canvas.drawLine(MARGIN + 250f, y, PAGE_WIDTH - MARGIN, y, regular)
            y += 15f
            canvas.drawText("Firma del Deudor", MARGIN, y, regular)
            canvas.drawText("Firma del Fiador Solidario", MARGIN + 250f, y, regular)

            y += 45f
            canvas.drawLine(MARGIN, y, MARGIN + 200f, y, regular)
            canvas.drawLine(MARGIN + 250f, y, PAGE_WIDTH - MARGIN, y, regular)
            y += 15f
            canvas.drawText("Firma Presidente Caja", MARGIN, y, regular)
            canvas.drawText("Firma Tesorero Caja", MARGIN + 250f, y, regular)

            documento.finishPage(pagina)

            val carpeta = File(context.cacheDir, "reportes").apply {
                if (!exists() && !mkdirs()) throw IllegalStateException("No se pudo crear la carpeta de reportes")
            }
            val archivo = File(carpeta, "pagare-${prestamo.id}.pdf")
            FileOutputStream(archivo).use { documento.writeTo(it) }
            return archivo
        } finally {
            documento.close()
        }
    }

    private fun wrap(texto: String, paint: Paint, ancho: Float): List<String> {
        val resultado = mutableListOf<String>()
        var linea = StringBuilder()
        texto.split(Regex("\\s+")).forEach { palabra ->
            val candidata = if (linea.isEmpty()) palabra else "$linea $palabra"
            if (linea.isNotEmpty() && paint.measureText(candidata) > ancho) {
                resultado.add(linea.toString())
                linea = StringBuilder(palabra)
            } else {
                linea = StringBuilder(candidata)
            }
        }
        if (linea.isNotEmpty()) resultado.add(linea.toString())
        return resultado
    }

    fun obtenerUri(context: Context, archivo: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivo
        )
    }

    fun compartirArchivo(context: Context, archivo: File, mimeType: String, tituloChooser: String) {
        val uri = obtenerUri(context, archivo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, tituloChooser))
    }
}
