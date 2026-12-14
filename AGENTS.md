# AGENTS.md — Arquitectura, Reglas de Negocio y Estándares de SIRCAC

## 1. Visión del Sistema y Stack Real
- **Proyecto:** SIRCAC (*Sistema de Información y Registro para Cajas Rurales*).
- **Módulo activo:** `app/`. **IGNORA y ELIMINA** la carpeta huérfana `src/` en la raíz del repositorio.
- **Nota sobre `docs/`:** Los documentos en `docs/especificacion/` y `docs/propuestas/` son la **fuente de verdad de las reglas de negocio**, pero prevalece la arquitectura actual del código sobre menciones antiguas en Parte 1/5 (NO agregues Dagger/Hilt ni Supabase SDK; el proyecto es 100% Offline-First local con Room + SQLCipher e inyección manual).

## 2. Frontera Estricta de Lenguajes (Multiplataforma JVM)
Toda la lógica de negocio debe ser portable a Escritorio (JavaFX) y Web (Spring Boot):
1. **`core/` y `domain/` — 100% JAVA PURO:**
   - Prohibido crear archivos `.kt` en `core/` o `domain/`. (Migra los 6 modelos `.kt` de `domain/model/` a `.java`).
   - **Cero imports de Android:** Prohibido importar `android.*`, `androidx.*`, `Compose`, `Room` o `SQLCipher` en `core/` y `domain/`.
   - Usa tipos estándar de Java (`List`, `Optional`, `BigDecimal`, `Dinero`).
2. **`data/` — Capa de Persistencia (Room + SQLCipher + Seguridad):**
   - Implementa las interfaces `Repositorio*` definidas en `domain/`.
   - Prohibido exponer `*Entity` fuera de `data/`. Usa siempre `*Mapper`.
   - Toda modificación de tablas en `AppDatabase` exige exportar esquema en `app/schemas/` y crear su `Migration` explícita. Prohibido `fallbackToDestructiveMigration()`.
3. **`ui/` — 100% KOTLIN + JETPACK COMPOSE (Material 3):**
   - Contiene exclusivamente `@Composable`, `UiState` y `ViewModel`.
   - **Prohibido:** Importar `AppDatabase`, DAOs, Repositorios o `UseCases` directamente dentro de un `@Composable`. Los Composables solo reciben `uiState` y emiten callbacks `onEvent`.

## 3. Reglas de Organización y Tamaño de Archivos Kotlin (Anti-Monolitos)
- **Cero archivos `.kt` sueltos en `com/larrysuarez/sirca/`:** Excepto `MainActivity.kt` (< 120 líneas) y `SIRCAApplication.kt` (< 60 líneas), todo `.kt` debe vivir en `core/di/`, `ui/navigation/`, `ui/components/`, `ui/reportes/` o `ui/<feature>/`.
- **Límite duro de 250 líneas por archivo `.kt`:** Ningún archivo `.kt` puede superar las **250 líneas**. Si crece más, divídelo obligatoriamente en:
  * `<Feature>UiState.kt` (data class inmutable).
  * `<Feature>ViewModel.kt` (ejecuta los UseCases Java en `viewModelScope` y expone `StateFlow`).
  * `<Feature>Screen.kt` (layout principal).
  * `components/<NombreComponente>.kt` (cada diálogo, tarjeta o formulario complejo en su propio archivo).
- **Inyección centralizada:** Toda instancia de Repositorios y UseCases se provee desde `core/di/AppContainer.kt`.

## 4. Invariantes de Negocio Críticas (PROHIBIDO ROMPER)
Al refactorizar UI o lógica, verifica siempre estas reglas extraídas de `docs/`:
1. **Matemática Financiera (`domain/finanzas/`):**
   - Todo cálculo monetario usa `Dinero.redondear()` (`BigDecimal` con `HALF_UP` a 2 decimales). Prohibido `Double`/`Float` sin redondear.
   - Tasa interés total: `2%` lineal (`flat`); Mora: `2%` sobre cuota vencida; Prelación de pago: **1º Mora -> 2º Interés -> 3º Capital**; Última cuota absorbe residuos de redondeo para cerrar en `L 0.00`.
2. **Ciclo de Préstamos y Quórum:**
   - Estados: `SOLICITADO -> APROBADO -> EN_PAPELEO -> DESEMBOLSADO -> CANCELADO` (o `RECHAZADO`).
   - Aprobación exige **2 votos distintos del Comité de Crédito** y adopta el **monto menor propuesto** (`min`).
3. **Custodia de Efectivo y Arqueos:**
   - Solo `PRESIDENTE`, `VICEPRESIDENTE` y `TESORERO` custodian efectivo. Nadie puede desembolsar más de su saldo disponible individual.
   - Transferencias entre custodios pasan por estado `PENDIENTE` (en tránsito, no disponible para ninguno hasta confirmar recepción o cancelar).
   - Arqueos son inmutables y exigen observaciones obligatorias si `diferencia != 0`.
4. **Actividades de Caja (`docs/propuestas/actividades_caja.md`):**
   - Sus ingresos, gastos y cargos pendientes van **separados** de préstamos y ahorros; solo el dinero efectivamente recibido suma a la liquidez de caja.
5. **Seguridad y Flujos Especiales:**
   - PIN con PBKDF2-HMAC-SHA256 (`v2$100000$`) y comparación con `MessageDigest.isEqual`.
   - Cobros $\ge \text{L } 5,000.00$ exigen confirmar el PIN del custodio.
   - Mantener en `LoginScreen` el **gesto de presión continua de 5 segundos** sobre el título `"SIRCA"` para desbloquear el registro de nueva caja rural.
   - Mantener el cierre automático de sesión tras **5 minutos** (`300,000 ms`) de inactividad en `MainActivity`.
   - Mantener la sanitización CSV contra fórmulas (`=+-@`) y BOM UTF-8 en `ExportadorReportes`.

## 5. Estándares de Código y Verificación Obligatoria
- **Principios SOLID:** Aplica responsabilidad única a modelos, casos de uso, repositorios y componentes UI; extiende comportamiento mediante contratos pequeños; preserva contratos y expectativas al sustituir implementaciones; evita interfaces con métodos que el cliente no usa; y haz que el dominio dependa de interfaces, no de Room/Android. Aplica estos principios donde reduzcan acoplamiento o faciliten cambios y pruebas; no agregues abstracciones sin una necesidad concreta.
- **Nomenclatura:** `PascalCase` para clases/interfaces/Composables, `camelCase` para métodos/variables. Funciones de máximo 30 líneas. Prohibido bloques `catch` vacíos.
- **Planificación previa:** Para tareas que modifiquen más de 2 archivos, presenta primero un plan breve de archivos a crear/mover antes de editar código.
- **Verificación obligatoria:** Antes de finalizar cualquier tarea, ejecuta `./gradlew testDebugUnitTest` y `./gradlew assembleDebug`. Si tocas lógica en `domain/`, agrega o actualiza su test unitario JUnit en `app/src/test/`.
