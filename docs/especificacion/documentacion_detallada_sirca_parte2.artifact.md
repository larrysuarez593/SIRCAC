# Documentación Técnica Exhaustiva - SIRCA (Parte 2 de 7)
## Reglas Financieras de Negocio, Amortización, Devengo de Mora, Imputación y Arqueos de Caja

---

## 2.1 Parámetros Financieros Base (`ReglasCaja` y `Dinero`)

La lógica de cálculo contable y financiero en SIRCA está gobernada por estándares matemáticos estrictos centralizados en el paquete `com.larrysuarez.sirca.domain.finanzas`.

### 1. Configuración de Tasas (`ReglasCaja.java`)
La clase `ReglasCaja` define los parámetros porcentuales aplicables a los créditos otorgados por la Caja Rural:

```java
public final class ReglasCaja {
    private final double tasaInteresTotal;
    private final double tasaMoraCuota;

    public static final ReglasCaja Estandar = new ReglasCaja(0.02, 0.02);

    public ReglasCaja(double tasaInteresTotal, double tasaMoraCuota) {
        this.tasaInteresTotal = tasaInteresTotal;
        this.tasaMoraCuota = tasaMoraCuota;
    }
}
```

- **Tasa de Interés Total (`tasaInteresTotal = 0.02`)**: Equivale a un $2\%$ global sobre el monto principal financiado.
- **Tasa de Recargo por Mora (`tasaMoraCuota = 0.02`)**: Aplica un $2\%$ sobre el valor de la cuota mensual por cada período vencido.

### 2. Redondeo Monetario Defensivo (`Dinero.java`)
Para evitar discrepancias en centavos debido a la representación de punto flotante en IEEE 754, SIRCA redondea el resultado de **todas** las operaciones monetarias a 2 decimales utilizando `RoundingMode.HALF_UP` mediante `BigDecimal`:

```java
public static double redondear(double v) {
    if (!Double.isFinite(v)) {
        return 0.0;
    }
    return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
}
```
*Garantía de Seguridad*: Si el parámetro es `NaN` o `Infinity`, la función retorna `0.0` evitando corrupciones numéricas en la base de datos.

---

## 2.2 Cálculo de Cuotas y Amortización Lineal (`CalculadoraCuota.java`)

SIRCA implementa un método de **amortización lineal fija (flat)** donde el interés se distribuye equitativamente a lo largo del plazo del crédito.

### Fórmulas Matemáticas

1. **Capital por Cuota ($C_{cuota}$)**:
   $$C_{cuota} = \text{redondear}\left(\frac{\text{montoBase}}{\text{plazoMeses}}\right)$$

2. **Interés por Cuota ($I_{cuota}$)**:
   $$I_{cuota} = \text{redondear}\left(\frac{\text{montoBase} \times \text{tasaInteresTotal}}{\text{plazoMeses}}\right)$$

3. **Monto de Cuota Mensual ($M_{cuota}$)**:
   $$M_{cuota} = \text{redondear}(C_{cuota} + I_{cuota})$$

```java
public double capitalCuota(Prestamo p) {
    return Dinero.redondear(p.getMontoBase() / p.getPlazoMeses());
}

public double interesCuota(Prestamo p) {
    return Dinero.redondear((p.getMontoBase() * reglas.getTasaInteresTotal()) / p.getPlazoMeses());
}

public double cuotaMensual(Prestamo p) {
    return Dinero.redondear(capitalCuota(p) + interesCuota(p));
}
```

---

## 2.3 Calendario de Vencimientos y Absorción de Residuos (`CalendarioPagos.kt`)

La clase `CalendarioPagos` genera la tabla completa de amortización para un préstamo.

### Absorción de Diferencias por Redondeo en la Última Cuota
Dado que la división entera o flotante de $Monto / Meses$ puede acumular fracciones de centavo, el algoritmo de `CalendarioPagos` ajusta dinámicamente el capital abonado en la **última cuota** para garantizar que el saldo final del crédito sea **exactamente L 0.00**:

```kotlin
fun tabla(p: Prestamo, inicio: Long): List<CuotaProgramada> {
    val capitalNormal = calculadora.capitalCuota(p)
    val interes = calculadora.interesCuota(p)
    var saldo = p.montoBase
    var venc = inicio
    return (1..p.plazoMeses).map { n ->
        venc = sumarMes(venc)
        // En la última cuota, el capital es exactamente el saldo remanente acumulado
        val capital = if (n == p.plazoMeses) saldo else capitalNormal
        saldo = Dinero.redondear(saldo - capital)
        CuotaProgramada(
            numero = n,
            vence = venc,
            cuota = Dinero.redondear(capital + interes),
            interes = interes,
            capital = capital,
            saldo = saldo
        )
    }
}
```

---

## 2.4 Motor de Devengo de Mora e Intereses (`DevengoMora.kt`)

El proceso de devengo evalúa las cuotas cuya fecha límite de pago es anterior o igual al momento de la transacción o del cierre diario.

### Algoritmo de Devengo Iterativo

```kotlin
fun devengar(p: Prestamo, ahora: Long, cobrarCuota: Boolean = false): Prestamo {
    if (p.estado != EstadoPrestamo.DESEMBOLSADO || p.proximoVencimiento <= 0L || p.saldoPendiente <= 0.0) return p
    val cuota = calculadora.cuotaMensual(p)
    val intCuota = calculadora.interesCuota(p)
    var venc = p.proximoVencimiento
    var mora = p.moraPendiente
    var interes = p.interesPendiente

    while (calendario.inicioDia(venc) <= calendario.inicioDia(ahora)) {
        interes += intCuota
        // Si el vencimiento es estrictamente anterior a hoy, devenga recargo de mora
        if (calendario.inicioDia(venc) < calendario.inicioDia(ahora)) {
            mora += Dinero.redondear(cuota * reglas.tasaMoraCuota)
        }
        venc = calendario.sumarMes(venc)
    }

    if (cobrarCuota && interes == 0.0) {
        interes += intCuota
        venc = calendario.sumarMes(venc)
    }

    return p.copy(
        proximoVencimiento = venc,
        moraPendiente = Dinero.redondear(mora),
        interesPendiente = Dinero.redondear(interes)
    )
}
```

---

## 2.5 Imputación y Prelación de Cobros (`ImputadorPago.kt`)

Cuando un socio realiza un pago, los fondos ingresados no se aplican al azar; siguen una jerarquía financiera estricta.

### Orden de Prelación de Pagos

```
   [ Monto Ingresado (Pago) ]
              │
              ▼
   ┌──────────────────────┐
   │  1º Cubrir MORA      │ ──► enMora = min(pago, moraPendiente)
   └──────────────────────┘
              │ (Remanente)
              ▼
   ┌──────────────────────┐
   │  2º Cubrir INTERÉS   │ ──► enInteres = min(remanente, interesPendiente)
   └──────────────────────┘
              │ (Remanente)
              ▼
   ┌──────────────────────┐
   │  3º Abono a CAPITAL  │ ──► enCapital = min(remanente, saldoPendiente)
   └──────────────────────┘
```

```kotlin
fun imputar(devengado: Prestamo, pago: Double): ResultadoPago {
    var resto = pago
    val enMora = min(resto, devengado.moraPendiente)
    resto = Dinero.redondear(resto - enMora)

    val enInteres = min(resto, devengado.interesPendiente)
    resto = Dinero.redondear(resto - enInteres)

    val enCapital = min(resto, devengado.saldoPendiente)

    val nuevo = devengado.copy(
        moraPendiente = Dinero.redondear(devengado.moraPendiente - enMora),
        interesPendiente = Dinero.redondear(devengado.interesPendiente - enInteres),
        saldoPendiente = Dinero.redondear(devengado.saldoPendiente - enCapital)
    )
    return ResultadoPago(conEstado(nuevo), Imputacion(enMora, enInteres, enCapital))
}
```

### Adelanto Directo a Capital
Si el socio no posee mora ni intereses devengados pendientes, puede realizar un **adelanto a capital**, abonando el 100% de su pago directamente al saldo principal sin penalizaciones.

---

## 2.6 Ciclo de Vida y Máquina de Estados del Préstamo

El ciclo de vida de un préstamo pasa por transiciones estrictas mediante casos de uso en el dominio:

```mermaid
stateDiagram-v2
    [*] --> SOLICITADO : SolicitarPrestamoUseCase
    SOLICITADO --> RECHAZADO : CambiarEstadoPrestamoUseCase (rechazar)
    SOLICITADO --> APROBADO : Votos del Comité >= 2 (Quórum)
    APROBADO --> EN_PAPELEO : pasarAPapeleo (Vicepresidencia)
    APROBADO --> RECHAZADO : anular
    EN_PAPELEO --> DESEMBOLSADO : DesembolsarPrestamoUseCase (Tesorero)
    DESEMBOLSADO --> CANCELADO : Saldo capital + mora + interés == 0
```

### Regla de Múltiples Aprobaciones (Quórum del Comité de Crédito)
Para aprobar un préstamo se exige un quórum de al menos **2 miembros distintos del Comité de Crédito** (`PoliticaDeAcceso.APROBACIONES_REQUERIDAS = 2`).

- Cada aprobación registra el voto y el monto propuesto.
- Si los montos propuestos por los miembros varían, el sistema selecciona automáticamente el **monto más bajo** (`minOf(propuesto1, propuesto2)`), protegiendo la liquidez de la caja.

---

## 2.7 Gestión de Ahorros y Arqueo Físico de Caja

### 1. Registrar Aporte de Ahorro (`RegistrarAporteUseCase.kt`)
Registra transacciones de ahorro ordinario o aportaciones obligatorias. Valida que el socio destinatario pertenezca a la misma caja rural del usuario en sesión y genera un `Recibo` de confirmación.

### 2. Conciliación y Arqueo de Caja (`RealizarArqueoUseCase.kt`)
Permite al Tesorero y al Comité de Fiscalización verificar la coincidencia del dinero físico con el saldo contable digital.

#### Fórmula del Saldo Digital Esperado:
$$\text{SaldoEsperado} = \text{SaldoInicial} + (\text{Aportes} + \text{PagosCuotas}) - (|\text{Retiros}| + |\text{Desembolsos}|)$$

#### Regla de Discrepancias:
Si la diferencia entre el efectivo contado y el saldo esperado es distinta de cero ($|\text{Diferencia}| > 0.001$), la aplicación exige **obligatoriamente** el ingreso de un texto de observaciones para poder registrar el arqueo.

## 2.8 Custodia de efectivo por directivos

El efectivo de una caja puede estar físicamente bajo custodia del Presidente, Vicepresidente o Tesorero. La persona que registra una entrada o salida de efectivo debe ser quien recibe o entrega ese dinero; su identidad queda asociada al movimiento.

- El saldo disponible de cada custodio se calcula con sus movimientos de caja, las transferencias que envió y las que confirmó recibir.
- Al habilitar el control, cada custodio registra una sola vez el efectivo físico inicial que tiene. Esa apertura establece el saldo actual de referencia; movimientos anteriores quedan dentro de la apertura y solo los movimientos posteriores la afectan. La liquidez de caja se calcula desde la primera apertura registrada. Para evitar diferencias, la directiva debe registrar sus aperturas antes de continuar con los cobros y desembolsos. Los saldos de apertura no se editan luego.
- Un custodio puede enviar efectivo a otro directivo de la misma caja. Al iniciar la transferencia, el monto deja de estar disponible para quien lo envía y queda **en tránsito**.
- El saldo del destinatario aumenta solo cuando este confirma la recepción. La transferencia registra quién la inició, quién la confirmó y sus fechas.
- El remitente puede cancelar una transferencia pendiente solo si el efectivo no fue entregado; al cancelarla, el monto vuelve a su saldo disponible.
- El saldo total de la caja no cambia al transferir efectivo entre custodios. El efectivo en tránsito se muestra por separado hasta que se confirma o cancela.
- Para desembolsar un préstamo, el custodio que registra el egreso debe tener saldo suficiente. Los cobros recibidos aumentan el saldo del custodio que los registra.

La suma de los saldos disponibles de los custodios y del efectivo en tránsito debe coincidir con la liquidez contable de la caja.

---
*Fin de la Parte 2. Continúa en la Parte 3: Matriz de Seguridad, Autorización RBAC, Hashing de PIN y Biometría.*
