# SIRCAC

Sistema de Información y Registros para Cajas de Ahorro y Crédito (SIRCAC). Aplicación Android para administrar socios, ahorros, créditos, efectivo y actividades de recaudación con operación local sin conexión.

## Empezar

- [Guía de primer inicio](docs/usuarios/primer-inicio.md)
- [Operaciones de la caja](docs/usuarios/operaciones.md)
- [Respaldos y sincronización](docs/usuarios/respaldo-y-sincronizacion.md)

## Desarrollo

El proyecto contiene `app`, la aplicación Android con Compose, Room y SQLCipher, y `domain`, la biblioteca Java de reglas y casos de uso. Las dependencias se conectan mediante `AppContainer`.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Consulta [configuración y pruebas](docs/desarrollo/configuracion.md) para preparar el entorno y configurar Supabase.

## Documentación

El [índice de documentación](docs/README.md) reúne las guías de usuario, la referencia técnica, las decisiones de arquitectura y las propuestas.
