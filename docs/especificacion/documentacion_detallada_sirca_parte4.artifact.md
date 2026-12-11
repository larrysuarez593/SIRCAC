# Documentación Técnica Exhaustiva - SIRCA (Parte 4 de 7)
## Capa de Persistencia Local, Room Database, Entidades, DAOs, Mappers y Migraciones de Esquema

---

## 4.1 Arquitectura de Persistencia Local (`AppDatabase.kt`)

La persistencia local en SIRCA está construida sobre **Room Database** (Versión 14) con SQLite como motor subyacente. Garantiza rendimiento, integridad referencial y operaciones reactivas mediante Kotlin Coroutines `Flow`.

```
                  ┌───────────────────────────────┐
                  │    AppDatabase (Singleton)    │
                  └──────────────┬────────────────┘
                                 │
     ┌──────────────┬────────────┼────────────┬──────────────┐
     ▼              ▼            ▼            ▼              ▼
┌─────────┐   ┌──────────┐  ┌──────────┐ ┌──────────┐   ┌─────────┐
│SocioDao │   │AporteDao │  │PrestamoDao││Movimiento│   │ArqueoDao│
└────┬────┘   └────┬─────┘  └────┬─────┘ └───Dao────┘   └────┬────┘
     │             │             │            │              │
     ▼             ▼             ▼            ▼              ▼
┌─────────┐   ┌──────────┐  ┌──────────┐ ┌──────────┐   ┌─────────┐
│ socios  │   │ aportes  │  │prestamos │ │movimientos│  │ arqueos │
└─────────┘   └──────────┘  └──────────┘ └──────────┘   └─────────┘
```

### 1. Patrón Singleton Dinámico con Cierre Seguro
`AppDatabase` implementa un patrón Singleton con soporte de destrucción limpia para permitir la restauración de backups en caliente:

```kotlin
@Database(
    entities = [SocioEntity::class, PrestamoEntity::class, VotoAprobacionEntity::class, MovimientoCajaEntity::class, TransferenciaEfectivoEntity::class, AperturaCustodiaEntity::class, ArqueoCajaEntity::class],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun socioDao(): SocioDao
    abstract fun aporteDao(): AporteDao
    abstract fun prestamoDao(): PrestamoDao
    abstract fun movimientoCajaDao(): MovimientoCajaDao
    abstract fun transferenciaEfectivoDao(): TransferenciaEfectivoDao
    abstract fun aperturaCustodiaDao(): AperturaCustodiaDao
    abstract fun arqueoCajaDao(): ArqueoCajaDao

    companion object {
        @Volatile private var instancia: AppDatabase? = null

        fun cerrar() {
            synchronized(this) {
                instancia?.close()
                instancia = null
            }
        }
    }
}
```

### 2. Ejecución de Transacciones Atómicas (`RoomTransaccionRunner.kt`)
Para garantizar consistencia bancaria (ACID), las operaciones de múltiples pasos (como el pago de una cuota que actualiza el saldo del préstamo e inserta un movimiento contable) se ejecutan dentro de bloques `withTransaction`:

```kotlin
class RoomTransaccionRunner @Inject constructor(
    @ApplicationContext private val context: Context
) : TransaccionRunner {
    override suspend fun <T> ejecutar(bloque: suspend () -> T): T =
        AppDatabase.obtener(context).withTransaction { bloque() }
}
```

### 3. Marcación de Tiempos en SQL Puro (`SqlTiempo.kt`)
Para evitar discrepancias entre la hora de la CPU de Kotlin y la hora interna de la base de datos en comandos `UPDATE`, SIRCA calcula el timestamp Unix directamente en SQLite:

```kotlin
internal const val AHORA_MS = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"
```

---

## 4.2 Esquema Relacional y Entidades (`Entity`)

### 1. Entidad `socios` (`SocioEntity.kt`)
Almacena el catálogo de miembros de cada caja rural.
- **Restricción de Unicidad**: Índice compuesto único `(dni, nombreCaja)`.
- **Cotejo No Sensible a Mayúsculas**: `nombreCaja` usa `ColumnInfo(collate = ColumnInfo.NOCASE)`.

```kotlin
@Entity(tableName = "socios", indices = [Index(value = ["dni", "nombreCaja"], unique = true)])
data class SocioEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(collate = ColumnInfo.NOCASE) val nombreCaja: String,
    val nombre: String,
    val dni: String,
    val telefono: String = "",
    val cargo: String = Cargo.SOCIO_COMUN,
    val pinHash: String = "",
    val pinSalt: String = "",
    val activo: Boolean = true,
    val creadoEn: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Long = System.currentTimeMillis(),
    val eliminado: Boolean = false,
    @ColumnInfo(name = "estado_sync") val estadoSync: String = EstadoSync.PENDIENTE.valorDb
)
```

### 2. Entidad `prestamos` (`PrestamoEntity.kt`)
Contiene los créditos vigentes, sus saldos, aprobaciones y vencimientos.
- **Clave Foránea**: Apunta a `socios(id)` con regla `onDelete = RESTRICT` impidiendo eliminar socios que tengan préstamos asociados.

```kotlin
@Entity(
    tableName = "prestamos",
    foreignKeys = [ForeignKey(entity = SocioEntity::class, parentColumns = ["id"], childColumns = ["socioId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index(value = ["socioId"]), Index(value = ["nombreCaja"])]
)
data class PrestamoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val socioId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val nombreCaja: String,
    val montoSolicitado: Double,
    val montoAprobado: Double = 0.0,
    val plazoMeses: Int,
    val fechaSolicitud: Long = System.currentTimeMillis(),
    val fechaAprobacion: Long? = null,
    val fechaRechazo: Long? = null,
    val fechaDesembolso: Long? = null,
    val estado: String = EstadoPrestamo.SOLICITADO,
    val saldoPendiente: Double = 0.0,
    val observaciones: String = "",
    val registradoPor: String = "",
    val aprobadoPor: String = "",
    val desembolsadoPor: String = "",
    val tipoPrestamo: String = TipoPrestamo.ORDINARIO,
    val otorgadoFueraDeApp: Boolean = false,
    val numeroContrato: String? = null,
    val fiadorId: String = "",
    val proximoVencimiento: Long = 0L,
    val moraPendiente: Double = 0.0,
    val interesPendiente: Double = 0.0,
    val aprobaciones: String = "",
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Long = System.currentTimeMillis(),
    val eliminado: Boolean = false,
    @ColumnInfo(name = "estado_sync") val estadoSync: String = EstadoSync.PENDIENTE.valorDb
)
```

### 3. Entidades `aportes`, `movimientos_caja` y `arqueos`
- **`AporteEntity`**: Depósitos de ahorro y cuotas ordinarias de aportación.
- **`MovimientoCajaEntity`**: Registro contable de libro diario. Montos positivos representan ingresos (pagos de cuota), montos negativos representan egresos (desembolsos) y `registradoPor` identifica al custodio que recibió o entregó el efectivo.
- **`TransferenciaEfectivoEntity`**: Traspaso entre custodios de la misma caja, con remitente, destinatario, monto, estado (`PENDIENTE`, `RECIBIDA`, `CANCELADA`), iniciador y datos de resolución. Una transferencia pendiente se cuenta como efectivo en tránsito y no como saldo del destinatario.
- **`AperturaCustodiaEntity`**: Saldo físico inicial por custodio, único por caja y directivo. Se agrega a la liquidez contable y queda inmutable después de registrarse.
- **`ArqueoCajaEntity`**: Registro inmutable del saldo esperado, efectivo contado, diferencia, observaciones, fecha y usuario responsable del arqueo.
- **`ArqueoEntity`**: Registro de conciliación de efectivo de caja con campos `saldoInicial`, `ingresosEfectivo`, `egresosEfectivo`, `saldoDigitalEsperado`, `efectivoFisicoContado` y `diferencia`.

---

## 4.3 Consultas Avanzadas y DAOs (`DAOs`)

### 1. Actualización Atómica de PIN sin Sobrescritura (`SocioDao.kt`)
```kotlin
@Query("UPDATE socios SET pinHash = :hash, pinSalt = :salt, actualizado_en = $AHORA_MS, estado_sync = 'PENDIENTE' WHERE id = :id AND pinHash = ''")
suspend fun guardarPin(id: String, hash: String, salt: String)
```
*Garantía de Seguridad*: La cláusula `AND pinHash = ''` asegura que si el socio ya tenía un PIN registrado, la consulta no realiza ninguna modificación, previniendo sobrescrituras accidentales o maliciosas.

### 2. Historial con Resiliencia a Eliminación de Socios (`AporteDao.kt`)
```kotlin
@Query(
    "SELECT a.id AS id, a.monto AS monto, a.fecha AS fecha, a.tipo AS tipo, s.nombre AS nombreSocio " +
    "FROM aportes a LEFT JOIN socios s ON s.id = a.socioId " +
    "WHERE a.nombreCaja = :nombreCaja ORDER BY a.fecha DESC LIMIT 50"
)
fun observarHistorial(nombreCaja: String): Flow<List<AporteConSocio>>
```
*Uso de LEFT JOIN*: Si un socio fuese purgado o deshabilitado, las aportaciones históricas siguen mostrándose en los reportes sin lanzar excepciones por puntero nulo (`nombreSocio = null`).

### 3. Agregación de Liquidez y Cartera Activa (`MovimientoCajaDao` & `PrestamoDao`)
- `observarLiquidezCaja`: Calcula en tiempo real el saldo de efectivo sumando `COALESCE(SUM(monto), 0.0)` en la tabla `movimientos_caja`.
- `observarCarteraActiva`: Emite mediante `Flow<Double>` la suma del capital pendiente desembolsado en la caja rural.
- `calcularSaldoCustodiado`: Suma los movimientos registrados por un directivo, resta sus transferencias no canceladas y agrega las transferencias que confirmó recibir.
- `calcularEfectivoEnTransito`: Suma las transferencias pendientes. La liquidez total se conserva porque los traspasos no crean movimientos de ingreso o egreso de caja.

---

## 4.4 Mapeadores de Transformación (Mappers)

Los mapeadores convierten de forma bidireccional los registros entre las Entidades de Room y los Modelos de Dominio inmutables.

```kotlin
// Mapeo desde Entidad hacia Dominio
fun PrestamoEntity.aDominio() = Prestamo(
    id = id, socioId = socioId, nombreCaja = nombreCaja,
    montoSolicitado = montoSolicitado, montoAprobado = montoAprobado, plazoMeses = plazoMeses,
    fechaSolicitud = fechaSolicitud, fechaAprobacion = fechaAprobacion,
    fechaRechazo = fechaRechazo, fechaDesembolso = fechaDesembolso,
    estado = EstadoPrestamo.desdeValor(estado), saldoPendiente = saldoPendiente,
    observaciones = observaciones, registradoPor = registradoPor,
    aprobadoPor = aprobadoPor, desembolsadoPor = desembolsadoPor,
    tipoPrestamo = TipoPrestamo.desdeValor(tipoPrestamo), otorgadoFueraDeApp = otorgadoFueraDeApp,
    numeroContrato = numeroContrato, fiadorId = fiadorId,
    proximoVencimiento = proximoVencimiento, moraPendiente = moraPendiente,
    interesPendiente = interesPendiente,
    aprobaciones = aprobaciones.split(",").filter { it.isNotBlank() }
)
```

---

## 4.5 Historial Evolutivo de Migraciones de Esquema (v8 a v14)

Room requiere migraciones explícitas para preservar la información del usuario al actualizar la app.

```mermaid
timeline
    title Evolución del Esquema de la Base de Datos SIRCA
    v8 a v9 : Adición de tipoPrestamo, otorgadoFueraDeApp, numeroContrato y fiadorId
    v9 a v10 : Incorporación de proximoVencimiento, moraPendiente e interesPendiente
    v10 a v11 : Columnas de sincronización remota (actualizado_en, eliminado, estado_sync)
    v11 a v12 : Recreación de tabla prestamos_temp para eliminar columna de tasa obsoleta
    v12 a v13 : Campo aprobaciones para registrar quórum del Comité de Crédito
    v13 a v14 : Creación de la tabla arqueos para conciliación de efectivo
```

### 1. Migración Compleja v11 a v12 (Eliminación de Columna en SQLite)
Dado que SQLite no soporta `ALTER TABLE DROP COLUMN` en versiones antiguas sin alterar dependencias, SIRCA aplica una estrategia de recreación mediante tabla temporal:

```kotlin
val MIGRACION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE prestamos_temp (
                id TEXT NOT NULL, socioId TEXT NOT NULL, nombreCaja TEXT NOT NULL COLLATE NOCASE,
                montoSolicitado REAL NOT NULL, montoAprobado REAL NOT NULL, plazoMeses INTEGER NOT NULL,
                fechaSolicitud INTEGER NOT NULL, fechaAprobacion INTEGER, fechaRechazo INTEGER,
                fechaDesembolso INTEGER, estado TEXT NOT NULL, saldoPendiente REAL NOT NULL,
                observaciones TEXT NOT NULL, registradoPor TEXT NOT NULL, aprobadoPor TEXT NOT NULL,
                desembolsadoPor TEXT NOT NULL, tipoPrestamo TEXT NOT NULL, otorgadoFueraDeApp INTEGER NOT NULL,
                numeroContrato TEXT, fiadorId TEXT NOT NULL, proximoVencimiento INTEGER NOT NULL,
                moraPendiente REAL NOT NULL, interesPendiente REAL NOT NULL, actualizado_en INTEGER NOT NULL,
                eliminado INTEGER NOT NULL, estado_sync TEXT NOT NULL,
                PRIMARY KEY(id),
                FOREIGN KEY(socioId) REFERENCES socios(id) ON UPDATE NO ACTION ON DELETE RESTRICT
            )"""
        )
        val cols = "id, socioId, nombreCaja, montoSolicitado, montoAprobado, plazoMeses, fechaSolicitud, " +
                "fechaAprobacion, fechaRechazo, fechaDesembolso, estado, saldoPendiente, observaciones, " +
                "registradoPor, aprobadoPor, desembolsadoPor, tipoPrestamo, otorgadoFueraDeApp, numeroContrato, " +
                "fiadorId, proximoVencimiento, moraPendiente, interesPendiente, actualizado_en, eliminado, estado_sync"
        db.execSQL("INSERT INTO prestamos_temp ($cols) SELECT $cols FROM prestamos")
        db.execSQL("DROP TABLE prestamos")
        db.execSQL("ALTER TABLE prestamos_temp RENAME TO prestamos")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_prestamos_socioId ON prestamos(socioId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_prestamos_nombreCaja ON prestamos(nombreCaja)")
    }
}
```

### 2. Migración v13 a v14 (Tabla `arqueos`)
```kotlin
val MIGRACION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `arqueos` (
                `id` TEXT NOT NULL, `fecha` INTEGER NOT NULL, `tesoreroId` TEXT NOT NULL,
                `fiscalizadorId` TEXT NOT NULL, `nombreCaja` TEXT NOT NULL COLLATE NOCASE,
                `saldoInicial` REAL NOT NULL, `ingresosEfectivo` REAL NOT NULL,
                `egresosEfectivo` REAL NOT NULL, `saldoDigitalEsperado` REAL NOT NULL,
                `efectivoFisicoContado` REAL NOT NULL, `diferencia` REAL NOT NULL,
                `observaciones` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL,
                `eliminado` INTEGER NOT NULL, `estado_sync` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_arqueos_nombreCaja` ON `arqueos` (`nombreCaja`)")
    }
}
```

---
*Fin de la Parte 4. Continúa en la Parte 5: Arquitectura Offline-First, Supabase Sync, WorkManager, BackupManager y Actualizador OTA.*
