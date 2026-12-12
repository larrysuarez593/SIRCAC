# Capítulos SIRCAC: 04. Almacenamiento Local, Room y Migraciones

---

## 4.1 Arquitectura de Persistencia Local (`AppDatabase.java`)

SIRCAC utiliza **Room Database** respaldada por SQLite con cifrado **SQLCipher** para garantizar seguridad y consistencia ACID.

### 1. Entidades Principales
- `SocioEntity`: Catálogo de socios con índice único compuesto `(dni, nombreCaja)`.
- `PrestamoEntity`: Créditos con clave foránea hacia `socios(id)` y restricción `onDelete = RESTRICT`.
- `AporteEntity`: Depósitos y aportaciones.
- `MovimientoCajaEntity`: Libro diario contable.
- `TransferenciaEfectivoEntity`: Traspasos en tránsito entre custodios.
- `AperturaCustodiaEntity`: Saldo físico inicial por custodio.
- `ArqueoCajaEntity`: Conciliación física inmutable de efectivo.

### 2. Transacciones Atómicas
Las operaciones financieras de múltiples pasos se ejecutan mediante `withTransaction` garantizando atomicidad bancaria.

---

## 4.2 Historial Evolutivo de Migraciones (v1 a v14)

Room requiere migraciones explícitas para preservar la información en actualizaciones:
- **v8 a v9**: Adición de `tipoPrestamo`, `otorgadoFueraDeApp`, `numeroContrato` y `fiadorId`.
- **v9 a v10**: Incorporación de `proximoVencimiento`, `moraPendiente` e `interesPendiente`.
- **v10 a v11**: Columnas de sincronización remota (`actualizado_en`, `eliminado`, `estado_sync`).
- **v11 a v12**: Recreación de la tabla `prestamos` mediante tabla temporal para eliminar columnas obsoletas.
- **v12 a v13**: Campo `aprobaciones` para registrar quórum del Comité de Crédito.
- **v13 a v14**: Creación de la tabla `arqueos` para conciliación física de efectivo.

---

[Anterior](03-permisos-pin-y-sesion.md) | [Índice](README.md) | [Siguiente](05-sincronizacion-hibrida.md)
