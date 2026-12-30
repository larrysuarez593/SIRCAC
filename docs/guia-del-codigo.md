# Guía del código

## Si quieres cambiar esto, abre aquí

| Quiero cambiar… | Empieza por… |
|---|---|
| Cálculo y formato de importes | `domain/src/main/java/com/larrysuarez/sirca/domain/comun/util/Dinero.java` |
| Formato de datos para la interfaz | `app/src/main/java/com/larrysuarez/sirca/comun/util/FormatoDatos.kt` |
| Modelo y contrato de telemetría | `domain/src/main/java/com/larrysuarez/sirca/domain/comun/telemetria/` |
| Escritura, lectura y UI de telemetría | `app/src/main/java/com/larrysuarez/sirca/comun/telemetria/` (`RegistradorEventosArchivo.java`, `ui/acciones/`, `ui/componentes/`) |
| Pruebas de importe y modelo de telemetría | `domain/src/test/java/com/larrysuarez/sirca/domain/comun/` |
| Pruebas del registro de telemetría en archivos | `app/src/test/java/com/larrysuarez/sirca/comun/telemetria/` |
| Préstamos | `app/src/main/java/com/larrysuarez/sirca/prestamos/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`) y `domain/src/main/java/com/larrysuarez/sirca/domain/prestamos/` (`modelo/`, `reglas/`, `contratos/`, `casosdeuso/`) |
| Socios | `app/src/main/java/com/larrysuarez/sirca/socios/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`) y `domain/src/main/java/com/larrysuarez/sirca/domain/socios/` (`modelo/`, `contratos/`, `casosdeuso/`) |
| Aportes | `app/src/main/java/com/larrysuarez/sirca/aportes/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`) y `domain/src/main/java/com/larrysuarez/sirca/domain/aportes/` (`modelo/`, `contratos/`, `casosdeuso/`) |
| Pruebas de aportes | `domain/src/test/java/com/larrysuarez/sirca/domain/aportes/` y `app/src/test/java/com/larrysuarez/sirca/aportes/` (aún no hay pruebas específicas de aportes) |
| Caja inicial, movimientos, arqueos y custodia | `app/src/main/java/com/larrysuarez/sirca/caja/` (`datos/locales/`, `ui/acciones/`, `ui/componentes/`) y `domain/src/main/java/com/larrysuarez/sirca/domain/caja/` (`modelo/`, `contratos/`, `casosdeuso/`, `reglas/`) |
| Pruebas de caja y reglas financieras | `domain/src/test/java/com/larrysuarez/sirca/domain/caja/` y `domain/src/test/java/com/larrysuarez/sirca/domain/finanzas/` |
| Cálculo de cuotas y calendario compartido con reportes | `domain/src/main/java/com/larrysuarez/sirca/domain/finanzas/` (las reglas de caja viven en `domain/src/main/java/com/larrysuarez/sirca/domain/caja/reglas/`) |
| Actividades y grupos | `app/src/main/java/com/larrysuarez/sirca/actividades/` y `domain/src/main/java/com/larrysuarez/sirca/domain/actividades/` (`modelo/`, `contratos/`, `casosdeuso/`) |
| Pruebas de actividades y grupos | `domain/src/test/java/com/larrysuarez/sirca/domain/actividades/` |
| Sincronización | `app/src/main/java/com/larrysuarez/sirca/sincronizacion/` y `domain/src/main/java/com/larrysuarez/sirca/domain/sincronizacion/` |
| Pruebas de sincronización | `domain/src/test/java/com/larrysuarez/sirca/domain/sincronizacion/` y `app/src/test/java/com/larrysuarez/sirca/sincronizacion/` |
| Acceso remoto, inicio de sesión y registro | `app/src/main/java/com/larrysuarez/sirca/acceso/ui/` y `app/src/main/java/com/larrysuarez/sirca/acceso/datos/remotos/` |
| Sesión, PIN, permisos y credenciales cifradas | `app/src/main/java/com/larrysuarez/sirca/acceso/seguridad/` y `domain/src/main/java/com/larrysuarez/sirca/domain/acceso/` |
| Cifrado de preferencias compartido entre acceso y caja | `app/src/main/java/com/larrysuarez/sirca/comun/seguridad/AlmacenPreferenciasCifradas.java` |
| Acciones de acceso y sesión de la interfaz | `app/src/main/java/com/larrysuarez/sirca/acceso/ui/acciones/` |
| Respaldos (diálogo, acciones y tarjeta) | `app/src/main/java/com/larrysuarez/sirca/respaldo/ui/` (`RestoreBackupDialog.kt`, `acciones/`, `componentes/`) |
| Reportes y recibos | `app/src/main/java/com/larrysuarez/sirca/reportes/` (`exportacion/`, `ui/acciones/`) |
| Inicio y componentes de inicio | `app/src/main/java/com/larrysuarez/sirca/inicio/ui/` (`componentes/`) |
| Componentes y tema compartidos | `app/src/main/java/com/larrysuarez/sirca/comun/ui/` (`componentes/`, `tema/`) |
| Arranque y navegación | `app/src/main/java/com/larrysuarez/sirca/navegacion/` y `app/src/main/java/com/larrysuarez/sirca/core/di/` |
| Esquema y base Room | `app/src/main/java/com/larrysuarez/sirca/data/local/AppDatabase.java` |

La reorganización por función se está haciendo en PR pequeños. Después de cada PR, actualiza esta tabla y la sección **Estructura** de `AGENTS.md` para que apunten a las rutas vigentes. Mantén las pruebas junto al módulo que pueden probar: las que solo usan `domain` van en `domain/src/test`.
