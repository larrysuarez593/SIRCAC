package com.larrysuarez.sirca

import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.reportes.exportacion.ExportadorCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExportadorReportesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun exportaMovimientosCsvConBomUtf8YProteccionContraInyeccionDeFormulas() {
        val movPago = MovimientoCaja.pagoCuota(
            "SOCIO-001",
            "Caja Esperanza",
            Dinero.de("1020.00"),
            "P-101",
            "=Cmd|' /C calc'!A1", // Intento de inyección de fórmula
            1767225600000L
        )

        val baseDir = tempFolder.newFolder()
        val nombresSocios = mapOf("SOCIO-001" to "+Juan Pérez")
        val archivo = ExportadorCsv.exportarMovimientos(baseDir, listOf(movPago), nombresSocios)

        assertTrue(archivo.exists())
        val bytes = archivo.readBytes()

        // Verificar inyección del BOM UTF-8 (0xEF, 0xBB, 0xBF)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])

        val contenido = archivo.readText(Charsets.UTF_8)
        assertTrue(contenido.contains("\"ID Movimiento\",\"Fecha\",\"Tipo\",\"Socio\",\"Monto (L)\",\"Préstamo\",\"Registrado Por\""))
        // Verificar sanitización contra inyección de fórmulas: los valores que inician con + o = deben llevar '
        assertTrue(contenido.contains("\"'+Juan Pérez\""))
        assertTrue(contenido.contains("\"'=Cmd|' /C calc'!A1\""))
        assertTrue(contenido.contains("\"1020.00\""))
    }

    @Test
    fun exportaActividadesCsvConCompensadoYSanitizacion() {
        val actividad = ActividadCaja(
            "act-1", "Caja Esperanza", "=Feria", ActividadCaja.Tipo.COMIDA,
            "", 1767225600000L, "+Grupo", ActividadCaja.AsignacionGrupo.MANUAL,
            ActividadCaja.Estado.ABIERTA, "pres-1", 1767225600000L, "100.00"
        )
        val resumen = ResumenActividad(
            actividad, "3000.00", "700.00", "300.00", "1000.00", "2000.00", "2000.00"
        )
        val baseDir = tempFolder.newFolder()
        val archivo = ExportadorCsv.exportarActividades(baseDir, listOf(resumen))

        assertTrue(archivo.exists())
        val contenido = archivo.readText(Charsets.UTF_8)
        assertTrue(contenido.contains("\"Compensado (L)\""))
        assertTrue(contenido.contains("\"'=Feria\""))
        assertTrue(contenido.contains("\"'+Grupo\""))
        assertTrue(contenido.contains("\"2000.00\""))
    }

    @Test
    fun neutralizaFormulasConEspacioOSaltoInicialYConservaNegativos() {
        val actividad = ActividadCaja(
            "act-2", "Caja Esperanza", " =CMD|' /C calc'!A1", ActividadCaja.Tipo.COMIDA,
            "", 1767225600000L, "\n=SUM(A1:A2)", ActividadCaja.AsignacionGrupo.MANUAL,
            ActividadCaja.Estado.ABIERTA, "pres-1", 1767225600000L, "50.00"
        )
        val resumen = ResumenActividad(
            actividad, "100.00", "50.00", "0.00", "50.00", "150.00", "-50.00"
        )
        val baseDir = tempFolder.newFolder()
        val archivo = ExportadorCsv.exportarActividades(baseDir, listOf(resumen))

        val contenido = archivo.readText(Charsets.UTF_8)
        assertTrue(contenido.contains("\"' =CMD|' /C calc'!A1\""))
        assertTrue(contenido.contains("\"'\n=SUM(A1:A2)\""))
        assertTrue(contenido.contains("\"-50.00\""))
    }
}
