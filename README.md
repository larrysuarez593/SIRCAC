# SIRCAC

Sistema para administrar Cajas Rurales de Ahorro y Crédito.

## Especificación del sistema

La especificación funcional y técnica está en [`docs/especificacion/`](docs/especificacion/). Incluye arquitectura, reglas financieras, permisos y seguridad, persistencia, sincronización, reportes y operación.

Lee las partes en orden. Describen el comportamiento esperado del producto; una función mencionada allí no necesariamente está implementada todavía en el código.

Los perfiles locales de socios, los préstamos, sus votos de aprobación y los movimientos de caja por pagos y desembolsos se guardan con Room sobre SQLCipher. Los importes se conservan como decimales exactos. La clave de la base se protege con Android Keystore; la base y su clave quedan excluidas de las copias automáticas del sistema. Los PIN y sus hashes se conservan en un almacén separado.

- [Parte 1: arquitectura y visión general](docs/especificacion/documentacion_detallada_sirca_parte1.artifact.md)
- [Parte 2: reglas financieras y ciclo del préstamo](docs/especificacion/documentacion_detallada_sirca_parte2.artifact.md)
- [Parte 3: permisos, PIN y sesión](docs/especificacion/documentacion_detallada_sirca_parte3.artifact.md)
- [Parte 4: almacenamiento local y base de datos](docs/especificacion/documentacion_detallada_sirca_parte4.artifact.md)
- [Parte 5: modo sin conexión y sincronización](docs/especificacion/documentacion_detallada_sirca_parte5.artifact.md)
- [Parte 6: recibos, documentos y exportaciones](docs/especificacion/documentacion_detallada_sirca_parte6.artifact.md)
- [Parte 7: pruebas, compilación y puesta en marcha](docs/especificacion/documentacion_detallada_sirca_parte7.artifact.md)
