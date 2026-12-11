# Documentación Técnica Exhaustiva - SIRCA (Parte 6 de 7)
## Capa de Presentación UI Jetpack Compose, Sistema de Diseño Glassmorphic, ViewModels y Exportación de Reportes

---

## 6.1 Sistema de Diseño Visual Personalizado ("Glassmorphism UI")

SIRCA implementa un lenguaje visual único basado en el estilo **Glassmorphism** (Efecto de cristal traslúcido, bordes luminosos y gradientes difusos) optimizado para pantallas OLED y modo claro.

### 1. Contenedor de Pantalla `GlassScreen` (`Glassmorphism.kt`)
`GlassScreen` es la tarjeta envolvente principal que gestiona el fondo dinámico y el renderizado de gráficos vectoriales mediante Canvas Compose.

```kotlin
@Composable
fun GlassScreen(
    modoClaro: Boolean = false,
    modoRendimiento: Boolean = false,
    content: @Composable () -> Unit
) {
    val esquema = remember(modoClaro) { if (modoClaro) GlassColorSchemeClaro else GlassColorScheme }
    val fondo = remember(modoClaro) {
        if (modoClaro) Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFDBEAFE), Color(0xFFEFF6FF)))
        else Brush.verticalGradient(listOf(Color.Black, Color.Black))
    }

    MaterialTheme(colorScheme = esquema) {
        CompositionLocalProvider(LocalContentColor provides esquema.onBackground) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fondo)
                    .then(
                        if (modoRendimiento) Modifier
                        else Modifier.drawBehind {
                            // Dibuja dos esferas radiales difusas en esquinas opuestas de la pantalla
                            val radio = size.minDimension * 0.75f
                            val esfera1 = Offset(size.width * 0.95f, size.height * 0.08f)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(color1.copy(alpha = alfa1), Color.Transparent), center = esfera1, radius = radio),
                                radius = radio, center = esfera1
                            )
                            val esfera2 = Offset(size.width * 0.05f, size.height * 0.85f)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(color2.copy(alpha = alfa2), Color.Transparent), center = esfera2, radius = radio),
                                radius = radio, center = esfera2
                            )
                        }
                    )
            ) { content() }
        }
    }
}
```

- **Optimizador para Dispositivos de Gama Baja (`modoRendimiento`)**: Al activarse (o al detectarse un dispositivo `isLowRamDevice()`), se omiten los cálculos de `drawBehind`, eliminando la sobrecarga en la GPU y manteniendo 60 FPS estables.
- **Paleta OLED Cero-Consumo**: En modo oscuro, el fondo utiliza negro puro (`Color(0xFF000000)`), permitiendo apagar los píxeles en pantallas OLED/AMOLED.

### 2. Tarjeta Traslúcida Reutilizable `GlassCard`
Encapsula la lógica de refracción de luz utilizando bordes lineales con opacidad adaptativa según la luminancia del fondo (`luminance() > 0.5f`).

---

## 6.2 Arquitectura de Estado Unidireccional en ViewModels (UDF & `StateFlow`)

Los ViewModels de SIRCA exponen estados inmutables mediante `StateFlow` derivados de los DAOs de Room y los Casos de Uso.

```
                  ┌──────────────────────────────┐
                  │    Room DAO / Event Flow     │
                  └──────────────┬───────────────┘
                                 │
                                 ▼
                  ┌──────────────────────────────┐
                  │ flatMapLatest / combine      │
                  └──────────────┬───────────────┘
                                 │
                                 ▼
                  ┌──────────────────────────────┐
                  │ StateFlow (SharingStarted)   │ ◄── Expone estado a Compose
                  └──────────────┬───────────────┘
                                 │
                                 ▼
                  ┌──────────────────────────────┐
                  │ UI Composable (collectAsState│
                  └──────────────────────────────┘
```

### 1. Panel Principal (`DashboardViewModel.kt`)
Combina en tiempo real métricas de múltiples fuentes:
- `estaConectado`: Monitorea el estado de la interfaz de red con `NetworkConnectivityObserver`.
- `saldoCaja`: Emisión reactiva del saldo total en efectivo.
- `totalPrestado`: Suma de cartera activa desembolsada.
- `proximoPago`: Identifica la cuota más cercana por vencer para el socio en sesión.

### 2. Gestión de Créditos (`PrestamosViewModel.kt`)
Orquesta la lógica del ciclo de vida de los préstamos:
- **Exigencia de PIN por Monto Elevado**: Si un cobro o abono iguala o supera el umbral configurado (`PIN_PAGO_MINIMO = L 5,000.00`), la función `registrarPagoCuota` exige obligatoriamente la confirmación del PIN de la directiva antes de invocar la transacción en Room.

---

## 6.3 Barra de Navegación Flotante (`AppNavigationBar.kt`)

`AppNavigationBar` implementa la barra de navegación inferior con un diseño suspendido sobre la pantalla.

```kotlin
@Composable
fun AppNavigationBar(
    destinoActual: Destino,
    onNavegar: (Destino) -> Unit,
    modifier: Modifier = Modifier,
    mostrarSocios: Boolean = false,
) {
    val formaFlotante = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = formaFlotante,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        ) {
            NavigationBar(containerColor = Color.Transparent, modifier = Modifier.height(100.dp)) {
                NavigationBarItem(selected = destinoActual == Destino.DASHBOARD, onClick = { onNavegar(Destino.DASHBOARD) }, icon = { Icon(Icons.Default.Home, "Inicio") }, label = { Text("Inicio") })
                if (mostrarSocios) {
                    NavigationBarItem(selected = destinoActual == Destino.SOCIOS, onClick = { onNavegar(Destino.SOCIOS) }, icon = { Icon(Icons.Default.Person, "Socios") }, label = { Text("Socios") })
                }
                NavigationBarItem(selected = destinoActual == Destino.AHORROS, onClick = { onNavegar(Destino.AHORROS) }, icon = { Icon(Icons.Default.Savings, "Ahorros") }, label = { Text("Ahorros") })
                NavigationBarItem(selected = destinoActual == Destino.PRESTAMOS, onClick = { onNavegar(Destino.PRESTAMOS) }, icon = { Icon(Icons.Default.Payments, "Créditos") }, label = { Text("Créditos") })
                NavigationBarItem(selected = destinoActual == Destino.AJUSTES, onClick = { onNavegar(Destino.AJUSTES) }, icon = { Icon(Icons.Default.Settings, "Ajustes") }, label = { Text("Ajustes") })
            }
        }
    }
}
```

- **Adaptación por Rol (`mostrarSocios`)**: Muestra 4 o 5 ítems de navegación según los permisos del usuario logueado.

---

## 6.4 Generación y Exportación de Documentos (`ExportadorReportes.kt`)

SIRCA incluye un motor nativo de renderizado gráfico de documentos PDF utilizando la API `android.graphics.pdf.PdfDocument` e impresión vectorial sobre Canvas.

### 1. Generación de Pagaré Legal Institucional (`generarPdfPagare`)
- Genera un documento en tamaño Estándar A4 ($595 \times 842 \text{ puntos}$).
- Dibuja el membrete oficial de la Caja Rural (Nombre, RTN, Ubicación y Teléfono guardados en `DatosCajaManager`).
- Redacta el texto legal vinculante incluyendo monto en lempiras, tasa fija del 2%, nombre y DNI del Deudor y del Fiador.
- **Anexo Automático**: Adjunta la tabla completa de amortización generada por `CalendarioPagos`.
- Dibuja líneas de firma para Deudor, Fiador, Presidente y Tesorero.

```kotlin
val doc = PdfDocument()
val pagina = doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, 1).create())
val c = pagina.canvas
// Renderizado vectorial de texto, tablas y líneas de firma
```

### 2. Exportación a CSV para Excel con BOM UTF-8 y Sanitización Defensiva (`exportarExcel`)
Exporta el libro diario de movimientos a un archivo `.csv`:
- **Inyección de BOM UTF-8 (`\uFEFF`)**: Garantiza que Microsoft Excel reconozca automáticamente la codificación UTF-8 sin corromper tildes ni la letra 'Ñ'.
- **Sanitización contra Inyección de Fórmulas (CSV Injection)**:
  ```kotlin
  private fun celda(v: String): String {
      val seguro = if (v.isNotEmpty() && v[0] in "=+-@") "'$v" else v
      return "\"" + seguro.replace("\"", "\"\"") + "\""
  }
  ```
  Si un texto ingresado inicia con `=`, `+`, `-` o `@`, se le antepone una comilla simple (`'`), impidiendo que Excel ejecute comandos o macros maliciosas al abrir el reporte.

### 3. Integración Nativa con WhatsApp (`compartirReciboWhatsApp`)
Formatea el texto del recibo en sintaxis Markdown de WhatsApp (negritas con `*`) e invoca mediante un `Intent` directo la API web `https://wa.me/504XXXXXXXX?text=...`, permitiendo enviar comprobantes al instante a los socios.

---
*Fin de la Parte 6. Continúa en la Parte 7: Estrategia de Pruebas Unitarias, Cobertura y Guía de Despliegue en Producción.*
