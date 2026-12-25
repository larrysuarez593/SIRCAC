# Guía del código

## Si quieres cambiar esto, abre aquí

| Quiero cambiar… | Empieza por… |
|---|---|
| Cálculo y formato de importes | `domain/src/main/java/com/larrysuarez/sirca/domain/comun/util/Dinero.java` |
| Formato de datos para la interfaz | `app/src/main/java/com/larrysuarez/sirca/comun/util/FormatoDatos.kt` |
| Modelo y contrato de telemetría | `domain/src/main/java/com/larrysuarez/sirca/domain/comun/telemetria/` |
| Escritura y lectura de eventos de telemetría | `app/src/main/java/com/larrysuarez/sirca/comun/telemetria/RegistradorEventosArchivo.java` |
| Pruebas de importe y modelo de telemetría | `domain/src/test/java/com/larrysuarez/sirca/domain/comun/` |
| Pruebas del registro de telemetría en archivos | `app/src/test/java/com/larrysuarez/sirca/comun/telemetria/` |
| Préstamos | `app/src/main/java/com/larrysuarez/sirca/ui/navigation/PrestamosActions.kt` y `domain/src/main/java/com/larrysuarez/sirca/domain/usecase/prestamo/` |
| Socios | `app/src/main/java/com/larrysuarez/sirca/data/local/socios/` y `domain/src/main/java/com/larrysuarez/sirca/domain/usecase/socio/` |
| Aportes | `app/src/main/java/com/larrysuarez/sirca/data/local/aportes/` y `domain/src/main/java/com/larrysuarez/sirca/domain/usecase/caja/RegistrarAporteUseCase.java` |
| Caja, arqueos y custodia | `app/src/main/java/com/larrysuarez/sirca/data/local/` y `domain/src/main/java/com/larrysuarez/sirca/domain/usecase/caja/` |
| Actividades y grupos | `app/src/main/java/com/larrysuarez/sirca/ui/dashboard/activities/` y `domain/src/main/java/com/larrysuarez/sirca/domain/usecase/actividad/` |
| Sincronización | `app/src/main/java/com/larrysuarez/sirca/data/remote/sync/` y `domain/src/main/java/com/larrysuarez/sirca/domain/usecase/sync/` |
| Acceso y PIN | `app/src/main/java/com/larrysuarez/sirca/ui/login/` y `domain/src/main/java/com/larrysuarez/sirca/domain/security/` |
| Reportes y recibos | `app/src/main/java/com/larrysuarez/sirca/ui/reportes/` |
| Arranque y navegación | `app/src/main/java/com/larrysuarez/sirca/ui/navigation/` y `app/src/main/java/com/larrysuarez/sirca/core/di/` |
| Esquema y base Room | `app/src/main/java/com/larrysuarez/sirca/data/local/AppDatabase.java` |

La reorganización por función se está haciendo en PR pequeños. Después de cada PR, actualiza esta tabla y la sección **Estructura** de `AGENTS.md` para que apunten a las rutas vigentes. Mantén las pruebas junto al módulo que pueden probar: las que solo usan `domain` van en `domain/src/test`.
