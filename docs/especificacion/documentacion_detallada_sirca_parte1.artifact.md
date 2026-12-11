# Documentación Técnica Exhaustiva - SIRCA (Parte 1 de 7)
## Arquitectura General, Estructura del Proyecto, Módulo Core y Configuración Base

---

## Plan de Entregas de la Documentación Completa

Para garantizar el máximo nivel de detalle técnico, la documentación completa del sistema **SIRCA** se ha estructurado en 7 entregas temáticas:

| Entrega | Dominio Técnico Cubierto | Estado |
| :--- | :--- | :--- |
| **Parte 1** | Visión Global, Arquitectura Multi-módulo, Stack Tecnológico, Módulo `:domain` y Núcleo `:app` (DI, App, MainActivity, Inactividad). | **Actual** |
| **Parte 2** | Reglas Financieras de Negocio: Amortización, Calendario de Pagos, Devengo de Mora, Imputación y Prelación de Cobro. | Siguiente |
| **Parte 3** | Matriz de Seguridad y Autorización RBAC, Hashing de PIN (PBKDF2/SHA-256), Control de Intentos y Autenticación Biométrica. | Pendiente |
| **Parte 4** | Capa de Persistencia Local: Base de Datos Room (`AppDatabase`), Entidades, DAOs, Mappers y Migraciones de Esquema (v1 a v14). | Pendiente |
| **Parte 5** | Arquitectura Offline-First y Sincronización Remota con Supabase, WorkManager, Respaldo/Restauración (`BackupManager`) y Actualizador OTA. | Pendiente |
| **Parte 6** | Capa de Presentación (Jetpack Compose, Design System Glassmorphism, ViewModels, Navegación Flotante `AppNavigationBar` y Exportador de Reportes). | Pendiente |
| **Parte 7** | Suite de Pruebas Unitarias (Dominio, Mapeadores y ViewModels con Fakes), Calidad de Código y Guía de Despliegue en Producción. | Pendiente |

---

## 1.1 Visión General del Sistema SIRCA

**SIRCA** (*Sistema de Información y Registro para Cajas Rurales*) es una plataforma móvil nativa desarrollada para la administración financiera integral de **Cajas Rurales de Ahorro y Crédito** en áreas urbanas y rurales (diseñada específicamente para el contexto de Honduras y América Latina).

### Problema Central que Resuelve
1. **Operación en Zonas con Conectividad Limitada o Nula**: Muchas cajas rurales operan en zonas remotas sin acceso continuo a internet. SIRCA adopta un enfoque **Offline-First**, permitiendo que todas las transacciones (aportes, desembolsos, pagos de cuotas, arqueos) se registren localmente con consistencia ACID y se sincronicen automáticamente con la nube cuando haya red disponible.
2. **Control Financiero Riguroso**: Previene inconsistencias contables mediante el cálculo automático de amortizaciones de cuota fija, tasas de mora progresivas, prelación en la distribución de abonos (Mora $\rightarrow$ Interés $\rightarrow$ Capital) y arqueos físicos de caja.
3. **Seguridad Multi-nivel y Control de Roles (RBAC)**: Protege las operaciones sensibles distribuyendo los permisos entre la directiva (Presidente, Vicepresidente, Tesorero), comités (Crédito, Fiscalización) y socios comunes.

---

## 1.2 Arquitectura de Software

El proyecto SIRCA está implementado bajo los principios de **Clean Architecture** (Arquitectura Limpia) y la guía oficial de arquitectura de Android, utilizando una estructura **multi-módulo en Gradle**.

### Diagrama de Dependencias y Capas

```mermaid
graph TD
    subgraph AppModule [Módulo :app - Android Platform]
        UI[Capa UI: Jetpack Compose + Glassmorphism]
        VM[Capa Presentation: ViewModels + StateFlow]
        DATA[Capa Data: Room DB + Repositories Impl + Supabase SDK]
        DI[Capa Core: Inyección Hilt + Workers]
    end

    subgraph DomainModule [Módulo :domain - Kotlin Puro]
        MODEL[Modelos de Dominio: Socio, Prestamo, Aporte, Arqueo]
        FINANZA[Matemática Financiera: CalendarioPagos, Imputador, Devengo]
        USECASE[Casos de Uso: RegistrarAporte, RealizarArqueo, IniciarSesion]
        REPO_INT[Interfaces de Repositorios]
        SEG_RULES[Reglas RBAC & PoliticaDeAcceso]
    end

    UI --> VM
    VM --> USECASE
    USECASE --> REPO_INT
    USECASE --> FINANZA
    USECASE --> SEG_RULES
    DATA ..-> REPO_INT
    DATA --> MODEL
    DI --> DATA
    DI --> USECASE
```

### Principios Arquitectónicos Clave:
- **Aislamiento del Dominio (`:domain`)**: El módulo `:domain` es un módulo Kotlin JVM puro sin dependencias de la biblioteca de Android (`android.*`). Esto garantiza que la matemática financiera, las reglas de morosidad y las políticas de acceso sean 100% testeables en JVM sin necesidad de emuladores.
- **Inversión de Control (IoC) y Dagger Hilt**: Las capas superiores de UI y ViewModels solo dependen de interfaces del dominio (`SocioRepository`, `PrestamoRepository`). Hilt proporciona las implementaciones concretas (`SocioRepositoryImpl`, `PrestamoRepositoryImpl`) en el módulo `:app`.
- **Unidirectional Data Flow (UDF)**: La UI emite eventos hacia los `ViewModels`, los cuales ejecutan casos de uso y exponen el estado inmutable de la pantalla mediante `StateFlow` o `mutableStateOf`.

---

## 1.3 Stack Tecnológico

| Componente | Tecnología Seleccionada | Versión / Detalle |
| :--- | :--- | :--- |
| **Lenguaje** | Kotlin | `2.x` con KSP (`Google KSP`) |
| **SDK Objetivos** | Android SDK | `minSdk = 24` (Android 7.0), `targetSdk = 37`, `compileSdk = 37` |
| **UI Framework** | Jetpack Compose | Material Design 3 (`androidx.compose.material3`) + Material Icons Extended |
| **Diseño Visual** | Custom Glassmorphism UI | Efectos de desenfoque, traslucidez y degradados dinámicos |
| **Inyección de Dependencias**| Google Hilt | `@HiltAndroidApp`, `@AndroidEntryPoint`, Módulos Hilt Singleton |
| **Base de Datos Local** | Room Database | Versión 14, soporte para migraciones automáticas y manuales |
| **Backend & Cloud Sync** | Supabase | Supabase Kotlin SDK (`Auth`, `Postgrest`, `Storage`) con Ktor HTTP Client |
| **Asincronía & Reactividad**| Kotlin Coroutines & Flows | `StateFlow`, `SharedFlow`, `viewModelScope` |
| **Tareas en Segundo Plano** | AndroidX WorkManager | `SincronizacionWorker`, `AlertasVencimientoWorker` con restricciones de red |
| **Autenticación Biométrica**| AndroidX Biometric | Autenticación mediante huella dactilar / reconocimiento facial del sistema |
| **Generación de Reportes** | Android Graphics & PDF | `android.graphics.pdf.PdfDocument`, exportación CSV con BOM UTF-8 |

---

## 1.4 Módulo `:domain` - El Núcleo de Negocio

El módulo `:domain` contiene la definición de todas las entidades, enumeraciones y abstracciones que modelan el negocio de la Caja Rural.

### Modelos de Dominio Clave (`domain/model/`)

1. **`Socio`**: Representa al miembro de la caja rural.
   - Campos: `id`, `dni`, `nombre`, `telefono`, `cargo` (`Cargo`), `nombreCaja`, `pinHash`, `pinSalt`, `activo`, `creadoEn`, `actualizadoEn`, `eliminado`, `estadoSync`.
2. **`Prestamo`**: Representa un crédito concedido o solicitado.
   - Campos: `id`, `socioId`, `nombreCaja`, `montoSolicitado`, `montoAprobado`, `plazoMeses`, `fechaSolicitud`, `fechaAprobacion`, `fechaRechazo`, `fechaDesembolso`, `estado` (`EstadoPrestamo`), `saldoPendiente`, `observaciones`, `registradoPor`, `aprobadoPor`, `desembolsadoPor`, `tipoPrestamo` (`TipoPrestamo`), `otorgadoFueraDeApp`, `numeroContrato`, `fiadorId`, `proximoVencimiento`, `moraPendiente`, `interesPendiente`, `aprobaciones`, `actualizadoEn`, `eliminado`, `estadoSync`.
3. **`Aporte`**: Representa un depósito de ahorro o aportación voluntaria/obligatoria.
   - Campos: `id`, `socioId`, `nombreCaja`, `monto`, `tipo` (`TipoAporte`), `fecha`, `observaciones`, `registradoPor`, `actualizadoEn`, `eliminado`, `estadoSync`.
4. **`Arqueo`**: Representa la conciliación física de efectivo frente al saldo esperado en caja.
   - Campos: `id`, `fecha`, `tesoreroId`, `fiscalizadorId`, `nombreCaja`, `saldoInicial`, `ingresosEfectivo`, `egresosEfectivo`, `saldoDigitalEsperado`, `efectivoFisicoContado`, `diferencia`, `observaciones`, `actualizadoEn`, `eliminado`, `estadoSync`.
5. **`MovimientoCaja`**: Asiento contable del libro diario (ingresos y egresos).
   - Campos: `id`, `socioId`, `nombreCaja`, `monto`, `tipo` (`TipoMovimientoCaja`), `referenciaId`, `fecha`, `actualizadoEn`, `eliminado`, `estadoSync`.

---

## 1.5 Módulo `:app` - Infraestructura, DI y Control de Sesión

El módulo `:app` encapsula la implementación específica de Android, la inyección de dependencias con Hilt y la orquestación del ciclo de vida de la aplicación.

### 1. Inicialización de la Aplicación (`SircaApp.kt`)
Annotada con `@HiltAndroidApp`, inicializa al arrancar la aplicación el canal de notificaciones del sistema para vencimientos de crédito y programa las tareas de fondo mediante `NotificadorVencimientos` y `ProgramadorAlertas`.

```kotlin
@HiltAndroidApp
class SircaApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Inject lateinit var errorLogger: ErrorLogger

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            NotificadorVencimientos.crearCanal(this@SircaApp)
            ProgramadorAlertas.programar(this@SircaApp)
        }
    }
}
```

### 2. Inyección de Dependencias (Módulos Hilt)
Ubicados en `com.larrysuarez.sirca.core.di`:

- **`DatabaseModule`**: Provee la instancia de `AppDatabase` y los DAOs (`SocioDao`, `AporteDao`, `PrestamoDao`, `MovimientoCajaDao`, `ArqueoDao`). *Nota de diseño*: Los DAOs no se marcan como `@Singleton` a propósito para evitar referencias a bases de datos cerradas tras un proceso de restauración de backup.
- **`FinanzasModule`**: Configura las reglas de caja estandarizadas (`ReglasCaja.Estandar`), `CalculadoraCuota`, `CalendarioPagos`, `DevengoMora` e `ImputadorPago`.
- **`PreferenciasModule`**: Instancia los gestores de almacenamiento persistente local (`SessionManager`, `AjustesManager`, `DatosCajaManager`).
- **`RepositoriosModule`**: Enlaza (`@Binds`) las interfaces de dominio con sus implementaciones de datos (`SocioRepositoryImpl`, `PrestamoRepositoryImpl`, `AporteRepositoryImpl`, etc.) y provee el reloj del sistema (`Reloj`).
- **`SeguridadModule`**: Provee los adaptadores para la limitación de intentos de PIN e Inicio de Sesión (`LimitadorDeIntentos`).
- **`SupabaseModule`**: Configura el cliente remoto `SupabaseClient` inyectando la URL y la Anon Key configuradas en `buildConfigField`.

### 3. Actividad Principal y Control de Inactividad (`MainActivity.kt`)
`MainActivity` extiende de `FragmentActivity` para soportar la autenticación biométrica de AndroidX.

- **Edge-to-Edge & Soporte de Temas**: Configura las barras del sistema (Status Bar y Navigation Bar) transparentes mediante `enableEdgeToEdge()` respondiendo dinámicamente al tema claro/oscuro.
- **Cierre de Sesión Automático por Inactividad**: Captura las interacciones del usuario en `onUserInteraction()` actualizando el timestamp `ultimaActividad`. Un coroutine en segundo plano monitorea si la inactividad supera los 5 minutos (`Seguridad.INACTIVIDAD_MS = 300_000 ms`). En caso positivo, destruye la sesión y redirige a la pantalla de login.
- **Creación Obligatoria de PIN**: Si un usuario autenticado no posee un PIN registrado, el flujo principal intercepta la navegación y despliega el diálogo interactivo `DialogoPin` para la creación del PIN inicial de 4 a 6 dígitos.

---
*Fin de la Parte 1. Continúa en la Parte 2: Reglas Financieras, Amortización y Devengo de Mora.*
