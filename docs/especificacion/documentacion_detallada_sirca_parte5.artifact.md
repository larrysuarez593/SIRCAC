# Documentación Técnica Exhaustiva - SIRCA (Parte 5 de 7)
## Arquitectura Offline-First, Sincronización Remota con Supabase, WorkManager, Respaldos y Actualizaciones OTA

---

## 5.1 Filosofía y Arquitectura Offline-First

Dado que las Cajas Rurales operan frecuentemente en zonas sin cobertura de telefonía o internet estable, SIRCA adopta un modelo estricto de **Persistencia Local Primero (Offline-First)**.

```
       [ Acción del Usuario (UI / ViewModel) ]
                          │
                          ▼
             ┌─────────────────────────┐
             │ 1. Guardar en Room DB   │ ◄── Transacción ACID Inmediata
             └────────────┬────────────┘
                          │
            Intentar Enviar a Supabase
                          │
            ┌─────────────┴─────────────┐
            ▼                           ▼
      [ Con Red OK ]            [ Sin Conexión ]
   Guardar en Supabase     Marcar estado_sync='PENDIENTE'
   estado_sync='OK'                     │
                                        ▼
                            [ WorkManager Detecta Red ]
                            SincronizacionWorker ejecuta
                            envío y descarga en background
```

### Principios Fundamentales
1. **Respuesta Inmediata**: Todas las lecturas y escrituras de la interfaz de usuario se realizan contra la base de datos local Room. Jamás se bloquea la UI esperando una respuesta de la red.
2. **Reintento Transparente**: Si la conexión remota falla, el registro se guarda con `estado_sync = 'PENDIENTE'`. El sistema continuará operando normalmente en modo desconectado.
3. **Consistencia Eventual**: Tan pronto como el sistema operativo notifique conectividad a internet, `WorkManager` inicia la sincronización bidireccional en segundo plano.

---

## 5.2 Capa Remota y SDK de Supabase (`SupabaseModule` & DataSources)

SIRCA utiliza **Supabase** como backend en la nube (Servicios de Postgrest Database, Auth y Storage).

### 1. Inyección del Cliente (`SupabaseModule.kt`)
El cliente Supabase se configura como un Singleton mediante Dagger Hilt, obteniendo los parámetros del archivo `buildConfigField` inyectado por Gradle:

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object SupabaseModule {
    private val SUPABASE_URL = BuildConfig.SUPABASE_URL
    private val SUPABASE_ANON_KEY = BuildConfig.SUPABASE_ANON_KEY

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient {
        return createSupabaseClient(supabaseUrl = SUPABASE_URL, supabaseKey = SUPABASE_ANON_KEY) {
            install(Auth)
            install(Postgrest)
        }
    }
}
```

### 2. DTOs y Mapeadores Remotos (`data/remote/dto/`)
Los objetos de transferencia de datos usan `kotlinx.serialization` con mapeo explícito de campos en sintaxis `snake_case` de la base de datos PostgreSQL en Supabase:

```kotlin
@Serializable
data class SocioDto(
    @SerialName("id") val id: String,
    @SerialName("nombre_caja") val nombreCaja: String,
    @SerialName("nombre") val nombre: String,
    @SerialName("dni") val dni: String,
    @SerialName("telefono") val telefono: String = "",
    @SerialName("cargo") val cargo: String = Cargo.SOCIO_COMUN.etiqueta,
    @SerialName("activo") val activo: Boolean = true,
    @SerialName("pin_hash") val pinHash: String = "",
    @SerialName("pin_salt") val pinSalt: String = "",
    @SerialName("creado_en") val creadoEn: Long,
    @SerialName("actualizado_en") val actualizadoEn: Long = System.currentTimeMillis(),
    @SerialName("eliminado") val eliminado: Boolean = false
)
```

---

## 5.3 Orquestación de Sincronización en Segundo Plano (`SincronizacionWorker.kt`)

`SincronizacionWorker` es un `CoroutineWorker` de AndroidX WorkManager que se dispara automáticamente al recuperar la señal de red.

### 1. Inyección de Dependencias en WorkManager
Dado que los Workers son instanciados directamente por el sistema operativo Android, la inyección de repositorios Hilt se realiza mediante un `@EntryPoint`:

```kotlin
class SincronizacionWorker(contexto: Context, params: WorkerParameters) : CoroutineWorker(contexto, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencias {
        fun socios(): SocioRepository
        fun prestamos(): PrestamoRepository
        fun movimientos(): MovimientoCajaRepository
        fun aportes(): AporteRepository
        fun arqueos(): ArqueoRepository
        fun sesion(): SesionRepository
    }

    override suspend fun doWork(): Result {
        val dep = EntryPointAccessors.fromApplication(applicationContext, Dependencias::class.java)
        // Ejecuta la sincronización bidireccional por entidad para la caja activa
        // ...
    }
}
```

### 2. Programación con Restricciones de Red
```kotlin
fun programarSincronizacion(context: Context) {
    val restricciones = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    val peticion = OneTimeWorkRequestBuilder<SincronizacionWorker>()
        .setConstraints(restricciones)
        .build()

    WorkManager.getInstance(context)
        .enqueueUniqueWork("sincronizar_pendientes_red", ExistingWorkPolicy.REPLACE, peticion)
}
```

---

## 5.4 Sistema de Respaldo e Integridad Criptográfica (`BackupManager.kt`)

El módulo `BackupManager` administra la exportación y restauración segura de copias de seguridad locales de la base de datos de la Caja Rural.

### 1. Consolidación del Registro WAL antes del Respaldo
Para asegurar que las transacciones recientes almacenadas en el archivo WAL (Write-Ahead Logging) se vuelquen al archivo principal `.db`, se ejecuta un *checkpoint* forzado:

```kotlin
private fun consolidar(context: Context) {
    AppDatabase.obtener(context).openHelper.writableDatabase
        .query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
}
```

### 2. Validación de Integridad en 4 Niveles (`validar`)
Antes de restaurar un archivo de respaldo provisto por el usuario, `BackupManager` realiza 4 comprobaciones estrictas para prevenir la inyección de bases de datos corruptas o manipuladas:

```
    [ Archivo .db Seleccionado ]
                 │
                 ▼
    ┌──────────────────────────────┐
    │ 1. Cabecera Válida           │ ──► Debe iniciar con "SQLite format 3\0"
    └────────────┬─────────────────┘
                 │
                 ▼
    ┌──────────────────────────────┐
    │ 2. PRAGMA integrity_check    │ ──► Debe retornar "ok"
    └────────────┬─────────────────┘
                 │
                 ▼
    ┌──────────────────────────────┐
    │ 3. Ausencia de Triggers/Views│ ──► Previene inyección de código maligno
    └────────────┬─────────────────┘
                 │
                 ▼
    ┌──────────────────────────────┐
    │ 4. Verificación Hash Room    │ ──► identity_hash en room_master_table = 42
    └──────────────────────────────┘     coincide con la versión del APK
```

### 3. Algoritmo de Restauración Atómica en 3 Fases con Rollback
1. **Fase Temp**: Copia el archivo URI a un archivo temporal en caché y ejecuta la validación de 4 niveles **sin tocar la base de datos viva**.
2. **Fase Backup de Seguridad**: Crea una copia de respaldo previa de la base actual (`pre_restauracion.db`).
3. **Fase Reemplazo**: Cierra Room (`AppDatabase.cerrar()`), borra los archivos `-wal`, `-shm` y `-journal`, y sustituye el archivo físico. En caso de error de IO, restaura automáticamente `pre_restauracion.db`.
4. **Reinicio del Proceso**: Invoca `reiniciarApp()` matando el proceso de la aplicación para forzar la recreación limpia de la base de datos.

---

## 5.5 Actualizador Automático de la Aplicación (OTA) (`ActualizadorManager.kt`)

SIRCA cuenta con su propio motor de actualización OTA (Over-The-Air) para distribuir nuevas versiones del APK fuera de Google Play Store.

### 1. Verificación de Versiones en Servidor Remoto
Consulta un archivo `version.json` hospedado en Supabase Storage:

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "apkUrl": "https://.../sirca_update.apk",
  "changelog": "Mejoras en arqueo de caja y corrección de redondeo"
}
```

### 2. Descarga Resiliente e Instalación de APK
- Descarga el APK utilizando streams de `HttpURLConnection` directamente en la carpeta privada `context.filesDir`.
- Lanza el instalador del sistema Android mediante `FileProvider`:

```kotlin
fun instalarApk(archivoApk: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivoApk)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
```

---
*Fin de la Parte 5. Continúa en la Parte 6: Capa de Presentación UI Jetpack Compose, Sistema de Diseño Glassmorphic, ViewModels y Exportador de Reportes.*
