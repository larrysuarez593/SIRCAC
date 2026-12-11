# Propuesta: actividades de la caja

## Propósito

Registrar actividades de recaudación de la caja —por ejemplo, venta mensual de comida o rifas— y conocer quién participó, cuánto se le cobró, cuánto pagó y cuánto queda pendiente.

## Organización propuesta

Cada actividad tiene nombre, tipo, descripción, fecha, grupo responsable y estado (`ABIERTA` o `CERRADA`). Ejemplos de tipo: `COMIDA`, `RIFA` y `OTRA`.

La actividad conserva su propio registro financiero, separado de préstamos y ahorros formales. Los reportes y el reparto anual solo consideran operaciones asociadas a actividades; el capital, desembolsos y pagos de préstamos quedan fuera.

### Cargos a participantes

Un cargo identifica al socio, concepto, cantidad y precio unitario. El importe se calcula con decimales exactos.

- Comida: una fila por socio y cantidad de platos recibidos.
- Rifa: una fila por socio con cantidad de boletos vendidos. Los boletos no vendidos se devuelven y no generan cargo.
- Otra actividad: concepto, cantidad y precio se ingresan manualmente.

El sistema muestra por socio: importe cobrado, pagos recibidos y saldo pendiente. Los pagos pueden ser parciales y cada uno guarda fecha, usuario que lo registró y observación opcional.

## Pantallas del primer alcance

1. **Actividades**: lista por fecha y estado, con total cobrado, total recibido y saldo pendiente.
2. **Crear actividad**: nombre, tipo, descripción, fecha y grupo responsable.
3. **Detalle**: cargos por socio, pagos, sumas y pendientes.
4. **Registrar participación/cargo**: socio, concepto, cantidad y precio unitario.
5. **Registrar pago**: socio, monto y observación opcional.
6. **Registrar gasto**: concepto, importe, fecha y quién lo pagó.
7. **Cerrar actividad**: impide nuevos cargos; permite seguir registrando pagos de saldos pendientes.

## Control de dinero

El registro diferencia:

- **Cargo**: importe que el participante debe por platos, boletos u otro concepto.
- **Pago**: dinero recibido, que puede cubrir todo o parte de uno o varios cargos del socio en esa actividad.
- **Pendiente**: cargos menos pagos del socio dentro de la actividad.

Solo el dinero efectivamente recibido se suma a la liquidez de caja. Un cargo pendiente queda visible como cuenta por cobrar de la actividad y no se cuenta como efectivo.

Los ingresos y gastos se etiquetan con actividad, tipo y grupo responsable. La cuenta general de préstamos no participa en el cálculo del resultado anual de actividades.

## Grupos y rotación

Se registran grupos con sus integrantes y un orden de rotación configurable por mes. Al crear una actividad, el sistema sugiere el grupo asignado a ese mes; la directiva puede seleccionar otro manualmente y queda guardado si fue automático o un cambio manual. Varias actividades del mismo mes pueden quedar a cargo del mismo grupo.

## Reportes

- Por actividad: cargos, cobros, pendientes, gastos y resultado neto.
- Por período: totales mensuales y anuales de ingresos recibidos y gastos pagados.
- Por grupo: actividades atendidas, ingresos, gastos y resultado.
- Por socio: conceptos cobrados, pagos realizados y saldos pendientes por actividad.
- Anual para distribución: resultado de las actividades separado de préstamos y ahorros, exportable para revisión. Para cada socio muestra la ganancia asignada, el saldo de actividades descontado y el neto a entregar.

Al ejecutar el reparto anual, los saldos pendientes de actividades se cobran automáticamente contra la ganancia asignada al socio. El sistema registra qué deuda se cubrió con el reparto y cuánto queda pendiente, para evitar cobrarla otra vez en repartos posteriores. Esta compensación solo afecta deudas de actividades; no toca préstamos ni ahorros formales.

Una donación o aporte voluntario se registra como concepto distinto, no como pago de un plato o boleto.

## Permisos sugeridos

Crear, modificar mientras está abierta, registrar cargos, pagos y cerrar actividades requiere un permiso específico de gestión de actividades. Cada operación guarda quién la realizó y cuándo.

## Fases

1. Actividades de comida: registrar participantes, cantidad de platos, cargos, pagos parciales, gastos y pendientes.
2. Grupos con integrantes, orden de rotación mensual y cambio manual por actividad.
3. Rifas: asignar boletos, registrar ventas y devoluciones de boletos no vendidos.
4. Distribuir ganancias desde un reporte aprobado, una vez definida la regla y quiénes reciben el reparto. Las correcciones a una actividad cerrada se registran como ajustes auditables.

## Regla de ganancias y pendiente por definir

La base del resultado anual será el dinero efectivamente recibido por actividades menos sus gastos pagados. Los cargos pendientes se reportan aparte; cuando se reparten ganancias, se cobran automáticamente contra la parte asignada a cada socio.

Queda por confirmar quiénes recibirán el reparto y cómo se dividirá. Hasta definirlo, el sistema puede calcular los saldos y las compensaciones propuestas, pero no ejecutar la distribución.
