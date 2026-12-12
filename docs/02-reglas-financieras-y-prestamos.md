# Capítulos SIRCAC: 02. Reglas Financieras, Amortización y Ciclo de Préstamos

---

## 2.1 Parámetros Financieros Base (`ReglasCaja.java` y `Dinero.java`)

Toda la lógica de cálculo financiero en SIRCAC está centralizada en el paquete `com.larrysuarez.sirca.domain.finanzas` implementado en Java puro.

### 1. Tasas Estándar (`ReglasCaja.java`)
```java
public final class ReglasCaja {
    private final double tasaInteresTotal;
    private final double tasaMoraCuota;

    public static final ReglasCaja ESTANDAR = new ReglasCaja(0.02, 0.02);

    public ReglasCaja(double tasaInteresTotal, double tasaMoraCuota) {
        this.tasaInteresTotal = tasaInteresTotal;
        this.tasaMoraCuota = tasaMoraCuota;
    }
}
```
- **Tasa de Interés Total (`0.02` / $2\%$)**: Interés global aplicado sobre el monto principal financiado.
- **Tasa de Mora por Cuota (`0.02` / $2\%$)**: Recargo aplicable sobre el valor de la cuota mensual por cada período vencido.

### 2. Redondeo Monetario Defensivo (`Dinero.java`)
Para evitar errores de representación de punto flotante, toda operación monetaria se redondea a 2 decimales utilizando `RoundingMode.HALF_UP`:

```java
public static double redondear(double v) {
    if (!Double.isFinite(v)) {
        return 0.0;
    }
    return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
}
```

---

## 2.2 Amortización Lineal y Calendario de Pagos (`CalculadoraCuota.java` & `CalendarioPagos.java`)

SIRCAC utiliza un sistema de **amortización lineal (flat)** donde el interés se distribuye equitativamente entre las cuotas del plazo.

### 1. Fórmulas Matemáticas
- **Capital por Cuota ($C_{cuota}$)**:
  $$C_{cuota} = \text{redondear}\left(\frac{\text{montoBase}}{\text{plazoMeses}}\right)$$
- **Interés por Cuota ($I_{cuota}$)**:
  $$I_{cuota} = \text{redondear}\left(\frac{\text{montoBase} \times \text{tasaInteresTotal}}{\text{plazoMeses}}\right)$$

### 2. Absorción de Residuos en la Última Cuota
Para asegurar que el saldo final del crédito sea exactamente `L 0.00` sin discrepancias de centavos, el algoritmo ajusta el capital de la última cuota al saldo remanente acumulado.

---

## 2.3 Devengo de Mora y Prelación de Pagos (`DevengoMora.java` & `ImputadorPago.java`)

### Orden de Prelación de Cobros
Cuando un socio realiza un pago, el sistema aplica la prelación estricta:
$$\text{Pago} \longrightarrow \text{1º Mora} \longrightarrow \text{2º Interés} \longrightarrow \text{3º Capital}$$

Si el socio no tiene mora ni intereses devengados pendientes, el pago se aplica directamente como un **adelanto a capital**, reduciendo el principal sin penalizaciones.

---

## 2.4 Ciclo de Vida y Quórum del Préstamo

```mermaid
stateDiagram-v2
    [*] --> SOLICITADO : SolicitarPrestamoUseCase
    SOLICITADO --> RECHAZADO : RechazarPrestamoUseCase
    SOLICITADO --> APROBADO : Votos del Comité >= 2 (Quórum)
    APROBADO --> EN_PAPELEO : PasarPrestamoAPapeleoUseCase
    APROBADO --> RECHAZADO : Anular
    EN_PAPELEO --> DESEMBOLSADO : DesembolsarPrestamoUseCase
    DESEMBOLSADO --> CANCELADO : Capital + mora + interés == 0
```

### Regla de Múltiples Aprobaciones (Quórum)
- Se exigen al menos **2 votos distintos del Comité de Crédito** (`PoliticaDeAcceso.APROBACIONES_REQUERIDAS = 2`).
- Si los montos propuestos por los miembros varían, el sistema selecciona automáticamente el **monto menor** (`min`) para proteger la liquidez de la caja.

---

## 2.5 Custodia de Efectivo y Arqueos

- **Custodios Habilitados**: Solo el **Presidente**, **Vicepresidente** y **Tesorero** custodian efectivo físico.
- **Transferencias en Tránsito**: Los traspasos entre custodios pasan por estado `PENDIENTE`. El saldo del destinatario aumenta únicamente tras confirmar la recepción. El remitente puede cancelar la transferencia pendiente si aún no entregó el efectivo.
- **Arqueos Inmutables**: El arqueo físico compara el efectivo contado frente al saldo digital esperado. Si existe diferencia, las observaciones son obligatorias.

---

[Anterior](01-arquitectura-y-stack.md) | [Índice](README.md) | [Siguiente](03-permisos-pin-y-sesion.md)
