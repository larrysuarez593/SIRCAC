# Documentación de SIRCAC

El Sistema de Información y Registros para Cajas de Ahorro y Crédito (SIRCAC) administra las operaciones de cajas rurales de ahorro y crédito desde Android. Elige una ruta según lo que necesites hacer.

## Para usuarios

- [Primer inicio](usuarios/primer-inicio.md) — registrar una caja e iniciar sesión.
- [Operaciones de la caja](usuarios/operaciones.md) — consultar los flujos de socios, ahorros, préstamos, efectivo y actividades.
- [Respaldos y sincronización](usuarios/respaldo-y-sincronizacion.md) — conservar datos y revisar la conexión remota.

## Para desarrolladores

- [Configuración y pruebas](desarrollo/configuracion.md) — preparar el entorno y ejecutar Gradle.
- [Arquitectura](referencia/arquitectura.md) — módulos, dependencias y flujo de datos.
- [Reglas financieras](referencia/reglas-financieras.md) — cálculos, préstamos y custodia.
- [Seguridad](referencia/seguridad.md) — permisos, PIN y sesión.
- [Persistencia](referencia/persistencia.md) — Room, SQLCipher y migraciones.
- [Sincronización](referencia/sincronizacion.md) — cliente, funciones remotas y límites.
- [Actividades](referencia/actividades.md) — cargos, pagos y reparto.
- [Interfaz y exportaciones](referencia/interfaz-y-exportaciones.md) — componentes Compose, PDF y CSV.
- [Diagnóstico](referencia/diagnostico.md) — registro local de eventos.
- [Checklist antes de 1.0](referencia/checklist-1.0.md) — pendientes bloqueantes, importantes y deseables.
- [Distribución y actualizaciones](12-distribucion-y-actualizaciones.md) — canales, `version.json`, verificación y proceso de release.

## Decisiones y trabajo futuro

- [Decisiones de arquitectura](decisiones/README.md)
- [Plan de cambios](propuestas/plan-de-cambios.md)
- [Propuesta de acceso y permisos](propuestas/acceso-y-permisos.md) — inicio simple, alcance por persona y estados sin conexión; sin implementar.
- [Propuestas funcionales](propuestas/funcionalidades.md)

La referencia describe el código disponible en el repositorio. Las propuestas y decisiones históricas se identifican en sus propias páginas.
