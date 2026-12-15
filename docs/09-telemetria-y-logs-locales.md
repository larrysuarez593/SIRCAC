# 09. Telemetría y Logs Locales (Propuesta a Desarrollar)

> **Estado:** Pendiente de desarrollo / Propuesta técnica.

## 1. Objetivo
Incorporar un mecanismo de **registro de eventos (logs) y telemetría local** que permita diagnosticar fallos en campo, auditar errores críticos y medir tiempos de operación sin depender de conectividad a internet ni SDKs externos en la nube, respetando la arquitectura **100% Offline-First** de SIRCAC.

## 2. Restricciones de Arquitectura
- **Frontera Java Puro (`domain/` / `core/`):** El contrato del registrador (ej. `RegistradorEventos`) y los modelos de evento deben definirse en Java puro sin imports de Android, Room ni SQLCipher.
- **Implementación en `data/`:** La persistencia local de logs/telemetría vive en `data/`, ya sea mediante archivos rotativos en almacenamiento privado (`filesDir`) o mediante una entidad `Room` con su `Migration` explícita.
- **Privacidad y Seguridad:** Prohibido registrar PINs, hashes, contraseñas o datos financieros sensibles en texto plano dentro de los logs.

## 3. Alcance Propuesto
1. **Eventos de Sistema y Errores:**
   - Excepciones no controladas, fallos de base de datos/migración y errores en operaciones de respaldo o exportación.
   - Nivel de severidad (`INFO`, `WARN`, `ERROR`), marca de tiempo, módulo origen y mensaje sanitizado.
2. **Métricas Locales (Telemetría Básica):**
   - Tiempos de ejecución de operaciones clave (carga inicial de caja, cálculo de reportes, generación de PDF/CSV, respaldo).
   - Contadores de uso de pantallas o flujos principales para detectar cuellos de botella en dispositivos de gama baja.
3. **Rotación y Retención:**
   - Límite máximo de tamaño o antigüedad (ej. conservar los últimos 7–30 días o rotar al superar un umbral en MB) para no saturar el almacenamiento del dispositivo.
4. **Exportación para Diagnóstico:**
   - Opción en la pestaña **Gestión** para exportar/compartir el paquete de logs en formato texto/JSONL o CSV sanitizado junto con información básica de versión de la app y dispositivo.

## 4. Criterios de Aceptación
- El contrato en `domain/`/`core/` cuenta con pruebas unitarias JUnit en `app/src/test/`.
- La escritura de logs no bloquea el hilo principal (UI) ni degrada el rendimiento de las transacciones financieras.
- `./gradlew testDebugUnitTest` y `./gradlew assembleDebug` pasan sin errores.
