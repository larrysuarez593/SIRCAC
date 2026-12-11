# Documentación Técnica Exhaustiva - SIRCA (Parte 3 de 7)
## Matriz de Seguridad, Autorización RBAC, Hashing de PIN, Biometría y Control de Sesión

---

## 3.1 Matriz de Control de Acceso Basado en Roles (RBAC)

La seguridad y autorización en SIRCA no se limitan a ocultar elementos de la interfaz de usuario; están respaldadas a nivel de modelo de dominio en la clase `PoliticaDeAcceso.java` y en el enum `Permiso.kt`.

### 1. Catálogo de Permisos (`Permiso.kt`)
```kotlin
enum class Permiso {
    GESTIONAR_SOCIOS,     // Registrar, editar o desactivar socios
    REGISTRAR_AHORROS,    // Recibir depósitos de ahorro u aportaciones
    GESTIONAR_PRESTAMOS,   // Crear solicitudes de crédito
    APROBAR_CREDITO,      // Emitir votos de aprobación en el Comité
    RESPALDAR_DATOS,      // Exportar o restaurar backups de la base de datos
    CONFIGURAR_CAJA,      // Editar datos institucionales (nombre, RTN, dirección)
    VALIDAR_EXPEDIENTE,   // Pasar préstamos a estado EN_PAPELEO o anularlos
    DESEMBOLSAR,          // Entregar efectivo de créditos aprobados
    CUSTODIAR_EFECTIVO,   // Registrar pagos y transferir efectivo bajo custodia
    VER_REPORTES          // Generar reportes PDF/CSV y consultar arqueos
}
```

### 2. Matriz Institucional de Asignación por Cargo (`PoliticaDeAcceso.java`)

| Cargo | Permisos Asignados | Explicación Operativa |
| :--- | :--- | :--- |
| **Presidente** | `operativos` + `VALIDAR_EXPEDIENTE` | Acceso operativo, custodia de efectivo y revisión de expedientes de crédito. |
| **Vicepresidente**| `operativos` + `VALIDAR_EXPEDIENTE` | Custodia de efectivo, apoyo directivo y validación de expedientes. |
| **Tesorero** | `operativos` + `DESEMBOLSAR` | Custodia y control de efectivo, desembolsos y cobro de cuotas. |
| **Comité de Crédito**| `APROBAR_CREDITO` | Evaluación de solicitudes de préstamo (emisión de votos). |
| **Comité de Fiscalización**| `VER_REPORTES` | Auditar estados financieros, arqueos de caja y movimientos contables. |
| **Secretario / Socio Común**| *Ninguno administrativo* | Consulta exclusiva de su perfil personal, saldo propio e historial de créditos. |

*Definición de `operativos`*: Conjunto integrado por (`GESTIONAR_SOCIOS`, `REGISTRAR_AHORROS`, `GESTIONAR_PRESTAMOS`, `RESPALDAR_DATOS`, `CONFIGURAR_CAJA`, `VER_REPORTES`, `CUSTODIAR_EFECTIVO`).

El Presidente, Vicepresidente y Tesorero registran una sola vez el saldo físico inicial que tienen bajo su custodia. Los pagos y desembolsos quedan asociados al usuario que recibió o entregó el efectivo. Una transferencia reduce el saldo disponible del remitente y queda en tránsito; solo el destinatario puede confirmar su recepción. El remitente puede cancelarla mientras siga pendiente, si aún no entregó el efectivo.

### 3. Reglas de Asignación Jerárquica de Cargos
Para evitar la auto-elevación no autorizada de privilegios, la asignación de roles se rige por `puedeAsignarCargo`:

```java
public static boolean puedeAsignarCargo(Cargo actor, Cargo nuevo) {
    if (esAdministrativo(nuevo)) {
        return actor == Cargo.PRESIDENTE;
    } else {
        return puede(actor, Permiso.GESTIONAR_SOCIOS);
    }
}
```
- **Cargos Administrativos** (`PRESIDENTE`, `VICEPRESIDENTE`, `TESORERO`): Solo pueden ser asignados por el **Presidente** en ejercicio.
- **Cargos de Comités y Socios**: Pueden ser asignados por cualquier usuario que posea el permiso `GESTIONAR_SOCIOS`.

---

## 3.2 Esquema Criptográfico de PIN (`HashPin.kt`)

SIRCA almacena las credenciales de los socios utilizando una arquitectura de hashing robusta resistente a ataques por fuerza bruta offline y diccionarios de arcoíris (Rainbow Tables).

### 1. Formato PBKDF2 con HMAC-SHA256
Los PINs de seguridad nuevos se procesan con **PBKDF2-HMAC-SHA256** utilizando una sal aleatoria única por usuario de 16 bytes (32 caracteres hexadecimales) y **100,000 iteraciones**:

$$\text{Hash} = \text{"v2\$100000\$"} + \text{PBKDF2-HMAC-SHA256}(\text{PIN}, \text{Sal}, 100000)$$

```kotlin
object HashPin {
    private const val ITERACIONES = 100_000
    private const val PREFIJO = "v2$"

    fun hash(sal: String, pin: String): String =
        PREFIJO + ITERACIONES + "$" + pbkdf2(pin, sal, ITERACIONES)
}
```

### 2. Migración Progresiva de Hashes Legados
La aplicación mantiene retrocompatibilidad con registros antiguos guardados con SHA-256 simple. Cuando un usuario inicia sesión correctamente con un hash antiguo, la función `necesitaMigrar(credencial)` retorna `true`, instruyendo al sistema a re-hashear la credencial bajo PBKDF2 sin interrumpir al usuario:

```kotlin
fun necesitaMigrar(credencial: CredencialPin): Boolean =
    credencial.hash.isNotEmpty() && !credencial.hash.startsWith(PREFIJO)
```

### 3. Comparación en Tiempo Constante (Prevención de Timing Attacks)
Para evitar ataques de canal lateral basados en la diferencia de tiempos de respuesta al comparar bytes, la verificación de PIN utiliza `MessageDigest.isEqual`:

```kotlin
return MessageDigest.isEqual(
    credencial.hash.toByteArray(Charsets.UTF_8),
    esperado.toByteArray(Charsets.UTF_8)
)
```

### 4. Reglas de Validación de Complejidad de PIN
Antes de aceptar la creación o actualización de un PIN en `Seguridad.kt`, se aplican los siguientes filtros:
- Debe contener de **4 a 6 dígitos numéricos**.
- **Rechazo de Patrones Triviales**: Se rechazan PINs con dígitos repetidos (ej. `0000`, `1111`) o secuencias consecutivas ascendentes/descendentes (ej. `1234`, `9876`).

---

## 3.3 Protección contra Fuerza Bruta (`LimitadorIntentos` & `SeguridadModule`)

Para frustrar ataques automatizados de adivinación de PIN o credenciales en el dispositivo, SIRCA implementa un limitador de intentos persistido en disco (`sirca_seguridad.xml`).

```
  [ Intento Fallido ] ──► Incrementar Contador
                                │
                      ┌─────────┴─────────┐
                      ▼                   ▼
               Contador < Máx      Contador >= Máx
               (Registra)          ┌──────────────────────────────────┐
                                   │ Activar Bloqueo Temporizado      │
                                   │ PIN: 3 fallos -> 30s bloqueo     │
                                   │ Login: 5 fallos -> 60s bloqueo   │
                                   └──────────────────────────────────┘
```

- **Inmunidad al Reinicio**: Al almacenarse en `SharedPreferences` independientes de la sesión, reiniciar la aplicación no restablece los contadores de fallos.
- **Protección contra Manipulación del Reloj del Sistema**:
  ```kotlin
  fun segundosRestantes(): Long {
      val restante = prefs.getLong(kHasta, 0L) - System.currentTimeMillis()
      return if (restante > 0) minOf(restante, bloqueoMs) / 1000 + 1 else 0L
  }
  ```
  La función `minOf(restante, bloqueoMs)` garantiza que un usuario no pueda adelantar manualmente la hora del sistema operativo para saltarse el periodo de penalización.

---

## 3.4 Autenticación Biométrica (`BiometriaUtil.kt`)

SIRCA integra la biblioteca oficial `androidx.biometric.BiometricPrompt` para permitir el inicio de sesión rápido mediante huella dactilar o reconocimiento facial.

### Configuración de Biometría Fuerte (`BIOMETRIC_STRONG`)
```kotlin
object BiometriaUtil {
    private const val AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG

    fun disponible(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS
}
```

- Exige hardware clasificado como **Clase 3 (Biometría Fuerte)** según los estándares del Android CDD.
- En caso de cancelación por parte del usuario (`ERROR_USER_CANCELED` o botón "Usar PIN"), el flujo no muestra errores y permite el ingreso directo del PIN.

---

## 3.5 Control de Sesión e Inactividad Automática

### 1. Almacenamiento Seguro de Sesión (`SessionManager.kt`)
`SessionManager` administra los datos del socio activo en `sirca_sesion.xml` y expone un flujo `StateFlow<Int>` de eventos de cambio. Cada vez que se invoca `logout()` o `guardar()`, se notifica a los ViewModels para purgar inmediatamente el estado de las pantallas en memoria.

### 2. Cierre por Inactividad de 5 Minutos (`MainActivity.kt`)
En `MainActivity`, se sobreescribe el callback del sistema `onUserInteraction()`:

```kotlin
override fun onUserInteraction() {
    super.onUserInteraction()
    ultimaActividad = SystemClock.elapsedRealtime()
}
```

Un coroutine supervisa periódicamente si transcurrieron $300,000\text{ ms}$ ($5\text{ minutos}$) desde la última interacción física con la pantalla. Al cumplirse, destruye la sesión, limpia las variables de memoria y regresa a `PantallaLogin`.

---

## 3.6 Registro Oculto de Nueva Caja Rural (Gesto Secreto)

Para prevenir la creación pública e indiscriminada de Cajas Rurales no autorizadas en el sistema, el modo de registro de nueva caja está oculto de la interfaz gráfica estándar.

### Desbloqueo mediante Gesto de Presión Prolongada
En `PantallaLogin.kt`, el título "SIRCA" cuenta con un detector de gestos personalizado mediante `pointerInput`:

```kotlin
Text(
    "SIRCA",
    modifier = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown()
            val liftedEarly = withTimeoutOrNull(5000L) {
                waitForUpOrCancellation()
            }
            if (liftedEarly == null) {
                vm.alternarModo() // Activa el formulario de registro de nueva caja
            }
        }
    }
)
```

- **Mecánica**: El usuario debe mantener presionado el texto "SIRCA" en la pantalla de login durante **5 segundos ininterrumpidos**.
- Al cumplirse el tiempo, el formulario se transforma para solicitar los datos institucionales (Nombre de la Caja, RTN, Dirección) y la cuenta del Administrador Fundador.

---
*Fin de la Parte 3. Continúa en la Parte 4: Capa de Persistencia Local, Room Database, DAOs y Migraciones de Esquema.*
