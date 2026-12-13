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
- **Distribución de Ganancias**: La ganancia se calcula una sola vez para toda la actividad: entradas correspondientes a todas las unidades vendidas (incluidas las entregadas que siguen pendientes de pago), menos los gastos de la actividad. No se calcula una ganancia separada por socio.
- **Ganancia por unidad**: La ganancia total se divide entre la cantidad total de platos, números u otras unidades vendidas en la actividad. La participación bruta de cada socio es la ganancia por unidad multiplicada por todas las unidades que recibió/compró, estén pagadas o pendientes.
- **Registro genérico de unidades y cargos**: Se registra una cantidad de unidades, sin que el cálculo dependa de si son platos, números u otro concepto. Al crear la actividad se define un costo/precio por unidad, que sirve como valor inicial. Al registrar unidades para un socio, el sistema calcula automáticamente el total (cantidad × precio por unidad); el usuario puede modificar el precio unitario y el total debe recalcularse. También se registra cuánto pagó el socio, incluso si es un pago parcial; la diferencia queda como saldo pendiente.
- **Deudas contra la participación**: Se registra por socio cuántas unidades recibió y cuánto pagó. El saldo pendiente de esas unidades se descuenta de la participación bruta del socio. Si la deuda supera su participación, esta queda en cero y la diferencia continúa como saldo por cobrar; si la participación cubre la deuda, el remanente es lo que recibe el socio.
- **Conciliación**: Las unidades pendientes de pago no se eliminan del total vendido ni del cálculo de ganancia. Se mantienen como cuenta por cobrar. El reparto aplicado a las deudas reduce esos saldos; cualquier diferencia no cubierta permanece pendiente y debe seguir visible en los reportes. No se debe volver a descontar una misma deuda en repartos posteriores una vez que ya fue compensada.
- **Ajuste de centavos**: Como el reparto puede producir fracciones de centavo, el presidente debe poder elegir cómo tratar el residuo de redondeo de cada actividad: dejarlo como sobrante de esa actividad o acumularlo para sumarlo en otro reparto.
- **Pérdidas**: Si los gastos superan las entradas, la pérdida se distribuye entre los socios en proporción a la cantidad de unidades que recibió cada uno, aplicando el mismo cálculo por unidad.

### Ejemplo de compensación

En una actividad se venden 30 platos a L 100 cada uno y los gastos son L 1,000. La ganancia común es L 2,000 y la ganancia por plato es L 66.67 (los cálculos internos conservan precisión monetaria y redondean según las reglas financieras del sistema). Si dos socios recibieron 15 platos cada uno, a cada uno le corresponden L 1,000 de participación bruta. Si el primero pagó 2 y debe 13, se descuentan L 1,300: no recibe efectivo y conserva L 300 de deuda. Si el segundo pagó 5 y debe 10, se descuentan L 1,000: su deuda queda saldada y no recibe efectivo. Los L 300 que aún debe el primer socio permanecen como cuenta por cobrar.

---

[Anterior](07-pruebas-y-despliegue.md) | [Índice de Documentación](README.md)
