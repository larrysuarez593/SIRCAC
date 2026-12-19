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

`sync-pair` recibe `codigo` e `idInstalacion` y devuelve un token. `sync-pull` acepta un cursor y devuelve cambios y un cursor nuevo. Prueba estos endpoints en un proyecto aislado antes de habilitar una instalación real.
