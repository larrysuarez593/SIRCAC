@file:Suppress("DEPRECATION")

package com.larrysuarez.sirca.reportes.exportacion

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date
import java.util.Locale

object GeneradorReciboPagoPdf {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f

    fun crear(context: Context, recibo: ReciboPago): File {
        val documento = PdfDocument()
        try {
            val pagina = documento.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            )
            val regular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val negrita = Paint(regular).apply {
                textSize = 16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val titulo = Paint(negrita).apply { textSize = 21f }

            var y = 58f
            y = dibujarEncabezado(pagina.canvas, recibo, y, regular, negrita, titulo)
            y = dibujarDetalles(pagina.canvas, recibo, y, regular, negrita)
            dibujarFirmasYPie(pagina.canvas, recibo, y, regular)
            documento.finishPage(pagina)

            return escribirArchivo(context, documento, recibo.numero)
        } finally {
            documento.close()
        }
    }

    private fun dibujarEncabezado(
        canvas: Canvas,
        recibo: ReciboPago,
        startY: Float,
        regular: Paint,
        negrita: Paint,
        titulo: Paint
    ): Float {
        var y = startY
        canvas.drawText("${recibo.caja.nombre}", MARGIN, y, titulo)
        y += 22f
        listOf("RTN: ${recibo.caja.rtn}", recibo.caja.ubicacion, "Teléfono: ${com.larrysuarez.sirca.comun.util.formatearTelefono(recibo.caja.telefono)}")
            .forEach { texto ->
                wrap(texto, regular, PAGE_WIDTH - 2 * MARGIN).forEach { linea ->
                    canvas.drawText(linea, MARGIN, y, regular)
                    y += 17f
                }
            }
        y += 13f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, regular)
        y += 34f
        canvas.drawText("RECIBO DE PAGO DE PRÉSTAMO", MARGIN, y, negrita)
        return y + 27f
    }

    private fun dibujarDetalles(
        canvas: Canvas,
        recibo: ReciboPago,
        startY: Float,
        regular: Paint,
        negrita: Paint
    ): Float {
        var y = startY
        val fecha = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale("es", "HN"))
            .format(Date(recibo.fechaMillis))
        val filas = listOf(
            "Recibo: ${recibo.numero}",
            "Fecha: $fecha",
            "Socio: ${recibo.socio}",
            "Documento: ${com.larrysuarez.sirca.comun.util.formatearDni(recibo.dniSocio)}",
            "Préstamo: ${recibo.prestamoId}",
            "Recibió el efectivo: ${recibo.custodio}"
        )
        filas.forEach { texto ->
            wrap(texto, regular, PAGE_WIDTH - 2 * MARGIN).forEach { linea ->
                canvas.drawText(linea, MARGIN, y, regular)
                y += 19f
            }
        }
        y += 12f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, regular)
        y += 31f
        canvas.drawText("Monto recibido: L ${recibo.montoRecibido}", MARGIN, y, negrita)
        y += 28f
        canvas.drawText("Aplicación del pago", MARGIN, y, negrita)
        y += 23f
        listOf(
            "Mora: L ${recibo.aplicadoMora}",
            "Interés: L ${recibo.aplicadoInteres}",
            "Capital: L ${recibo.aplicadoCapital}",
            "Saldo de capital después del pago: L ${recibo.saldoCapital}"
        ).forEach { texto ->
            canvas.drawText(texto, MARGIN, y, regular)
            y += 20f
        }
        return y
    }

    private fun dibujarFirmasYPie(
        canvas: Canvas,
        recibo: ReciboPago,
        startY: Float,
        regular: Paint
    ) {
        var y = startY + 22f
        wrap(
            "Este comprobante documenta el pago registrado en el sistema de la caja rural.",
            regular,
            PAGE_WIDTH - 2 * MARGIN
        ).forEach { linea ->
            canvas.drawText(linea, MARGIN, y, regular)
            y += 18f
        }
        y += 65f
        canvas.drawLine(MARGIN, y, 250f, y, regular)
        canvas.drawLine(345f, y, PAGE_WIDTH - MARGIN, y, regular)
        y += 18f
        canvas.drawText("Firma del socio", MARGIN, y, regular)
        canvas.drawText("Firma del custodio", 345f, y, regular)
        y += 35f
        canvas.drawText("Caja: ${recibo.caja.nombre}", MARGIN, y, regular)
    }

    private fun escribirArchivo(context: Context, documento: PdfDocument, numeroRecibo: String): File {
        val carpeta = File(context.cacheDir, "recibos").apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("No se pudo crear la carpeta de recibos")
        }
        val numeroSeguro = numeroRecibo.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64).ifEmpty { "documento" }
        val archivo = File(carpeta, "recibo-$numeroSeguro.pdf")
        FileOutputStream(archivo).use { documento.writeTo(it) }
        return archivo
    }

    fun obtenerUri(context: Context, archivoPdf: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivoPdf
        )
    }

    fun compartirPdf(context: Context, archivoPdf: File) {
        val uri = obtenerUri(context, archivoPdf)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir Recibo PDF"))
    }

    fun compartirWhatsApp(context: Context, recibo: ReciboPago, telefono: String? = null) {
        val texto = construirTextoWhatsApp(recibo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
            if (!telefono.isNullOrBlank()) {
                val numLimpio = telefono.replace(Regex("[^0-9]"), "")
                putExtra("jid", "$numLimpio@s.whatsapp.net")
            }
        }
        try {
            intent.setPackage("com.whatsapp")
            context.startActivity(intent)
        } catch (_: Exception) {
            val chooser = Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, texto)
            }, "Compartir Recibo")
            context.startActivity(chooser)
        }
    }

    private fun construirTextoWhatsApp(recibo: ReciboPago): String = """
        *${recibo.caja.nombre}*
        *Comprobante de Pago*
        
        *Recibo N°:* ${recibo.numero}
        *Socio:* ${recibo.socio}
        *DNI:* ${com.larrysuarez.sirca.comun.util.formatearDni(recibo.dniSocio)}
        *Monto Recibido:* L ${recibo.montoRecibido}
        
        *Detalle:*
        • Mora: L ${recibo.aplicadoMora}
        • Interés: L ${recibo.aplicadoInteres}
        • Capital: L ${recibo.aplicadoCapital}
        
        *Saldo Capital Restante:* L ${recibo.saldoCapital}
        
        _Gracias por mantener su crédito al día._
    """.trimIndent()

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
}
