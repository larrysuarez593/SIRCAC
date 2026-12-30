# Actividades de recaudación

Las actividades registran ingresos especiales, gastos, cargos y pagos de socios. Mantienen su contabilidad separada de préstamos y ahorros.

## Operación

Una actividad agrupa unidades asignadas a socios, precios, pagos y gastos. Los pagos parciales reducen el saldo pendiente. Solo el dinero recibido aporta liquidez a la caja.

Los grupos de turno permiten organizar la rotación. El reparto considera la participación por unidades y los saldos pendientes. Consulta `GestionarActividadesUseCase`, `GestionarGruposTurnoUseCase` y los adaptadores de `actividades/datos/locales/` para las reglas aplicadas.

## Cambios

Al modificar el cálculo, prueba pagos parciales, pérdidas, redondeo y compensación de deudas. Evita descontar dos veces una deuda ya compensada.
