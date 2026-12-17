# 10. Contrato propuesto de sincronización con Supabase

> **Estado:** diseño. SIRCAC aún no tiene proyecto Supabase ni cliente de sincronización. Room + SQLCipher conserva la operación offline.

## 10.1 Principios

- Cada operación se guarda primero en Room. La sincronización no bloquea las transacciones locales.
- Supabase es el único servidor remoto. No se requiere que la laptop esté encendida ni conectada a la misma red.
- Android usa HTTPS y REST/Edge Functions; no se agrega el SDK Supabase, de acuerdo con la arquitectura del repositorio.
- El cliente solo incluye URL del proyecto y clave publicable. La clave secreta/administrativa vive únicamente en Edge Functions.
- El PIN y su hash local nunca se envían a Supabase ni se reutilizan como contraseña cloud.
- Los cambios se identifican con UUID estables y su recepción es idempotente.
- Los registros pasan a sincronizados solo tras un acuse remoto persistido.

## 10.2 Identidad y autorización

Se propone emparejar cada instalación con una caja y emitir una credencial exclusiva por dispositivo:

1. La directiva crea un código de emparejamiento de un solo uso y vencimiento corto.
2. La app presenta el código y un UUID de instalación a una Edge Function.
3. La función valida el código, vincula el dispositivo a una caja, guarda solo el hash de su token y devuelve el token una sola vez.
4. La app almacena el token protegido en Android Keystore. Cada petición lo presenta como Bearer.
5. La directiva puede revocar un dispositivo. Las funciones verifican estado y ámbito de caja en cada operación.

Las tablas internas de sincronización no quedan expuestas directamente por Data API. RLS se habilita en tablas expuestas; una Edge Function validada realiza escrituras con secretos server-side. No se incluye `service_role` ni una clave `sb_secret_...` en el APK.

## 10.3 Intercambio de cambios

La app usa una bandeja de salida local persistente. La función `sync-push` acepta un lote acotado de DTOs tipados, no SQL ni nombres de tabla arbitrarios. Cada cambio incluye:

```json
{
  "cambioId": "UUID estable",
  "entidad": "aporte",
  "entidadId": "UUID estable",
  "versionLocal": 1,
  "registradoEn": 0,
  "eliminado": false,
  "datos": {}
}
```

- `sync-push` aplica cambios en una transacción, con unicidad por caja, dispositivo y `cambioId`; devuelve un acuse por cambio.
- `sync-pull` entrega eventos posteriores a un cursor de servidor y un cursor nuevo.
- Repetir un lote no duplica cobros ni movimientos.
- Los cambios rechazados permanecen pendientes y reciben un código de conflicto sin datos sensibles.
- Los borrados viajan como tombstones.
- Las marcas de tiempo del dispositivo no deciden conflictos financieros. Se usa revisión del servidor y se resuelven conflictos explícitamente.

### Movimientos extraordinarios de caja

El libro de caja también debe sincronizar entradas y salidas extraordinarias que no pertenecen a un préstamo, ahorro, aportación ordinaria ni actividad. Se representarán como tipos explícitos de movimiento (`INGRESO_EXTRAORDINARIO` y `EGRESO_EXTRAORDINARIO`), con UUID estable, caja, monto, fecha, custodio que los registró y concepto/justificación.

- El movimiento extraordinario puede existir sin socio ni préstamo asociado.
- El ingreso suma a la liquidez; el egreso la resta. Ambos deben participar en el saldo de caja y en el historial contable.
- No se deben guardar como pagos o gastos de actividades: esas operaciones conservan su módulo y sus reglas de reparto.
- El servidor valida el tipo y el signo del monto, conserva el concepto y aplica idempotencia por ID de movimiento.

El modelo actual de Room no permite aún estos movimientos generales: `MovimientoCaja` solo admite tipos ligados a préstamo, ahorro o aportación, y la entidad local requiere `socioId`. La sincronización no debe activarse para ellos hasta ampliar el modelo, la persistencia Room con una migración y las pantallas/reglas de autorización correspondientes.

## 10.4 Alcance y etapas

1. Crear el proyecto Supabase y la migración de tablas de dispositivos, códigos de emparejamiento y eventos.
2. Implementar `sync-pair`, `sync-push` y `sync-pull` con validación, límites, idempotencia y RLS.
3. Implementar en Android la bandeja de salida y primero un módulo vertical con DTO y acuse.
4. Ampliar a todas las entidades y relaciones.

En el esquema local solo `socios`, `prestamos`, `aportes` y `movimientos_caja` tienen hoy `estado_sync`. Actividades, movimientos extraordinarios, custodia, arqueos y grupos necesitan cobertura transaccional antes de considerarse sincronizados.

## 10.5 Límites offline

Sin internet, cada teléfono continúa operando con su base Room y conserva sus propios cambios. Los dispositivos no intercambian operaciones entre sí hasta recuperar conectividad y sincronizar con Supabase. Esta etapa no incluye un servidor local de respaldo.
