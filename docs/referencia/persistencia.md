# Persistencia local

`AppDatabase` utiliza Room 2.8.5 con SQLCipher. La versión del esquema es **15**. La aplicación conserva la operación local cuando no hay conexión.

## Esquema y migraciones

La base incluye socios, préstamos, votos, aportes, movimientos, custodia, arqueos, actividades, grupos y la bandeja de sincronización. Las migraciones explícitas de 1→2 hasta 14→15 se registran al construir la base.

Los esquemas exportados se guardan en `app/schemas/`. Al cambiar una entidad, incrementa la versión, añade una migración y conserva los esquemas anteriores. Verifica tanto una instalación nueva como la actualización desde versiones anteriores. No uses migración destructiva.

## Ubicación del código

- `app/src/main/java/com/larrysuarez/sirca/data/local/AppDatabase.java` registra entidades, DAOs y migraciones.
- Las entidades, DAOs y adaptadores Room viven en `datos/locales/` dentro de cada función (`socios/`, `caja/`, `aportes/`, `prestamos/`, `actividades/`, `sincronizacion/`).
- `data/local/backup/RespaldoDatosManager.java` gestiona los respaldos y su restauración.

Las claves de cifrado se gestionan mediante los mecanismos de seguridad de Android. Antes de restaurar, revisa las validaciones del gestor de respaldo y conserva una copia segura de los datos existentes.
