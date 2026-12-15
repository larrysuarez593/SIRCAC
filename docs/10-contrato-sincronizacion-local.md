# 10. Contrato propuesto de sincronización local

> **Estado:** diseño. La app Android todavía no envía ni recibe datos. El servidor desplegado solo responde `GET /api/health` y verifica PostgreSQL.

## 10.1 Principios

- Room cifrado sigue guardando primero cada operación y permite trabajar sin conexión.
- La API, no PostgreSQL, es la única entrada desde los celulares. El puerto PostgreSQL `5432` permanece local a la laptop.
- El servidor atribuye cada dispositivo a una caja. El cliente no puede elegir ni cambiar la caja del registro en cada solicitud.
- El PIN, su hash y las credenciales de PostgreSQL nunca se envían en los paquetes de sincronización.
- Una escritura local solo cambia a sincronizada después de un acuse del servidor que confirme su transacción.
- Las respuestas y reintentos son idempotentes: volver a enviar el mismo registro no crea otro movimiento ni otro pago.

## 10.2 Etapas de entrega

### Etapa A — Comprobación de servicio (implementada)

`GET /api/health` informa si el proceso responde y puede consultar PostgreSQL. No devuelve información de negocio.

### Etapa B — Alta segura de dispositivos (siguiente implementación)

1. El administrador crea un código de emparejamiento de un solo uso, con vencimiento corto.
2. El dispositivo solicita el alta presentando ese código y un identificador UUID generado localmente.
3. El servidor crea un token aleatorio exclusivo del dispositivo, guarda solo su hash y vincula el dispositivo a una caja.
4. Las rutas de sincronización requieren `Authorization: Bearer <token>`. El administrador puede revocar el dispositivo.

El emparejamiento y las rutas de sincronización deben usar HTTPS antes de transportar tokens o información de socios/financiera. La API no debe habilitar esas rutas sobre HTTP plano.

### Etapa C — Cola y contrato de datos

La app debe tener una bandeja de salida persistente y consultar pendientes en transacciones pequeñas. El contrato usará una lista de cambios tipados; no aceptará SQL ni nombres de tabla arbitrarios.

Forma lógica propuesta para cada cambio:

```json
{
  "cambioId": "UUID estable del cambio",
  "entidad": "aporte",
  "entidadId": "UUID estable de la entidad",
  "versionLocal": 1,
  "registradoEn": 0,
  "eliminado": false,
  "datos": {}
}
```

- `POST /api/v1/sync/push` recibe un lote acotado y devuelve un resultado por `cambioId`.
- `GET /api/v1/sync/pull?cursor=...` devuelve cambios posteriores al cursor del servidor y el siguiente cursor.
- El servidor aplica cada lote dentro de una transacción PostgreSQL e impone unicidad para caja, dispositivo y cambio.
- Un acuse solo incluye cambios confirmados. Los rechazados permanecen pendientes y reciben un código de conflicto sin datos sensibles.
- Los borrados se representan como tombstones para que otro dispositivo no resucite una fila eliminada.

El ejemplo es ilustrativo; los campos finales serán DTOs Java tipados por entidad. Los UUID y marcas de tiempo existentes no bastan para resolver ediciones concurrentes. Se añadirá revisión de servidor y se devolverán conflictos para resolución explícita, sin usar “gana la marca de tiempo más reciente” para operaciones financieras.

### Etapa D — Cobertura y pruebas

El esquema local actual solo marca `socios`, `prestamos`, `aportes` y `movimientos_caja` con `estado_sync`. Actividades, cargos, pagos, gastos, reparto, custodia, transferencias y arqueos necesitan una estrategia uniforme y una bandeja transaccional. Se cubrirán dependencias y reglas de negocio antes de sincronizar esos módulos.

Las pruebas incluirán autenticación ausente/inválida, token revocado, código de alta vencido o reutilizado, duplicados, interrupción de red, reintentos, conflictos, límites de lote y atomicidad del acuse.

## 10.3 Configuración de red actual

El servidor escucha en `8080`. Las reglas UFW que se configuraron permiten solo subredes locales de router/repetidor y hotspot. No se debe abrir `8080` a `Anywhere` ni publicar la API mediante reenvío de puertos del router. El endpoint `/api/health` es diagnóstico; no es una ruta de sincronización.
