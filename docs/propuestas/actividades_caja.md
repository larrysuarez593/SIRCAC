# Propuesta: actividades de la caja

## Propósito

Registrar actividades de recaudación de la caja —por ejemplo, venta mensual de comida o rifas— y conocer quién participó, cuánto se le cobró, cuánto pagó y cuánto queda pendiente.

## Organización propuesta

Cada actividad tiene nombre, tipo, descripción, fecha, grupo responsable y estado (`ABIERTA` o `CERRADA`). Ejemplos de tipo: `COMIDA`, `RIFA` y `OTRA`.

La actividad conserva su propio registro financiero. Los cargos pendientes se consultan dentro de esa actividad y no modifican el saldo de préstamos ni el ahorro formal del socio.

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
6. **Cerrar actividad**: impide nuevos cargos; permite seguir registrando pagos de saldos pendientes.

## Control de dinero

El registro diferencia:

- **Cargo**: importe que el participante debe por platos, boletos u otro concepto.
- **Pago**: dinero recibido, que puede cubrir todo o parte de uno o varios cargos del socio en esa actividad.
- **Pendiente**: cargos menos pagos del socio dentro de la actividad.

Solo el dinero efectivamente recibido se suma a la liquidez de caja. Un cargo pendiente queda visible como cuenta por cobrar de la actividad y no se cuenta como efectivo.

Una donación o aporte voluntario se registra como concepto distinto, no como pago de un plato o boleto. Los gastos de organización pueden agregarse en una fase posterior para calcular el resultado neto de cada actividad.

## Grupos y turnos

En el primer alcance se guarda el nombre del grupo responsable en cada actividad. Si los grupos tienen integrantes y un calendario de turnos que la caja quiere administrar en el sistema, se puede añadir luego un catálogo de grupos y una rotación mensual.

## Permisos sugeridos

Crear, modificar mientras está abierta, registrar cargos, pagos y cerrar actividades requiere un permiso específico de gestión de actividades. Cada operación guarda quién la realizó y cuándo.

## Fases

1. Actividades de comida: registrar participantes, cantidad de platos, cargos, pagos parciales y pendientes.
2. Rifas: asignar boletos, registrar ventas y devoluciones de boletos no vendidos.
3. Grupos y turnos; gastos de actividad y reportes netos, si la caja los necesita. Las correcciones a una actividad cerrada se registran como ajustes auditables.

## Decisiones pendientes

- Confirmar que los pendientes de actividades permanecen separados de préstamos y ahorros formales.
- Confirmar si el responsable se selecciona de grupos definidos o se escribe libremente en cada actividad.
- Confirmar qué cargos de la caja pueden crear y cerrar actividades.
