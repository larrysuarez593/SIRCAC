# Capítulos SIRCAC: 08. Módulo de Actividades y Recaudación

---

## 8.1 Propósito y Alcance

El módulo de actividades permite registrar eventos especiales de recaudación de la Caja Rural —tales como ventas mensuales de comida, rifas o ferias— y controlar con precisión la participación de los socios, los cobros asignados, los pagos parciales recibidos, los gastos incurridos y los saldos pendientes.

---

## 8.2 Organización y Tipos de Actividad

Cada actividad cuenta con nombre, tipo (`COMIDA`, `RIFA` u `OTRA`), descripción, fecha, grupo responsable y estado (`ABIERTA` o `CERRADA`).

### Separación Contable
Las actividades conservan su propio registro financiero, **separado por completo** del sistema principal de préstamos y ahorros formales:
- Los reportes y el reparto anual de ganancias consideran exclusivamente las operaciones de actividades.
- Los desembolsos, capital y pagos de créditos formales quedan excluidos de este módulo.

---

## 8.3 Cargos, Pagos y Control de Dinero

- **Cargos a Participantes**: Identifican al socio, concepto, cantidad y precio unitario calculados con decimales exactos.
  - *Comida*: Una fila por socio y cantidad de platos recibidos.
  - *Rifa*: Una fila por socio con boletos vendidos (los boletos devueltos no generan cargo).
- **Pagos Parciales**: Los socios pueden realizar pagos parciales o totales. Cada pago registra fecha, usuario responsable y observación opcional.
- **Liquidez de Caja**: Solo el dinero efectivamente recibido en actividades suma a la liquidez de caja. Los cargos pendientes se muestran como cuentas por cobrar y no se consideran efectivo disponible.

---

## 8.4 Grupos, Rotación y Reparto Anual

- **Asignación de Grupos**: Se registran grupos de socios con un orden de rotación mensual configurable. Al crear una actividad, el sistema sugiere el grupo asignado al mes en curso, permitiendo selección manual auditable.
- **Distribución de Ganancias**: La base del resultado anual es el efectivo recibido menos los gastos pagados. Al ejecutar el reparto anual, los saldos pendientes de actividades se cobran automáticamente contra la ganancia asignada al socio, evitando duplicidades en repartos futuros.

---

[Anterior](07-pruebas-y-despliegue.md) | [Índice de Documentación](README.md)
