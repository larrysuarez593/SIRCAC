# Capítulos SIRCAC: 05. Sincronización Offline-First con Supabase y Respaldos

---

> **Estado real en el repositorio:** la sincronización todavía no está implementada. Esta sección describe el objetivo arquitectónico; no afirma que existan conexión, envío ni recepción de datos.

> **Decisión vigente:** Supabase será el único servidor remoto. No se usará la laptop como servidor de sincronización. Room cifrado conserva las operaciones localmente y las sube cuando haya conexión a internet.

La aplicación ya guarda sus datos localmente con Room y SQLCipher. Algunas tablas (`socios`, `prestamos`, `aportes` y `movimientos_caja`) tienen una columna `estado_sync`, y las escrituras revisadas las marcan como `PENDIENTE`. Todavía no hay cliente de sincronización, permisos de conexión, funciones remotas ni una interfaz de estado.

Las demás tablas de actividades, custodia, arqueos y grupos tampoco cuentan todavía con un estado de sincronización uniforme. El envío de datos no debe activarse hasta definir una bandeja de salida que cubra las escrituras necesarias.

## 5.1 Diseño objetivo: sincronización con Supabase

El objetivo es operar sin conexión y sincronizar cuando cada dispositivo recupere internet:

```
                  ┌───────────────────────────────┐
                  │    Base de Datos Local Room   │
                  │ cambios pendientes en Room   │
                  └──────────────┬────────────────┘
                                 │
                 ¿Existe Conexión a Red Detectada?
                                 │
         ┌───────────────────────┴───────────────────────┐
         ▼                                               ▼
┌──────────────────────────────┐                ┌──────────────────────────────┐
│ Sin conexión                 │                │ Supabase Cloud              │
│ conserva cambios locales     │                │ REST / Edge Functions       │
└────────┬─────────────────────┘                └────────┬─────────────────────┘
         │                                               │
         ▼                                               ▼
[Espera hasta recuperar red]                 [Envío y acuse confirmado]
```

1. **Persistencia local**: cada operación se confirma primero en Room. La falta de internet no bloquea operaciones ni consultas locales.
2. **Sincronización posterior**: un trabajador de segundo plano envía los cambios pendientes por HTTPS y marca cada cambio como sincronizado solo al recibir confirmación.
3. **Lectura remota**: al reconectar, la app solicita cambios por cursor y los aplica localmente con reglas de idempotencia y conflictos.

La arquitectura exige Java puro para `domain/` y prohíbe el SDK de Supabase. La integración se hará mediante REST/Edge Functions desde `data/`. Las claves secretas de Supabase nunca se incluirán en Android; las funciones remotas validarán identidad y permisos, y la base aplicará RLS.

### Trabajo necesario antes de activar sincronización

- Crear el proyecto Supabase y definir su contrato: autenticación, funciones, formato, límites, respuestas y compatibilidad de versiones.
- Definir idempotencia y conflictos; un `actualizado_en` local por sí solo no resuelve ediciones concurrentes ni relojes desajustados.
- Cubrir todas las entidades que deban sincronizarse y sus dependencias, incluidas eliminaciones y reintentos.
- Implementar una bandeja de salida transaccional, transporte HTTPS, confirmación atómica del estado y observabilidad visible en la app.
- Probar reintentos, duplicados, desconexión y conflicto con un servidor de prueba antes de habilitar envíos reales.

---

## 5.2 Sistema de Respaldo e Integridad Criptográfica (`RespaldoDatosManager.java`)

- **Checkpoint WAL**: Vuelca las transacciones recientes del archivo Write-Ahead Logging al archivo principal antes de exportar.
- **Validación en 4 Niveles**: Antes de restaurar un respaldo, verifica cabecera SQLite, ejecuta `PRAGMA integrity_check`, comprueba la ausencia de triggers maliciosos y valida el hash de Room.
- **Rollback Automático**: En caso de fallo de IO durante la restauración, recupera una copia de seguridad temporal previa (`pre_restauracion.db`) y reinicia la aplicación.

---

[Anterior](04-almacenamiento-local-y-room.md) | [Índice](README.md) | [Siguiente](06-recibos-y-exportaciones.md)
