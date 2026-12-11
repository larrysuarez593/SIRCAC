# Documentación Técnica Exhaustiva - SIRCA (Parte 6 de 7)
## Capa de Presentación UI Jetpack Compose, Material 3, ViewModels y Exportación de Reportes

---

## 6.1 Diseño visual de la versión 1

La versión 1 usa componentes estándar de Material 3, con fondos sencillos, superficies opacas, tipografía legible y contraste suficiente para facilitar el uso en teléfonos de distintos tamaños. Las pantallas deben priorizar la claridad de la información financiera y mantener patrones de interacción consistentes.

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
- `proximoPago`: Identifica el vencimiento más cercano de los préstamos activos del socio en sesión. En la versión 1, el panel muestra la fecha del vencimiento.

### 2. Gestión de Créditos (`PrestamosViewModel.kt`)
Orquesta la lógica del ciclo de vida de los préstamos:
- **Exigencia de PIN por Monto Elevado**: Si un cobro o abono iguala o supera el umbral (`L 5,000.00`), el caso de uso exige confirmar nuevamente el PIN del custodio autenticado antes de invocar la transacción en Room.
- **Consulta personal de créditos**: El socio puede revisar sus solicitudes y préstamos, su estado, el monto solicitado y el saldo pendiente cuando el crédito fue desembolsado.
- **Registro de solicitudes**: Los cargos con permiso `GESTIONAR_PRESTAMOS` pueden registrar una solicitud para el socio autenticado, indicando monto y plazo en meses. El caso de uso valida el permiso antes de persistirla.
- **Bandeja del Comité de Crédito**: Los miembros con permiso `APROBAR_CREDITO` consultan las solicitudes pendientes, identifican al socio titular y emiten un voto con el monto propuesto. La interfaz muestra los votos recibidos y evita ofrecer el voto cuando el miembro actual ya participó; el dominio aplica el quórum de dos miembros distintos.
- **Validación de expedientes**: Los cargos con permiso `VALIDAR_EXPEDIENTE` consultan los créditos aprobados, identifican al socio titular y pueden confirmar su pase a `EN_PAPELEO`. La transición requiere confirmación explícita y el caso de uso vuelve a validar el permiso y el estado.
- **Desembolsos y cobros**: Los custodios con permiso `CUSTODIAR_EFECTIVO` revisan créditos en papeleo y registran pagos de préstamos. No pueden desembolsar por encima de su saldo disponible. El cobro aplica el pago primero a mora, luego a interés y después a capital, rechaza excedentes y solicita reautenticación por encima del umbral.
- **Custodia de efectivo**: Presidente, Vicepresidente y Tesorero registran el saldo físico inicial, ven su disponibilidad, cobran pagos y desembolsan solo hasta el saldo que tienen. Las transferencias entre directivos requieren confirmación del receptor; mientras están pendientes aparecen como efectivo en tránsito.
- **Arqueo de caja**: Los directivos y Fiscalización con permiso de reportes guardan el efectivo contado, saldo digital esperado y diferencia. El sistema pide observaciones cuando los saldos no coinciden y conserva el historial.

### 3. Administración de socios

La directiva registra socios y miembros de comités con documento, cargo y PIN inicial; puede cambiar cargos o desactivar/reactivar accesos. La política reserva los cargos administrativos al Presidente, evita duplicar Presidente, Vicepresidente o Tesorero activos, prohíbe cambiar el propio perfil y bloquea la baja o cambio de cargo de un custodio que aún tenga efectivo o transferencias pendientes.

---

## 6.3 Navegación inferior Material 3 (`AppNavigationBar.kt`)

`AppNavigationBar` usa el componente estándar `NavigationBar`, anclado al borde inferior y con los colores del tema. Los destinos mantienen el mismo orden y las etiquetas permanecen visibles.

```kotlin
@Composable
fun AppNavigationBar(
    destinoActual: Destino,
    onNavegar: (Destino) -> Unit,
    modifier: Modifier = Modifier,
    mostrarSocios: Boolean = false,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        NavigationBarItem(
            selected = destinoActual == Destino.DASHBOARD,
            onClick = { onNavegar(Destino.DASHBOARD) },
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("Inicio") }
        )
        if (mostrarSocios) {
            NavigationBarItem(
                selected = destinoActual == Destino.SOCIOS,
                onClick = { onNavegar(Destino.SOCIOS) },
                icon = { Icon(Icons.Default.Person, contentDescription = null) },
                label = { Text("Socios") }
            )
        }
        NavigationBarItem(
            selected = destinoActual == Destino.AHORROS,
            onClick = { onNavegar(Destino.AHORROS) },
            icon = { Icon(Icons.Default.Savings, contentDescription = null) },
            label = { Text("Ahorros") }
        )
        NavigationBarItem(
            selected = destinoActual == Destino.PRESTAMOS,
            onClick = { onNavegar(Destino.PRESTAMOS) },
            icon = { Icon(Icons.Default.Payments, contentDescription = null) },
            label = { Text("Créditos") }
        )
        NavigationBarItem(
            selected = destinoActual == Destino.AJUSTES,
            onClick = { onNavegar(Destino.AJUSTES) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Ajustes") }
        )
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
