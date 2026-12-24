# Plan de cambios de SIRCAC

## Objetivo

Completar la sincronización entre dispositivos y ampliar las herramientas de seguimiento de la caja. Cada etapa se puede entregar por separado. El trabajo de sincronización debe probarse en un proyecto Supabase de prueba antes de usar datos reales.

## Decisión de administración

El desarrollador será el único Administrador del sistema. El rol estará disponible exclusivamente en la versión de escritorio, cuyo desarrollo forma parte del trabajo pendiente. El Administrador crea cajas, registra socios y gestiona dispositivos y códigos de emparejamiento.

Los cargos de cada caja conservarán sus funciones operativas. Falta definir con detalle qué otras operaciones importantes quedan reservadas al Administrador y cómo se delegan las tareas diarias.

La identidad administrativa y su autorización deberán verificarse en el servidor. La disponibilidad de una pantalla de escritorio por sí sola no concede permisos.

## 1. Administración, emparejamiento y estado de conexión

- Crear el rol de Administrador del sistema para la aplicación de escritorio. Su acceso se provisionará para el desarrollador.
- Solo el Administrador emite y revoca códigos y dispositivos, crea cajas y registra socios. Definir la autorización en el servidor y los permisos del dominio.
- Los cargos de la caja con acceso a Gestión pueden consultar el estado de su dispositivo según los permisos definidos.
- Código: 8 caracteres alfanuméricos (el cliente acepta `[A-Z0-9]{8}`; la futura función de emisión omitirá los caracteres ambiguos `0`, `O`, `1` e `I`), un solo uso y vigencia objetivo de 15 minutos. El servidor guarda solo su HMAC-SHA-256 (`PAIR_CODE_HMAC_SECRET`). Límites vigentes: 5 intentos por IP y 10 por instalación cada 15 minutos en `sync-pair`, 10 fallos por caja cada 15 minutos y un bucket global suave de fallos (200 cada 15 minutos, sin bloquear usuarios legítimos). **Pendiente para PR aparte**: actualizar la vigencia SQL de 5 a 15 minutos en `emitir_codigo_emparejamiento` e implementar la Edge Function de emisión del Administrador.
- Al emparejar, el servidor entrega un token ligado a una sola caja. Revocar el dispositivo invalida el token en el servidor.
- Documentar el flujo en [seguridad](../referencia/seguridad.md) y [sincronización](../referencia/sincronizacion.md).
- Implementar la emisión y revocación desde escritorio. En Android, conectar la entrada del código al caso de uso y guardar el token protegido.
- Definir el alta inicial del Administrador, su autenticación y la recuperación de acceso.
- Mostrar el estado del dispositivo, los cambios pendientes, el último resultado y los errores recuperables.
- Conectar el botón de sincronización con el estado de WorkManager.

**Criterio de finalización** — Un dispositivo nuevo se empareja con una caja autorizada, puede solicitar un envío y muestra el resultado. Un código vencido o usado se rechaza con un mensaje comprensible.

## 2. Envío de operaciones

- Inventariar las escrituras de socios, aportes, préstamos, pagos y movimientos de caja.
- Definir el alcance de actividades, custodia, arqueos y grupos junto con sus relaciones.
- Encolar cada cambio dentro de la misma transacción que la operación local. Revisar específicamente el guardado de socios.
- Alinear los datos enviados con la validación del servidor y registrar los acuses por cambio.
- Definir cómo recuperar conflictos y reintentar fallos de red sin duplicar operaciones.
- Cada evento lleva un UUID generado en el dispositivo. El servidor reconoce los UUID repetidos y devuelve el acuse original.
- El servidor asigna una secuencia por caja para ordenar eventos y alimentar el cursor de recepción.
- Revisar las tablas existentes de la cola y añadir el almacenamiento del cursor mediante una migración Room si hace falta. Incrementar la versión desde la v15 al cambiar el esquema y probar con datos existentes.
- Actualizar la [referencia de sincronización](../referencia/sincronizacion.md) y la [persistencia](../referencia/persistencia.md).

**Criterio de finalización** — Una operación confirmada localmente queda en la bandeja cuando corresponde. Repetir un envío no duplica el evento remoto y los rechazos quedan visibles para revisión.

## 3. Recepción entre dispositivos

- Definir cómo aplicar eventos recibidos a las entidades locales y cómo manejar sus dependencias.
- Guardar el cursor de recepción junto con la aplicación de los cambios.
- Definir reglas para cambios simultáneos, eliminaciones y operaciones financieras incompatibles. Solicitar revisión cuando no exista una resolución segura.
- Definir una bandeja de revisión de conflictos administrada por el Administrador del sistema. El Tesorero podrá consultar los casos de su caja. Registrar quién resolvió cada caso.
- Comprobar el aislamiento entre cajas por `caja_id`, las restricciones de acceso del servidor y la revocación de dispositivos con dos instalaciones de prueba.
- Actualizar la [referencia de sincronización](../referencia/sincronizacion.md).

**Criterio de finalización** — Dos dispositivos autorizados de la misma caja reciben los cambios previstos después de reconectarse. Una interrupción durante la descarga permite continuar sin perder ni duplicar registros.

## 4. Estado de cuenta del socio

- Reunir aportes, préstamos y pagos en una vista cronológica con saldos y referencias al movimiento original.
- Aplicar permisos para consultar la cuenta y compartir comprobantes.
- Generar una libreta PDF con fecha de corte y datos de la caja.

**Criterio de finalización** — Los totales coinciden con los registros de origen y el PDF puede generarse sin conexión.

## 5. Agenda de cuotas y mora

- Mostrar vencimientos próximos y atrasados con filtros por fecha y socio.
- Reutilizar los cálculos financieros del dominio.
- Incorporar gestiones de cobro y recordatorios opcionales con revisión antes de compartir.

**Criterio de finalización** — La agenda refleja pagos parciales y vencimientos sin modificar saldos por enviar recordatorios.

## 6. Cierre contable y rendición de cuentas

- Definir fecha de corte, saldos iniciales y finales, cartera y conciliación de efectivo.
- Acordar el tratamiento de actividades y sus cuentas por cobrar.
- Generar informes PDF y CSV por período con trazabilidad a los movimientos.

**Criterio de finalización** — Los totales del cierre se pueden conciliar con los movimientos y arqueos del período.

## 7. Actas y acuerdos

- Registrar reuniones, asistentes, acuerdos, responsables y fechas de seguimiento.
- Definir permisos de edición y aprobación conforme al reglamento de la caja.
- Añadir consulta y exportación de actas.

**Criterio de finalización** — Una reunión conserva su historial y permite consultar el estado de cada acuerdo.

## Trabajo posterior

Evaluación de crédito, productos de ahorro configurables y perfil productivo quedan sujetos a la definición de reglas con las cajas usuarias. Consulta las [propuestas funcionales](funcionalidades.md).

## Verificación y entrega

- Añadir pruebas de reglas y transiciones al implementar cada etapa.
- Para sincronización, probar desconexión, reintento, duplicados, conflictos y aislamiento con dos instalaciones.
- Para cambios de esquema, añadir migración Room y comprobar una actualización con datos existentes.
- Probar la restauración de una copia antes de habilitar cambios financieros en campo.
- Actualizar las guías de usuario y la referencia técnica al entregar cada etapa.

La primera entrega propuesta incluye las etapas 1 a 3 para el alcance de entidades acordado. Las etapas 4 a 7 se pueden planificar después de validar esa entrega.
