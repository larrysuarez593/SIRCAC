# Documentación Técnica Exhaustiva - SIRCA (Parte 7 de 7)
## Suite de Pruebas Unitarias, Cobertura de Calidad, Comandos de Compilación y Despliegue

---

## 7.1 Estrategia de Pruebas Unitarias y Arquitectura de Fakes

SIRCA cuenta con una suite completa de pruebas unitarias ejecutadas directamente en la JVM (`./gradlew testDebugUnitTest`) sin necesidad de emuladores o dispositivos físicos.

### 1. Regla de Despachador de Corrutinas (`MainDispatcherRule.kt`)
Sustituye el despachador de la interfaz de usuario `Dispatchers.Main` de Android por un despachador de pruebas controlable `StandardTestDispatcher()` durante la ejecución de los tests:

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(private val dispatcher: TestDispatcher = StandardTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
```

### 2. Arquitectura de Repositorios Simulados (Fakes en Memoria)
Para aislar completamente las pruebas del motor de SQLite y de la red de Supabase, las pruebas utilizan repositorios *Fake* con estado en memoria mediante `MutableStateFlow`:

- **`FakeSocioRepository`**: Maneja el catálogo de socios, credenciales de PIN y cargos.
- **`FakePrestamoRepository`**: Almacena créditos y expone flujos reactivos de cartera activa.
- **`FakeAporteRepository` & `FakeMovimientoCajaRepository`**: Simulan ingresos y egresos contables.
- **`FakeReloj`**: Permite manipular la fecha del sistema (`System.currentTimeMillis()`) para probar vencimientos y moras en fechas futuras o pasadas de forma determinista.
- **`FakeTransaccionRunner`**: Ejecuta los bloques de código directamente sin sobrecarga de base de datos.

---

## 7.2 Pruebas de Caracterización del Dominio Financiero (`FinanzasCaracterizacionTest.kt`)

Esta clase contiene pruebas que garantizan que el motor financiero mantenga su precisión matemática sin desviaciones.

### Casos de Prueba Verificados
1. **Cálculo de Cuota Plana**:
   Para un crédito de $\text{L } 10,000.00$ a $10\text{ meses}$:
   - Capital mensual: $\text{L } 1,000.00$
   - Interés mensual ($2\%$ global): $\text{L } 20.00$
   - Cuota mensual total: $\text{L } 1,020.00$
2. **Cancelación tras 10 Pagos Puntuales**:
   Verifica que al efectuar 10 pagos consecutivos de $\text{L } 1,020.00$, el saldo pendiente sea exactamente $\text{L } 0.00$, la mora e interés sean $\text{L } 0.00$, y el estado cambie automáticamente a `CANCELADO`.
3. **Imputación Estricta Priorizada**:
   Comprueba que al realizar un abono de $\text{L } 100.00$ sobre una deuda con $\text{L } 20.40$ de mora, $\text{L } 20.00$ de interés y $\text{L } 10,000.00$ de capital:
   - Se cubren $\text{L } 20.40$ de mora.
   - Se cubren $\text{L } 20.00$ de interés.
   - El remanente ($\text{L } 59.60$) se abona al capital principal, dejando un saldo de $\text{L } 9,940.40$.
4. **Adelanto Directo a Capital**:
   Verifica que un pago en calidad de adelanto reduzca directamente el saldo sin alterar la fecha del próximo vencimiento ni cobrar intereses no devengados.

---

## 7.3 Pruebas de ViewModels y Matriz de Permisos (`PrestamosViewModelTest.kt`)

Garantizan la integridad de la lógica de presentación y el cumplimiento de las restricciones por rol.

### Escenarios Críticos Validados
1. **Quórum del Comité de Crédito**:
   - Una sola aprobación por un miembro del Comité de Crédito registra el voto pero mantiene el préstamo en estado `SOLICITADO`.
   - Se rechaza el intento de un mismo miembro de emitir un voto duplicado (`Ya registraste tu aprobación`).
   - Al registrar la aprobación de un segundo miembro del Comité, el estado cambia a `APROBADO`.
2. **Exigencia de PIN en Cobros Mayores o Iguales a L 5,000.00**:
   - Registrar un pago de $\text{L } 5,000.00$ sin proveer el PIN de la directiva falla devolviendo el mensaje: `"Ingresa el PIN de la directiva..."`.
   - Al proveer el PIN correcto (`"4829"`), el pago se procesa e imprime el recibo.
3. **Privacidad Estricta entre Socios**:
   - Al autenticarse un `Socio Común A`, el flujo reactivo `vm.prestamos` solo emite los préstamos pertenecientes al `Socio A`, filtrando y ocultando los créditos del `Socio B`.

---

## 7.4 Comandos de Compilación, Calidad y Mantenimiento

### 1. Compilación del Proyecto

```bash
# Compilar el APK de depuración (Debug)
./gradlew app:assembleDebug

# Compilar el APK de producción optimizado con R8 (Release)
./gradlew app:assembleRelease
```

### 2. Ejecución de la Suite Completa de Pruebas Unitarias

```bash
# Ejecutar los unit tests en el módulo :app y :domain
./gradlew testDebugUnitTest
```

### 3. Sincronización de Gradle con la IDE
Si se modifican los archivos `build.gradle.kts` o el catálogo de versiones `libs.versions.toml`, se debe ejecutar la herramienta de sincronización en Android Studio.

---

## 7.5 Guía de Despliegue en Producción

### 1. Configuración de Variables de Entorno (`local.properties`)
Crear o verificar el archivo `local.properties` en la raíz del proyecto con las credenciales de Supabase:

```properties
SUPABASE_URL=https://hwvbomnalufpvqzlplmd.supabase.co
SUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

### 2. Publicación de Actualización OTA (Over-The-Air)
Para distribuir una nueva versión de la aplicación a todas las Cajas Rurales sin pasar por Play Store:

1. Incrementar el `versionCode` y `versionName` en `app/build.gradle.kts`.
2. Generar el APK de producción: `./gradlew app:assembleRelease`.
3. Subir el APK firmado al bucket público `updates` en Supabase Storage con el nombre `sirca_update.apk`.
4. Actualizar el archivo `version.json` en Supabase Storage:

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "apkUrl": "https://hwvbomnalufpvqzlplmd.supabase.co/storage/v1/object/public/updates/sirca_update.apk",
  "changelog": "Versión 1.1.0: Corrección de redondeo y mejoras en arqueo de caja"
}
```

### 3. Puesta en Marcha Inicial para una Nueva Caja Rural
1. Instalar la aplicación en el dispositivo del Administrador / Presidente de la Caja Rural.
2. Abrir la aplicación y presionar de forma continua durante **5 segundos** sobre el título principal **"SIRCA"** en la pantalla de login para desbloquear el formulario secreto de registro.
3. Completar el Nombre de la Caja Rural, RTN e ingresar los datos del Administrador Fundador.
4. Crear el PIN de seguridad de 4 a 6 dígitos al ingresar por primera vez.
5. Iniciar la vinculación de socios, aportes iniciales y otorgamiento de créditos en la plataforma.

---
*Fin de la Documentación Técnica Exhaustiva de SIRCA (7 de 7 Partes).*
