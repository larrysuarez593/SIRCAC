# Capítulos SIRCAC: 05. Sincronización (Diseño Pendiente) y Respaldos

---

> **Estado real en el repositorio:** la sincronización todavía no está implementada. Esta sección describe el objetivo arquitectónico; no afirma que existan conexión, envío ni recepción de datos.

La aplicación ya guarda sus datos localmente con Room y SQLCipher. Algunas tablas (`socios`, `prestamos`, `aportes` y `movimientos_caja`) tienen una columna `estado_sync`, y las escrituras revisadas las marcan como `PENDIENTE`. Todavía no hay un proceso que consulte esa columna o la cambie a `OK`, un transporte de red, permisos de conexión, una API de servidor ni una interfaz de estado de sincronización.

Las demás tablas de actividades, custodia, arqueos y grupos tampoco cuentan todavía con un estado de sincronización uniforme. Por eso, la figura siguiente es el diseño objetivo, no un flujo disponible en la app.

## 5.1 Diseño objetivo: sincronización híbrida

El objetivo es operar en comunidades con conectividad intermitente mediante una ruta local y una ruta remota, manteniendo Room como persistencia inicial:

```
                  ┌───────────────────────────────┐
                  │    Base de Datos Local Room   │
                  │   estado_sync = 'PENDIENTE'   │
                  └──────────────┬────────────────┘
                                 │
                 ¿Existe Conexión a Red Detectada?
                                 │
         ┌───────────────────────┴───────────────────────┐
         ▼                                               ▼
┌──────────────────────────────┐                ┌──────────────────────────────┐
│ Opción A: Hotspot Local      │                │ Opción B: Supabase Cloud     │
│ Servidor Laptop (10.42.0.1)  │                │ (Internet Celular / Wi-Fi)   │
└────────┬─────────────────────┘                └────────┬─────────────────────┘
         │                                               │
         ▼                                               ▼
[Replicación a la Nube]                       [Consolidación Inmediata Nube]
```

1. **Ruta local propuesta (`10.42.0.1`)**: durante jornadas de campo, los móviles podrían enviar cambios a un servidor en la laptop y replicarlos después a un servicio remoto.
2. **Ruta remota propuesta**: cuando haya internet, el cliente podría usar un transporte remoto detrás de una interfaz reemplazable. El repositorio no fija todavía una API, URL, autenticación ni proveedor remoto.
3. **Persistencia local**: toda escritura debe confirmarse primero en Room. El envío remoto no debe bloquear las operaciones de caja.

La arquitectura actual exige Java puro para `domain/` y no permite incorporar el SDK de Supabase. Cualquier futuro transporte debe respetar esa frontera, proteger los datos y hacer explícitos los conflictos antes de marcar registros como sincronizados.

### Trabajo necesario antes de activar sincronización

- Definir el servidor y su contrato: autenticación, rutas, formato, límites, respuestas y compatibilidad de versiones.
- Definir idempotencia y conflictos; un `actualizado_en` local por sí solo no resuelve ediciones concurrentes ni relojes desajustados.
- Cubrir todas las entidades que deban sincronizarse y sus dependencias, incluidas eliminaciones y reintentos.
- Implementar una cola/consulta de pendientes, transporte, confirmación atómica del estado y observabilidad visible en la app.
- Probar reintentos, duplicados, desconexión y conflicto con un servidor de prueba antes de habilitar envíos reales.

---

## 5.2 Sistema de Respaldo e Integridad Criptográfica (`RespaldoDatosManager.java`)

- **Checkpoint WAL**: Vuelca las transacciones recientes del archivo Write-Ahead Logging al archivo principal antes de exportar.
- **Validación en 4 Niveles**: Antes de restaurar un respaldo, verifica cabecera SQLite, ejecuta `PRAGMA integrity_check`, comprueba la ausencia de triggers maliciosos y valida el hash de Room.
- **Rollback Automático**: En caso de fallo de IO durante la restauración, recupera una copia de seguridad temporal previa (`pre_restauracion.db`) y reinicia la aplicación.

---

[Anterior](04-almacenamiento-local-y-room.md) | [Índice](README.md) | [Siguiente](06-recibos-y-exportaciones.md)
