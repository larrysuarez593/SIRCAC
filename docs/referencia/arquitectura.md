# Arquitectura

El proyecto tiene dos módulos Gradle. `domain` contiene Java independiente de Android. `app` implementa la aplicación Android, sus adaptadores y la interfaz Compose.

```mermaid
flowchart TD
  UI["app · UI Compose y navegación"] --> UC["domain · Casos de uso"]
  UC --> API["domain · Contratos de repositorio"]
  UC --> FIN["domain · Finanzas y seguridad"]
  DATA["app · Adaptadores Room y HTTPS"] -. implementa .-> API
  DI["app · AppContainer"] --> DATA
  DI --> UC
```

## Límites

- `domain/src/main/java` reúne modelos, reglas financieras, contratos, seguridad y casos de uso organizados por función (`socios/`, `caja/`, `aportes/`, `prestamos/`, `acceso/`, `sincronizacion/`, `actividades/`, `finanzas/` y `comun/`). Su compatibilidad de compilación es Java 11.
- `app/src/main/java/com/larrysuarez/sirca/` agrupa persistencia, seguridad de plataforma, transporte remoto y diagnóstico por función (`datos/locales/`, `datos/remotos/`, `seguridad/` y `comun/`), y conserva `AppDatabase` y respaldos en `data/local/`.
- Las pantallas Compose, componentes, tema, estado y acciones de navegación viven por función (`inicio/ui/`, `navegacion/`, `comun/ui/` y `<funcion>/ui/`).
- `AppContainer` crea las dependencias mediante propiedades `lazy`. `SIRCAApplication` conserva el contenedor de la aplicación. No hay integración de Hilt en la configuración actual.

## Flujo de una operación

La UI emite una acción, el código de aplicación invoca el caso de uso y este consulta contratos del dominio. Los adaptadores de Android persisten los cambios en Room. Mantén las entidades Room dentro de `datos/locales/` de cada función y conviértelas mediante mappers.

Consulta [persistencia](persistencia.md) y [sincronización](sincronizacion.md) para los límites de cada integración.
