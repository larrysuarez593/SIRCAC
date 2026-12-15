package com.larrysuarez.sirca.ui.dashboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

enum class DestinoPrincipal(
    val icono: ImageVector,
    val etiqueta: String
) {
    INICIO(iconoInicio(), "Inicio"),
    CREDITOS(iconoCreditos(), "Créditos"),
    AHORROS(iconoAhorros(), "Ahorros"),
    ACTIVIDADES(iconoActividades(), "Actividades"),
    CAJA(iconoCaja(), "Caja"),
    GESTION(iconoGestion(), "Gestión")
}

enum class SubpantallaCreditos(val titulo: String, val descripcion: String) {
    SOLICITUDES_COMITE("Solicitudes del comité", "Aprobar o rechazar solicitudes pendientes"),
    EXPEDIENTES_APROBADOS("Expedientes aprobados", "Validar expedientes para papeleo"),
    LISTOS_DESEMBOLSO("Créditos listos para desembolso", "Desembolsar créditos en papeleo"),
    REGISTRAR_PAGOS("Registrar pagos", "Cobrar cuotas de préstamos activos"),
    MIS_PRESTAMOS("Mis préstamos", "Consultar el estado de tus créditos"),
    SOLICITAR_CREDITO("Solicitar crédito", "Enviar una nueva solicitud de préstamo")
}

private fun iconoVector(nombre: String, pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black), pathBuilder = pathData)
    }.build()

private fun iconoInicio() = iconoVector("Inicio") {
    moveTo(10f, 20f); verticalLineTo(14f); horizontalLineTo(14f); verticalLineTo(20f)
    horizontalLineTo(19f); verticalLineTo(12f); horizontalLineTo(22f); lineTo(12f, 3f)
    lineTo(2f, 12f); horizontalLineTo(5f); verticalLineTo(20f); close()
}

private fun iconoCreditos() = iconoVector("Créditos") {
    moveTo(20f, 4f); horizontalLineTo(4f); curveTo(2.89f, 4f, 2f, 4.89f, 2f, 6f)
    verticalLineTo(18f); curveTo(2f, 19.11f, 2.89f, 20f, 4f, 20f); horizontalLineTo(20f)
    curveTo(21.11f, 20f, 22f, 19.11f, 22f, 18f); verticalLineTo(6f)
    curveTo(22f, 4.89f, 21.11f, 4f, 20f, 4f); close()
    moveTo(20f, 18f); horizontalLineTo(4f); verticalLineTo(12f); horizontalLineTo(20f); close()
    moveTo(20f, 8f); horizontalLineTo(4f); verticalLineTo(6f); horizontalLineTo(20f); close()
}

private fun iconoAhorros() = iconoVector("Ahorros") {
    moveTo(12f, 2f); lineTo(15.09f, 8.26f); lineTo(22f, 9.27f); lineTo(17f, 14.14f)
    lineTo(18.18f, 21.02f); lineTo(12f, 17.77f); lineTo(5.82f, 21.02f); lineTo(7f, 14.14f)
    lineTo(2f, 9.27f); lineTo(8.91f, 8.26f); close()
}

private fun iconoActividades() = iconoVector("Actividades") {
    moveTo(19f, 4f); horizontalLineTo(18f); verticalLineTo(2f); horizontalLineTo(16f); verticalLineTo(4f)
    horizontalLineTo(8f); verticalLineTo(2f); horizontalLineTo(6f); verticalLineTo(4f); horizontalLineTo(5f)
    curveTo(3.89f, 4f, 3f, 4.9f, 3f, 6f); verticalLineTo(20f); curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f)
    horizontalLineTo(19f); curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f); verticalLineTo(6f)
    curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f); close()
    moveTo(19f, 20f); horizontalLineTo(5f); verticalLineTo(10f); horizontalLineTo(19f); close()
}

private fun iconoCaja() = iconoVector("Caja") {
    moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(8f); horizontalLineTo(4f); close()
    moveTo(4f, 11f); horizontalLineTo(20f); verticalLineTo(13f); horizontalLineTo(4f); close()
    moveTo(4f, 16f); horizontalLineTo(14f); verticalLineTo(18f); horizontalLineTo(4f); close()
}

private fun iconoGestion() = iconoVector("Gestión") {
    moveTo(12f, 8f); curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f); curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f)
    curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f); curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f); close()
    moveTo(19.43f, 12.98f); lineTo(21.54f, 14.63f); lineTo(19.54f, 18.09f); lineTo(17.05f, 17.09f)
    lineTo(15.36f, 18.07f); lineTo(14.98f, 20.72f); horizontalLineTo(10.98f); lineTo(10.6f, 18.07f)
    lineTo(8.91f, 17.09f); lineTo(6.42f, 18.09f); lineTo(4.42f, 14.63f); lineTo(6.53f, 12.98f)
    verticalLineTo(11.02f); lineTo(4.42f, 9.37f); lineTo(6.42f, 5.91f); lineTo(8.91f, 6.91f)
    lineTo(10.6f, 5.93f); lineTo(10.98f, 3.28f); horizontalLineTo(14.98f); lineTo(15.36f, 5.93f)
    lineTo(17.05f, 6.91f); lineTo(19.54f, 5.91f); lineTo(21.54f, 9.37f); lineTo(19.43f, 11.02f); close()
}
