# Sincronización con Supabase

La aplicación guarda primero los datos en Room. Cuando está configurada y emparejada, puede enviar cambios pendientes a Supabase mediante HTTPS y Edge Functions. No utiliza el SDK de Supabase en Android.

## Componentes

| Componente | Responsabilidad |
| --- | --- |
| `RepositorioSincronizacionRoom` | Persiste la bandeja local. |
| `ClienteSupabaseHttps` | Llama a `sync-pair`, `sync-push` y `sync-pull`. |
| `SincronizarPendientesUseCase` | Envía lotes y procesa acuses. |
| `SincronizarPendientesWorker` | Ejecuta el envío mediante WorkManager y solicita reintento ante errores. |
| `supabase/functions/` | Implementa los endpoints remotos y su validación. |
| `supabase/migrations/` | Versiona el esquema del servidor. |

## Flujo y alcance

El emparejamiento obtiene un token por dispositivo que se almacena protegido en el dispositivo. El cliente envía los cambios pendientes y procesa cada acuse. Los cambios rechazados requieren revisar el código de conflicto. El cliente dispone de una operación de lectura por cursor. El trabajador actual ejecuta el envío. No se identificó un flujo de aplicación automática de los cambios recibidos ni una pantalla que invoque el caso de emparejamiento. Estas integraciones requieren trabajo adicional antes de usar la sincronización bidireccional.

El servidor admite `socio`, `prestamo`, `aporte` y `movimiento_caja` como tipos de evento. Los adaptadores de socios y aportes encolan cambios en el código actual. La lista permitida del servidor no garantiza que todas las escrituras locales estén cubiertas. Revisa los adaptadores antes de incorporar una entidad nueva. Los dispositivos sin internet operan sobre sus propias bases locales y no intercambian datos entre sí.

## Configuración

Consulta [configuración del entorno](../desarrollo/configuracion.md). Usa únicamente una clave publicable en Android. Las claves administrativas permanecen en el servidor. No envíes PIN ni hashes de PIN.

## Contrato de envío

`sync-push` recibe un objeto con la lista `cambios`. Cada elemento incluye `cambioId`, `entidad`, `entidadId`, `versionLocal`, `registradoEn`, `eliminado` y `datos`. La respuesta contiene `acuses` con el identificador, la aceptación y un código de conflicto opcional.

El cliente envía hasta 50 cambios por lote. La función admite hasta 100 y valida campos por entidad. La unicidad de caja, dispositivo y cambio evita insertar duplicados al repetir un envío. Consulta `supabase/functions/_shared/validation.ts` para los campos permitidos y las restricciones vigentes.

`sync-pair` admite dos modos sobre HTTPS:
- **Canje por código** (sin `modo: "sesion"`): recibe `codigo` (8 caracteres `[A-Z0-9]{8}` en el cliente; la futura emisión omitirá `0`, `O`, `1` e `I`) e `idInstalacion`, y devuelve `{ token, estado }`. Ignora `Authorization` si viniera una clave pública.
- **Solicitud por sesión** (`modo: "sesion"`): recibe `idInstalacion` y `cajaId` en el cuerpo, el JWT de Supabase Auth en `Authorization: Bearer <jwt>` y el token del dispositivo aprobado en el encabezado `X-Device-Token` (nunca en el cuerpo). Devuelve `{ token, dispositivoId, estado }`.

La vinculación por sesión queda pendiente de diseño: el flujo actual requeriría guardar en el teléfono ya aprobado la clave del teléfono nuevo, y aún no está definido cómo se comunican ambos teléfonos. Por ahora, los teléfonos nuevos se vinculan con un código emitido por el Administrador.

En ambos casos la respuesta inicial deja el dispositivo en estado `PENDIENTE`. `sync-pull` acepta un cursor y devuelve cambios y un cursor nuevo. Prueba estos endpoints en un proyecto aislado antes de habilitar una instalación real.


## Autorización prevista para descargas por socio

Cada solicitud de descarga debe identificar al usuario mediante un JWT de Supabase Auth válido. El servidor consulta la membresía activa y los permisos vigentes de su cargo. La caja solicitada y el DNI enviados por el cliente sirven como filtros adicionales y requieren validación contra esa identidad.

Las políticas RLS deben limitar cada fila al alcance autorizado. Si una Edge Function consulta con `service_role`, debe comprobar explícitamente la identidad, la caja y los permisos antes de leer o devolver datos, ya que ese rol puede eludir RLS. También deben limitarse los eventos de sincronización y los datos de una descarga inicial.

El token de dispositivo identifica la instalación y permite revocarla. La descarga individual requiere además la autorización del socio. Sin conexión, los cambios de permisos se conocen al reconectar. La revocación conserva los datos locales y los cambios pendientes para revisión administrativa.

La implementación actual de `sync-pull` utiliza el token del dispositivo y filtra por caja. Las restricciones por socio y cargo descritas aquí siguen pendientes de implementación y validación.

## Emparejamiento y revocación

La migración `20261219210000_emparejamiento_pendiente.sql` pasa a `REQUIERE_REENROLAR` todos los dispositivos heredados que aún estaban activos: el token anterior se generaba como dos UUID y no acredita 256 bits aleatorios. Los inactivos quedan `REVOCADO`. Una solicitud nueva queda PENDIENTE y vence a los siete días. El reenrolamiento revoca la fila anterior y registra `reemplaza_a`. REVOCADO es terminal.

El administrador provisiona las cuentas de Supabase Auth mediante invitación desde el panel y asigna la membresía y el cargo desde acceso SQL privilegiado. El usuario acepta la invitación y establece su contraseña. El diseño usa la misma contraseña para el acceso en línea y local, con verificadores independientes. La derivación local y su migración corresponden a la etapa de credenciales. Nunca se copia el verificador interno de Supabase Auth.

La solicitud con sesión requiere JWT validado y secreto de un dispositivo aprobado de la misma caja (enviado en el encabezado `X-Device-Token`). El servidor consulta la membresía activa y el cargo en cada petición. Presidente y Tesorero pueden solicitar vinculación. La aprobación corresponde al Administrador.

**Límites vigentes en emparejamiento**: `sync-pair` aplica 5 solicitudes por IP y 10 por instalación cada 15 minutos antes de verificar JWT, Turnstile o código. En SQL, `canjear_codigo` aplica 10 fallos por caja cada 15 minutos y registra todo fallo (incluidos códigos inexistentes) en un bucket global suave (200 fallos cada 15 minutos, registra `LIMITADO` sin bloquear usuarios legítimos).

**Pendiente para PR aparte**: actualizar `emitir_codigo_emparejamiento` para usar vigencia de **15 minutos** (actualmente 5 minutos en la migración `20261219210000_emparejamiento_pendiente.sql`) e implementar la Edge Function de emisión del Administrador generando códigos de 8 caracteres sin `0`, `O`, `1` ni `I`.

La aplicación detecta `REQUIERE_REENROLAR` consultando el estado del token al conectar. Debe detener la sincronización con ese token y mostrar “Este dispositivo debe volver a vincularse”; el usuario inicia el flujo de emparejamiento con un nuevo código. No se borran datos ni cambios pendientes; se conservan para su revisión administrativa.

Las funciones SQL privilegiadas se invocan mediante el backend. `PAIR_IP_HMAC_SECRET` y `PAIR_CODE_HMAC_SECRET` deben configurarse como secretos de Edge Functions con al menos 32 caracteres; tanto la IP como el código de emparejamiento se registran como HMAC-SHA-256 (misma función al emitir y al canjear). `SUPABASE_JWT_ALG` fija el único algoritmo JWT permitido (en el proyecto de desarrollo es `ES256`). En el panel del proyecto de desarrollo, activa la extensión `pg_cron` antes de aplicar la migración. La migración programa diariamente la purga de intentos a 90 días; comprueba el trabajo con `select * from cron.job;`. Si pg_cron no está instalada, la migración avisa y `controlar_intento_emparejamiento` borra ocasionalmente lotes de hasta 25 filas vencidas como respaldo. La función RPC `canjear_codigo(p_ip_hash, p_id, p_hash, p_token)` resuelve la caja desde el código, aplica límites, registra todo fallo (incluidos códigos inexistentes) en un bucket global suave sin bloquear a usuarios legítimos y devuelve siempre `(ok, estado)`. La migración y las Edge Functions de emparejamiento se despliegan juntas. No aplicar migraciones a producción.
