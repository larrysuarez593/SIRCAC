# Capítulos SIRCAC: 01. Arquitectura General y Stack Tecnológico

---

## 1.1 Estructura Maestra de la Documentación

La especificación técnica del sistema **SIRCAC** (*Sistema de Información y Registro para Cajas Rurales*) se organiza en 8 capítulos temáticos estructurados y 2 registros de decisión arquitectónica (ADR):

| Capítulo | Dominio Técnico Cubierto |
| :--- | :--- |
| **01. Arquitectura y Stack** | Visión general, arquitectura multicapa, Java puro en dominio, inyección manual (`AppContainer`) y stack real. |
| **02. Reglas Financieras y Préstamos** | Amortización lineal, devengo de mora, prelación de cobros, quórum de créditos y custodia de efectivo. |
| **03. Permisos, PIN y Sesión** | Matriz RBAC (`PoliticaDeAcceso`), hashing PBKDF2 (`HashPin`), control de intentos y cierre por inactividad. |
| **04. Almacenamiento Local y Room** | Persistencia cifrada en Room con SQLCipher, DAOs, Entidades, Mappers y Migraciones (v1 a v14). |
| **05. Sincronización Offline-First** | Room local y sincronización remota por Supabase REST/Edge Functions, más respaldo/restauración local. |
| **06. Recibos y Exportaciones** | Generación de PDFs gráficos (`PdfDocument`), exportación CSV sanitizada contra inyección de fórmulas y WhatsApp API. |
| **07. Pruebas y Despliegue** | Suite de tests unitarios JVM, fakes en memoria, comandos de compilación y guía de puesta en marcha. |
| **08. Módulo de Actividades** | Gestión de eventos de recaudación (comida, rifas), cargos, pagos parciales, gastos y reparto de ganancias. |

---

## 1.2 Visión General del Sistema SIRCAC

**SIRCAC** es una plataforma de software diseñada para la administración financiera integral de **Cajas Rurales de Ahorro y Crédito** en comunidades urbanas y rurales de Honduras y América Latina.

### Desafíos Principales que Resuelve
1. **Operación Offline-First en Zonas Remotas**: La aplicación funciona al 100% sin conexión a internet. Todas las transacciones (aportes, desembolsos, cobranzas, arqueos y actividades) se persisten localmente con consistencia ACID en la base de datos Room cifrada con SQLCipher.
2. **Matemática Financiera Defensiva**: Elimina discrepancias por redondeo utilizando `BigDecimal` con `RoundingMode.HALF_UP` a 2 decimales. Implementa amortización lineal fija (flat), recargo progresivo por mora ($2\%$ sobre cuota vencida) y absorción automática de residuos en la última cuota para garantizar un cierre exacto en `L 0.00`.
3. **Seguridad Multi-nivel (RBAC)**: Distribuye responsabilidades entre la Directiva (Presidente, Vicepresidente, Tesorero), Comités (Crédito, Fiscalización) y Socios Comunes, protegiendo las operaciones críticas con PIN cifrado y quórum de aprobación.

---

## 1.3 Arquitectura de Software Real

El sistema adopta **Clean Architecture** estructurada en capas con desacoplamiento absoluto de la lógica de negocio frente al framework de Android.

### Diagrama de Capas y Dependencias

```mermaid
graph TD
    subgraph UI_Layer [Capa UI - 100% Kotlin + Jetpack Compose]
        COMP[Composables: DashboardScreen, LoginScreen, PrestamosScreen]
        VM[ViewModels + StateFlow]
    end

    subgraph DI_Layer [Inyección de Dependencias Manual]
        APP_CONT[AppContainer: Composition Root Singleton]
    end

    subgraph Domain_Layer [Capa Dominio & Core - 100% Java Puro]
        MODEL[Modelos: Socio, Prestamo, Aporte, ArqueoCaja, ActividadCaja]
        FINANZA[Matemática Financiera: ReglasCaja, CalculadoraCuota, ImputadorPago, DevengoMora]
        USECASE[Casos de Uso: RegistrarAporte, RealizarArqueo, SolicitarPrestamo, DesembolsarPrestamo]
        REPO_INT[Interfaces de Repositorio: RepositorioSocios, RepositorioPrestamos, etc.]
        SECURITY[Seguridad: PoliticaDeAcceso, HashPin, LimitadorIntentos]
    end

    subgraph Data_Layer [Capa Datos & Persistencia - Room + SQLCipher]
        ROOM[AppDatabase + DAOs + Mappers + Room Entities]
        SEC_MGR[AlmacenPreferenciasCifradas + ClaveSqlCipherCifrada]
    end

    COMP --> VM
    VM --> USECASE
    USECASE --> REPO_INT
    USECASE --> FINANZA
    USECASE --> SECURITY
    APP_CONT --> ROOM
    APP_CONT --> USECASE
    ROOM ..|> REPO_INT
```

### Principios Arquitectónicos Clave:
- **Núcleo de Dominio en Java Puro (`domain/` y `core/util/`)**: Totalmente libre de dependencias de Android (`android.*`, `androidx.*`, `Compose`, `Room`). Permite la reutilización directa del código de negocio en entornos de escritorio (JavaFX) o servidor web (Spring Boot). Ver [ADR 001](adr/001-nucleo-java-puro.md).
- **Inyección Manual de Dependencias (`AppContainer.kt`)**: No se utiliza Hilt ni Dagger. Se emplea un contenedor manual explícito (`AppContainer`) que instancia y conecta los repositorios, adaptadores de seguridad y casos de uso.
- **Unidirectional Data Flow (UDF)**: La interfaz de usuario emite eventos hacia los ViewModels, los cuales invocan casos de uso en Java y exponen el estado inmutable a través de `StateFlow`.

---

## 1.4 Stack Tecnológico

| Componente | Tecnología Seleccionada | Detalle / Versión |
| :--- | :--- | :--- |
| **Lenguaje Dominio/Core** | Java 17 / 21 Standard Edition | `domain/` y `core/util/` en `.java` puro |
| **Lenguaje UI/App** | Kotlin | `2.x` en `ui/` y `data/` |
| **SDK Android** | Android SDK | `minSdk = 24` (Android 7.0), `targetSdk = 37`, `compileSdk = 37` |
| **UI Framework** | Jetpack Compose | Material Design 3 (`androidx.compose.material3`) |
| **Inyección de Dependencias**| Manual DI (`AppContainer.kt`) | Contenedor centralizado `lazy` |
| **Base de Datos Local** | Room + SQLCipher | Base de datos relacional con cifrado AES-256 |
| **Sincronización remota** | Supabase REST/Edge Functions | Room conserva la operación offline; sin SDK de Supabase en Android |
| **Asincronía en UI** | Kotlin Coroutines & Flow | `StateFlow`, `SharedFlow`, `viewModelScope` |
| **Generación de Reportes** | Android Graphics & PDF | `android.graphics.pdf.PdfDocument`, CSV con BOM UTF-8 |

---

## 1.5 Modelos Principales de Dominio (`domain/model/`)

Todos los modelos de dominio están implementados en Java puro como clases inmutables con getters y constructores explícitos:

1. **`Socio.java`**: Identifica al miembro de la Caja Rural (datos personales, DNI, cargo y estado de activación).
2. **`Prestamo.java`**: Modela las solicitudes de crédito, aprobaciones, monto solicitado/aprobado, estado del préstamo, tabla de cuotas y saldos pendientes.
3. **`Aporte.java`**: Registra los ahorros u aportaciones de los socios.
4. **`ArqueoCaja.java`**: Modela la conciliación física de efectivo frente al saldo esperado en la caja.
5. **`MovimientoCaja.java`**: Libro diario de ingresos y egresos de caja.
6. **`ActividadCaja.java`**: Modela eventos de recaudación especial (comida, rifas, etc.).

---

## 1.6 Inyección de Dependencias y Control de Inactividad

### 1. Inyección Manual (`AppContainer.kt`)
La instanciación y cableado de dependencias se centraliza en `AppContainer.kt`:

```kotlin
class AppContainer(private val context: Context) {
    val gestorSesion: GestorSesion by lazy { GestorSesion() }
    val baseDatos: AppDatabase by lazy { AppDatabase.obtener(context) }
    val repositorioSocios: RepositorioSociosRoom by lazy { RepositorioSociosRoom(baseDatos.socioDao()) }
    val repositorioPrestamos: RepositorioPrestamosRoom by lazy { RepositorioPrestamosRoom(baseDatos) }
    val repositorioMovimientosCaja: RepositorioMovimientosCaja by lazy { RepositorioMovimientosCajaRoom(baseDatos) }
    val repositorioCustodiaEfectivo: RepositorioCustodiaEfectivoRoom by lazy { RepositorioCustodiaEfectivoRoom(baseDatos) }

    val registrarPagoPrestamoUseCase by lazy {
        RegistrarPagoPrestamoUseCase(
            repositorioPrestamos, repositorioSocios, gestorSesion,
            autenticarPinUseCase, DevengoMora(ReglasCaja.ESTANDAR), ImputadorPago()
        )
    }
}
```

### 2. Control de Inactividad de 5 Minutos (`MainActivity.kt`)
`MainActivity` monitorea la inactividad del usuario mediante `onUserInteraction()`:

```kotlin
override fun onUserInteraction() {
    super.onUserInteraction()
    ultimaActividad = SystemClock.elapsedRealtime()
}
```
Si transcurren 5 minutos ($300,000\text{ ms}$) sin interacción física con la pantalla, la sesión activa se destruye automáticamente redirigiendo a la pantalla de login.

---

[Anterior](README.md) | [Índice](README.md) | [Siguiente](02-reglas-financieras-y-prestamos.md)
