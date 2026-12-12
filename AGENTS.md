# Estándares obligatorios de ingeniería para SIRCAC

## Visión multiplataforma (Core en Java puro)

- `core/` y `domain/` deben ser 100% Java puro. Está prohibido escribir archivos `.kt` en estas capas.
- Está prohibido importar clases `android.*`, `androidx.*`, Compose, Room o SQLCipher desde `core/` y `domain/`.
- El código de `core/` y `domain/` debe compilar con el JDK estándar para permitir extraerlo como módulo/JAR compartido con Escritorio y Web.
- `ui/` usa Kotlin y Jetpack Compose. Contiene exclusivamente `@Composable`, `UiState` y `ViewModel`.
- Está prohibido importar `AppDatabase`, DAOs, Repositorios o UseCases directamente dentro de un `@Composable`.
- Ningún archivo de UI puede superar las 300 líneas.
- `data/` contiene implementaciones concretas (`Room`, `SQLCipher`, `Mappers`) e implementa las interfaces `Repositorio*` definidas en `domain/`.
- Está prohibido exponer tipos `*Entity` fuera de `data/`.

## Reglas de negocio y finanzas

- Todo cálculo monetario debe usar `com.larrysuarez.sirca.core.util.Dinero`; está prohibido usar `Double` o `Float` para dinero.
- Las interfaces de repositorios y UseCases en `domain/` deben usar tipos estándar de Java (`List`, `Optional`, `Instant`/`LocalDate`, `Dinero`), sin callbacks ni tipos propios de Android.

## Estándares de código

- Usa `PascalCase` para clases, interfaces y Composables.
- Usa `camelCase` para funciones y variables.
- Mantén las funciones en un máximo de 30 líneas y con responsabilidad única.
- No dejes bloques `catch` vacíos.

## Regla del Boy Scout

- Al tocar `MainActivity.kt`, `PantallaPrincipal.kt` o `PantallaActividades.kt`, extrae la sección modificada a `ui/<feature>/` con su propio `ViewModel` y `UiState`.

## Verificación obligatoria

Antes de dar por terminada cualquier tarea, ejecuta desde la raíz del repositorio:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
