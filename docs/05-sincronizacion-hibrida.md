# Capítulos SIRCAC: 05. Arquitectura de Sincronización Híbrida y Respaldos

---

## 5.1 Arquitectura de Sincronización Híbrida (Hotspot + Supabase)

SIRCAC implementa una estrategia de sincronización **Offline-First** diseñada para operar en comunidades sin internet mediante dos canales complementarios:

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

1. **Ruta Primaria (Hotspot Local `10.42.0.1`)**: Durante asambleas de campo sin internet, la laptop central emite una red Wi-Fi local. Los dispositivos móviles se conectan a `10.42.0.1` para sincronizar transacciones localmente con alta velocidad. Posteriormente, la laptop replica los datos hacia Supabase.
2. **Ruta Remota (Supabase Fallback)**: Si no hay Hotspot local pero el móvil dispone de internet directo, sincroniza directamente con Supabase Cloud.
3. **Persistencia Inicial**: Todas las transacciones se guardan primero en Room con `estado_sync = 'PENDIENTE'`.

---

## 5.2 Sistema de Respaldo e Integridad Criptográfica (`BackupManager.java`)

- **Checkpoint WAL**: Vuelca las transacciones recientes del archivo Write-Ahead Logging al archivo principal antes de exportar.
- **Validación en 4 Niveles**: Antes de restaurar un respaldo, verifica cabecera SQLite, ejecuta `PRAGMA integrity_check`, comprueba la ausencia de triggers maliciosos y valida el hash de Room.
- **Rollback Automático**: En caso de fallo de IO durante la restauración, recupera una copia de seguridad temporal previa (`pre_restauracion.db`) y reinicia la aplicación.

---

[Anterior](04-almacenamiento-local-y-room.md) | [Índice](README.md) | [Siguiente](06-recibos-y-exportaciones.md)
