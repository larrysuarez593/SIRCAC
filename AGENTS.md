# Guía de contribución para agentes

## Estado del proyecto

SIRCAC sigue en desarrollo. No hay producción, dispositivos ni datos reales, ni versión 1.0.0. Antes de 1.0 se aplanarán las migraciones en un esquema inicial limpio; por tanto, no hace falta mantener compatibilidad con datos previos. Trabaja solo en ramas y PR, nunca en `main`. Usa únicamente el proyecto Supabase de desarrollo y datos ficticios. No incluyas claves `service_role` en código, diffs, logs ni mensajes.

## Antes de 1.0

- Aplanar las migraciones en un esquema inicial limpio (Supabase y Room).
- Activar `pg_cron` en el proyecto Supabase de desarrollo (y producción).
- Añadir secret scanning y push protection en GitHub.
- Rotar claves antes de 1.0.
- Configurar CI (Gradle, lint, pgTAP y Deno).
- Preparar la aplicación de escritorio del Administrador.

Lista detallada en [checklist-1.0.md](docs/referencia/checklist-1.0.md) y proceso de entrega en [12-distribucion-y-actualizaciones.md](docs/12-distribucion-y-actualizaciones.md).

## Estructura

- `domain/` contiene modelos, reglas, contratos y casos de uso Java independientes de Android; socios vive bajo `domain/socios/` (`modelo/`, `contratos/`, `casosdeuso/`), caja bajo `domain/caja/` (`modelo/`, `contratos/`, `casosdeuso/`, `reglas/`), aportes bajo `domain/aportes/` (`modelo/`, `contratos/`, `casosdeuso/`), préstamos bajo `domain/prestamos/` (`modelo/`, `reglas/`, `contratos/`, `casosdeuso/`), y cálculos compartidos con reportes permanecen en `domain/finanzas/`; acceso bajo `domain/acceso/`, sincronización bajo `domain/sincronizacion/` (`casosdeuso/`), actividades y grupos bajo `domain/actividades/` (`modelo/`, `contratos/`, `casosdeuso/`) y las utilidades/telemetría comunes bajo `domain/comun/`.
- `app/` contiene la aplicación Android, adaptadores Room y HTTPS, UI Compose y seguridad de plataforma. Socios vive bajo `app/socios/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`), caja bajo `app/caja/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`), aportes bajo `app/aportes/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`), préstamos bajo `app/prestamos/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`), acceso bajo `app/acceso/`, sincronización bajo `app/sincronizacion/`, actividades y grupos bajo `app/actividades/`, respaldos bajo `app/respaldo/` (`ui/`, `ui/acciones/`, `ui/componentes/`), reportes bajo `app/reportes/` (`exportacion/`, `ui/acciones/`), inicio bajo `app/inicio/ui/` (`componentes/`), navegación y arranque bajo `app/navegacion/`, y piezas compartidas bajo `app/comun/` (`seguridad/`, `telemetria/`, `ui/componentes/`, `ui/tema/`, `util/`).
- `AlmacenPreferenciasCifradas` es compartido por acceso y caja, por eso vive en `app/comun/seguridad/`.
- `AppDatabase` permanece en `app/src/main/java/com/larrysuarez/sirca/data/local/`.
- La reorganización por función terminó; el código nuevo va en la carpeta de su función. Consulta [la guía del código](docs/guia-del-codigo.md) para las rutas vigentes.
- `AppContainer` conecta las dependencias mediante inyección manual.
- `supabase/` contiene migraciones y Edge Functions.
- Consulta [la documentación](docs/README.md) para las reglas y decisiones vigentes.

## Límites

- No importes Android, Room ni SQLCipher en `domain/`.
- Mantén las entidades Room en `datos/locales/` y conviértelas con mappers.
- Las pantallas Compose reciben estado y emiten callbacks. Mantén las operaciones de negocio fuera de los composables.
- No agregues Hilt ni un SDK remoto sin una decisión arquitectónica explícita.
- Mantén las claves administrativas fuera del APK. No registres PIN, hashes ni tokens.

## Reglas de negocio

- Redondea importes con las utilidades de `Dinero`. La configuración estándar define interés total y mora del 2 %.
- Los pagos se imputan a mora, interés y capital, en ese orden.
- La aprobación de crédito requiere dos votos distintos y toma el menor monto propuesto.
- Los custodios autorizados son presidente, vicepresidente y tesorero. Las transferencias pendientes no están disponibles para el receptor.
- Los arqueos son inmutables y exigen observaciones cuando hay diferencias.
- Los cargos pendientes de actividades no aumentan la liquidez.
- Conserva la confirmación de PIN para cobros de L 5 000 o más, el cierre tras cinco minutos de inactividad y el gesto de registro de cinco segundos.
- Conserva la sanitización de fórmulas y el BOM UTF-8 en CSV.

## Cambios

- Para cambios en más de dos archivos, presenta primero un plan breve.
- Mantén archivos Kotlin pequeños y separa estado, pantalla y componentes cuando crezcan.
- Usa nombres claros y evita bloques `catch` vacíos.
- Al cambiar el esquema Room, incrementa la versión, añade una migración explícita y exporta el esquema. No uses migración destructiva.
- Añade o actualiza pruebas unitarias cuando cambien reglas de dominio.
- Ejecuta `./gradlew :domain:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` (el mismo comando del CI) antes de finalizar. Informa si el entorno impide ejecutarlos. No ejecutes `connectedAndroidTest` en un teléfono con datos, porque puede desinstalar la app.
- Actualiza la referencia técnica cuando cambie el comportamiento. Registra decisiones relevantes en `docs/decisiones/`.
