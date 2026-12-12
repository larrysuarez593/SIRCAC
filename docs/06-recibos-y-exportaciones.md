# Capítulos SIRCAC: 06. Recibos, Documentos y Exportaciones

---

## 6.1 Motor Gráfico de PDF (`PdfDocument`)

SIRCAC incluye un generador nativo de documentos PDF vectoriales (como pagarés institucionales) utilizando `android.graphics.pdf.PdfDocument`:
- Dibuja el membrete oficial de la Caja Rural (Nombre, RTN, Ubicación).
- Incorpora las cláusulas legales del préstamo y la tabla completa de amortización generada por `CalendarioPagos`.
- Dibuja líneas de firma para el deudor, fiador, presidente y tesorero.

---

## 6.2 Exportación CSV con BOM UTF-8 y Sanitización Defensiva

Para exportar libros contables a Microsoft Excel:
1. **BOM UTF-8 (`\uFEFF`)**: Garantiza la correcta lectura de tildes y caracteres latinos.
2. **Sanitización contra Inyección de Fórmulas (CSV Injection)**:
   ```kotlin
   private fun celda(v: String): String {
       val seguro = if (v.isNotEmpty() && v[0] in "=+-@") "'$v" else v
       return "\"" + seguro.replace("\"", "\"\"") + "\""
   }
   ```
   Si un campo inicia con `=`, `+`, `-` o `@`, se le antepone una comilla simple (`'`) para evitar la ejecución de fórmulas maliciosas.

---

## 6.3 Integración con WhatsApp

Formatea los datos del recibo en sintaxis Markdown y genera un `Intent` directo hacia la API `https://wa.me/504XXXXXXXX?text=...`, permitiendo enviar comprobantes por mensaje instantáneo.

---

[Anterior](05-sincronizacion-hibrida.md) | [Índice](README.md) | [Siguiente](07-pruebas-y-despliegue.md)
