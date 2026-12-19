# Reglas financieras

Los cálculos se concentran en `domain/.../finanzas`. Usa las utilidades monetarias del dominio y su redondeo a dos decimales.

## Préstamos

La configuración estándar define interés total lineal del 2 % y mora del 2 % sobre la cuota vencida. El calendario distribuye capital e interés y ajusta la última cuota para absorber residuos de redondeo. Los pagos se imputan primero a mora, después a interés y finalmente a capital.

Una solicitud requiere dos votos distintos del Comité de Crédito. Si los montos propuestos difieren, se toma el menor. El flujo contempla solicitado, aprobado, en papeleo, desembolsado y cancelado, además del rechazo.

## Efectivo

Presidente, vicepresidente y tesorero pueden custodiar efectivo. Una transferencia pendiente no está disponible para el receptor hasta confirmarse. Los arqueos son inmutables y requieren observaciones cuando hay diferencias.

## Código y pruebas

Consulta `ReglasCaja`, `CalculadoraCuota`, `DevengoMora`, `ImputadorPago` y los casos de uso bajo `domain/usecase`. Al cambiar una regla, añade pruebas con importes límite, redondeos y transiciones de estado.
