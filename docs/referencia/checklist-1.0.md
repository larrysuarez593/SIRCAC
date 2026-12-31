# Checklist antes de 1.0

SIRCAC sigue en desarrollo: no hay producción, ni dispositivos ni datos reales, ni versión `1.0.0`.
Este documento centraliza los pendientes antes de publicar la primera versión para las ~30 personas usuarias previstas.

> [!NOTE]
> Cuando se cierre un punto, marca la casilla `[x]`, actualiza la columna **Estado** y enlaza el PR o evidencia correspondiente.

## Resumen de estados

- **Pendiente**: aún no iniciado o sin PR.
- **En progreso**: trabajo activo en rama/PR.
- **En revisión**: PR abierto pendiente de aprobación o pruebas.
- **Completado**: fusionado en `main` con verificación.

---

## Bloqueante antes de 1.0

| Listo | Ítem | Responsable | Estado | Notas / Referencia |
| :---: | --- | --- | --- | --- |
| [ ] | **Etapa 1 — Emparejamiento y RLS**: código de un solo uso, aprobación/revocación por Administrador, aislamiento RLS y Edge Function `sync-pair` endurecida. | Desarrollador | En revisión | Ramas `revision/etapa-1a-rls` y `revision/etapa-1b-sync-pair`. |
| [ ] | **Etapa 2 — Credenciales**: contraseña ≥ 15 caracteres y PBKDF2-HMAC-SHA256 ≥ 600 000 iteraciones (formato v3), catálogo de contraseñas bloqueadas compartido con Android. | Desarrollador | Pendiente | Ver [ADR-credenciales](../propuestas/credenciales-revision/ADR-credenciales.md). |
| [ ] | **Etapa 3 — Contrato de sync + tablas centrales + RLS**: `sync-push`/`sync-pull`, idempotencia por UUID, secuencia por caja, RLS verificada. | Desarrollador | Pendiente | Ver [sincronizacion.md](sincronizacion.md) y [plan-de-cambios.md](../propuestas/plan-de-cambios.md). |
| [ ] | **Etapa 4 — Reglas financieras**: importes en centavos, anulación con contraasiento (sin borrar), auditoría inmutable. | Desarrollador | Pendiente | Ver [reglas-financieras.md](reglas-financieras.md). |
| [ ] | **Etapa 5 — Respaldo cifrado y restauración**: copia local cifrada y restauración verificada con datos de prueba antes de uso real. | Desarrollador | Pendiente | Ver [persistencia.md](persistencia.md) y [respaldo-y-sincronizacion.md](../usuarios/respaldo-y-sincronizacion.md). |
| [ ] | **Quitar registro secreto de Android**: eliminar el gesto de mantener presionado `SIRCAC` por 5 s en `LoginScreen.kt`; el Administrador solo existe en escritorio. | Desarrollador | Pendiente | Ver `app/src/main/java/com/larrysuarez/sirca/acceso/ui/LoginScreen.kt`. |
| [ ] | **Aplanar migraciones (Supabase y Room)**: consolidar migraciones en un esquema inicial limpio antes de habilitar usuarios reales. | Desarrollador | Pendiente | Aún no hay dispositivos ni datos reales. |
| [ ] | **Secret scanning y Push protection en GitHub**: activarlos en el repositorio y **rotar** cualquier clave o token que haya estado en el historial o en archivos locales. | Desarrollador | Pendiente | Verificar también alertas previas y revocar claves antiguas. |
| [ ] | **Custodia de keystore y 2FA**: keystore de release fuera del repo, con copia cifrada en dos lugares separados; GitHub con verificación en dos pasos (2FA) y códigos de recuperación guardados fuera de línea. | Desarrollador | Pendiente | Detalles en [12-distribucion-y-actualizaciones.md](../12-distribucion-y-actualizaciones.md). |
| [ ] | **Proyecto Supabase de producción separado**: distinto al de desarrollo, con claves propias (`SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, `service_role`, `PAIR_IP_HMAC_SECRET`) y copias de seguridad automáticas activas. | Desarrollador | Pendiente | Nunca mezclar datos ni claves de desarrollo con producción. |
| [ ] | **Pruebas de migración Room y en teléfonos reales**: validar actualización de esquema Room, equipos de gama baja, operación sin conexión y corte de energía/cierre abrupto a mitad de una operación. | Desarrollador | Pendiente | Registrar modelos probados y resultados. |
| [x] | **Probar en un teléfono el acceso después de la reorganización**: validar inicio de sesión, registro y sesión tras mover acceso, sincronización, actividades y socios. | Desarrollador | Hecho | Prueba en teléfono informada después de los PR 3, 4 y 5. |
| [ ] | **Actualizador seguro**: variantes `directo`/`tienda`, `version.json`, verificación SHA-256 y certificado, `PackageInstaller`, respaldo cifrado previo y `minVersionCode` en el servidor. | Desarrollador | Pendiente | Especificación completa en [12-distribucion-y-actualizaciones.md](../12-distribucion-y-actualizaciones.md). |

---

## Importante

| Listo | Ítem | Responsable | Estado | Notas / Referencia |
| :---: | --- | --- | --- | --- |
| [ ] | **`pg_cron` y respaldo de purga sin extensión**: activar `pg_cron` en desarrollo y producción; conservar el respaldo por lotes en SQL si la extensión no está instalada. | Desarrollador | En progreso | Respaldo incluido en `20261219210000_emparejamiento_pendiente.sql`; falta activar `pg_cron`. |
| [ ] | **CI completo**: convertir pruebas SQL a pgTAP en CI junto con `./gradlew testDebugUnitTest`, `./gradlew lint` y checks Deno (`check`, `lint`, `test`). | Desarrollador | Pendiente | Revisar también `Automatic Dependency Submission (Gradle)`. |
| [ ] | **Revisar alertas de Dependabot al actualizar el plugin de Android**: revisar las 10 alertas en una rama aparte antes de 1.0. Según `buildEnvironment` y `releaseRuntimeClasspath` sobre `main` `5bb430a`, ninguna librería señalada entra en el APK de release. | Desarrollador | Pendiente | No forzar versiones ni cerrar alertas. |
| [ ] | **App de escritorio del Administrador**: emitir y revocar códigos, aprobar/revocar dispositivos, crear cajas, gestionar socios y resolver conflictos de sync. | Desarrollador | Pendiente | Único cliente con rol Administrador. |
| [ ] | **Documentación de seguridad y privacidad**: modelo de amenazas, capítulo dedicado al rol Administrador, política de privacidad y retención de datos personales (DNI, teléfonos). | Desarrollador | Pendiente | Ampliar [seguridad.md](seguridad.md). |
| [ ] | **Endurecimiento del APK release**: `SecureFlagPolicy.SecureOn` en todos los diálogos que muestren saldos o datos sensibles, R8 activado y verificado, sin logs de depuración en release. | Desarrollador | En progreso | `TarjetaPrestamoEnPapeleo.kt` ya aplica `SecureOn`; auditar el resto de diálogos. |
| [ ] | **Recuperación de acceso sin puerta trasera**: plan documentado para olvido de contraseña sin secretos maestros ni bypass. | Desarrollador | Pendiente | Alinear con Etapa 2 y flujo de invitación/AAL2. |
| [ ] | **Guía de instalación con capturas**: paso a paso para instalación por APK y manejo del aviso de Google Play Protect. | Desarrollador | Pendiente | Complementa [primer-inicio.md](../usuarios/primer-inicio.md). |
| [ ] | **Probar el ingreso con otros socios**: conceder a cada socio el permiso correspondiente en `membresias_auth` y validar el ingreso. | Desarrollador | Pendiente | Cada socio necesita permiso en `membresias_auth`. |
| [ ] | **Probar un préstamo completo**: validar el flujo de principio a fin si aún no está marcado como completado. | Desarrollador | Pendiente | |
| [ ] | **Corregir la tarjeta de sincronización**: actualmente indica que sincroniza cada 15 minutos aunque la app no está emparejada. | Desarrollador | En revisión | |
| [ ] | **Prueba piloto**: operar con una caja real y mantener respaldo manual paralelo durante varias semanas antes de abrir al resto. | Desarrollador / Caja piloto | Pendiente | Criterio de salida antes de despliegue a las ~30 personas. |

---

## Deseable

| Listo | Ítem | Responsable | Estado | Notas / Referencia |
| :---: | --- | --- | --- | --- |
| [ ] | **Interfaz (Etapa 6)**: pulido visual, accesibilidad y consistencia de pantallas. | Desarrollador | Pendiente | Ver [interfaz-y-exportaciones.md](interfaz-y-exportaciones.md). |
| [ ] | **`LICENSE`**: definir y añadir licencia del repositorio. | Desarrollador | Pendiente | Raíz del repo. |
| [ ] | **`README.md` al día**: estado actual, arquitectura, enlaces a guías y proceso de contribución. | Desarrollador | Pendiente | Raíz del repo. |
| [ ] | **Guía de release**: runbook corto con comandos exactos de compilación, firma y publicación en GitHub Releases. | Desarrollador | Pendiente | Complementa [12-distribucion-y-actualizaciones.md](../12-distribucion-y-actualizaciones.md). |
| [ ] | **detekt / ktlint**: análisis estático y formato automático para Kotlin. | Desarrollador | Pendiente | Integrar en CI cuando se configure. |
| [ ] | **Alertas de errores en Supabase**: monitoreo de Edge Functions, fallos SQL y límites de intentos (`LIMITADO`). | Desarrollador | Pendiente | Revisar sin registrar datos personales ni secretos. |

---

## Lista corta de seguimiento continuo ("antes de 1.0")

1. Aplanar migraciones (Supabase y Room).
2. Activar `pg_cron`.
3. Activar secret scanning y push protection.
4. Rotar claves.
5. Configurar CI (Gradle + lint + pgTAP + Deno).
6. App de escritorio del Administrador.
