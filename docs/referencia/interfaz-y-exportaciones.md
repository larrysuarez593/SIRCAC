# Interfaz y exportaciones

La UI usa Kotlin, Jetpack Compose y Material 3. El arranque y la navegación se encuentran en `navegacion/`; las pantallas de inicio y sus componentes están en `inicio/ui/` (`componentes/`); el tema y los componentes compartidos viven en `comun/ui/` (`tema/`, `componentes/`); las acciones y tarjetas por función viven en `socios/ui/`, `respaldo/ui/` y `comun/telemetria/ui/`.

## Componentes

- `EtiquetaEstado` comunica el estado con texto y tono semántico.
- `EstadoVacio` muestra una explicación cuando una lista no tiene datos.
- `Tarjeta` y `TarjetaSeccion` ofrecen contenedores reutilizables.
- `TarjetaPrestamo` muestra el progreso del capital.
- `AvatarMenu` agrupa acciones de la sesión.

Inicio ofrece accesos a operaciones y controles para ocultar saldos. Mantén la liquidez en el resumen de inicio y evita duplicarla sin una necesidad de flujo.

## Documentos

Los recibos y reportes se generan desde `reportes/exportacion` y sus acciones viven en `reportes/ui/acciones`. La exportación CSV utiliza UTF-8 con BOM y neutraliza valores que pueden interpretarse como fórmulas. Revisa `ExportadorCsv` y `ExportadorReportes` antes de añadir columnas. Los comprobantes se pueden compartir mediante las opciones disponibles en Android.
