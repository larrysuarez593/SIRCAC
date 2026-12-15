# ADR 002: Arquitectura de Sincronización Híbrida (Hotspot Local + Supabase Fallback)

- **Estatus**: Aceptado
- **Fecha**: 2025-02-27
- **Autores**: Equipo de Arquitectura SIRCAC
- **Categoría**: Infraestructura / Sincronización / Offline-First

> **Estado de implementación:** esta decisión describe la arquitectura objetivo. En el código actual solo hay una columna `estado_sync` parcial; aún no existe cliente de sincronización ni servidor integrado. Consultar [capítulo 05](../05-sincronizacion-hibrida.md) para el estado y las tareas pendientes.

---

## 1. Contexto y Problema

Las Cajas Rurales de Ahorro y Crédito operan habitualmente en comunidades rurales o de difícil acceso en Honduras, donde la conectividad a internet por red celular o fibra es inestable, intermitente o inexistente durante las jornadas de cobro y asambleas.

Se presentan tres escenarios operativos reales:
1. **Asamblea / Jornada de Campo sin Internet**: El directivo utiliza una laptop que genera una red Wi-Fi local (Hotspot en `10.42.0.1`). Varios dispositivos móviles de cobradores/socios se conectan a esta red local para sincronizar transacciones sin necesidad de conexión a internet.
2. **Replicación desde la Laptop a la Nube**: Cuando la laptop regresa a una zona con internet o se conecta a una red fija, replica los datos consolidados hacia la nube en Supabase.
3. **Operación Celular Directa en Campo**: Si un dispositivo móvil individual dispone de datos celulares o red Wi-Fi con salida a internet directa (sin la laptop local), debe ser capaz de sincronizarse directamente contra Supabase mediante el cliente remoto.

---

## 2. Decisión Arquitectónica

Se adopta una **Arquitectura de Sincronización Híbrida de Dos Niveles** respaldada por un esquema estrictamente **Offline-First**:

```
                       ┌──────────────────────────────────────────────┐
                       │           Base de Datos Local                │
                       │          (Room + SQLCipher)                  │
                       │       estado_sync = 'PENDIENTE'             │
                       └──────────────────────┬───────────────────────┘
                                              │
                                              ▼
                             ┌──────────────────────────────────┐
                             │ ¿Existe Conexión a Red Detectada?│
                             └────────────────┬─────────────────┘
                                              │
                     ┌────────────────────────┴────────────────────────┐
                     ▼                                                 ▼
     ┌───────────────────────────────┐                 ┌───────────────────────────────┐
     │ Opción A: Hotspot Local       │                 │ Opción B: Supabase Directo    │
     │ Servidor Laptop (10.42.0.1)   │                 │ (Internet Celular / Wi-Fi)    │
     └───────────────┬───────────────┘                 └───────────────┬───────────────┘
                     │                                                 │
                     ▼                                                 ▼
     [Replicación Posterior a Supabase]                [Consolidación Inmediata Nube]
```

### Reglas de Operación:

1. **Persistencia Local Obligatoria**: Toda transacción (pago de préstamo, aporte, movimiento de caja, arqueo) se persiste primero en Room + SQLCipher localmente bajo transacción ACID con `estado_sync = 'PENDIENTE'`.
2. **Estrategia de Descubrimiento y RUTA Híbrida**:
   - **Ruta Primaria Local (Hotspot `10.42.0.1`)**: El motor de sincronización intenta primero conectarse al endpoint del servidor local de la Caja Rural en la IP fija de Hotspot `10.42.0.1`.
   - **Ruta Remota Fallback (Supabase Cloud)**: Si la IP local no responde pero el dispositivo cuenta con acceso a internet general, el cliente conmuta automáticamente hacia la API de Supabase (`https://<proyecto>.supabase.co`).
3. **Resolución de Conflictos e Idempotencia**:
   - Todas las entidades poseen identificadores únicos globales UUID (`id`) generados en el cliente local.
   - El orden de actualización se basa en timestamp Unix milimétrico (`actualizado_en`).
   - El estado de sincronización evoluciona de `PENDIENTE` a `OK` únicamente tras la confirmación de recepción (HTTP 200 / 201) por cualquiera de los dos destinos.

---

## 3. Consecuencias y Evaluación

| Ventaja | Descripción |
| :--- | :--- |
| **Operatividad en Cero Cobertura** | Las asambleas y cobros de campo funcionan al 100% mediante la red Wi-Fi local emitida por la laptop (`10.42.0.1`). |
| **Flexibilidad de Canales** | Dispositivos móviles con datos propios no dependen de la laptop para sincronizar sus transacciones. |
| **Redundancia y Resiliencia** | Los datos se almacenan en el móvil, en la laptop local y finalmente en la nube en Supabase. |
| **Transparencia para la UI** | La capa de presentación (`Compose`/`ViewModels`) desconoce la ruta de red empleada; solo observa la emisión de `estado_sync`. |

---

## 4. Referencias

- Configuración y cliente de sync: [`05-sincronizacion-hibrida.md`](../05-sincronizacion-hibrida.md)
- Gestor de backup local: [`RespaldoDatosManager.java`](file:///home/larry/Escritorio/sircac/SIRCAC/app/src/main/java/com/larrysuarez/sirca/data/local/RespaldoDatosManager.java)

---
[Regresar al Índice de Documentación](../README.md)
