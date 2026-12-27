package com.larrysuarez.sirca.domain.caja.reglas;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Agrupa las tasas financieras que usa la caja rural.
 * Las tasas se expresan como proporciones: 0.02 representa un 2 %.
 */
public final class ReglasCaja {

    /**
     * Reglas iniciales definidas para una caja con interés y mora del 2 %.
     */
    public static final ReglasCaja ESTANDAR =
            new ReglasCaja(new BigDecimal("0.02"), new BigDecimal("0.02"));

    /**
     * Tasa global de interés que se aplica al monto base del préstamo.
     */
    private final BigDecimal tasaInteresTotal;

    /**
     * Tasa de mora que se aplica a una cuota vencida.
     */
    private final BigDecimal tasaMoraCuota;

    /**
     * Crea un conjunto de reglas con tasas propias de una caja.
     *
     * @param tasaInteresTotal tasa global de interés, expresada como proporción
     * @param tasaMoraCuota    tasa de mora por cuota vencida, expresada como proporción
     */
    public ReglasCaja(BigDecimal tasaInteresTotal, BigDecimal tasaMoraCuota) {
        this.tasaInteresTotal = validarTasa(tasaInteresTotal, "tasaInteresTotal");
        this.tasaMoraCuota = validarTasa(tasaMoraCuota, "tasaMoraCuota");
    }

    /**
     * Comprueba que una tasa esté presente y no sea negativa.
     *
     * @param tasa   tasa que se validará
     * @param nombre nombre del parámetro para el mensaje de error
     * @return la misma tasa validada
     */
    private static BigDecimal validarTasa(BigDecimal tasa, String nombre) {
        Objects.requireNonNull(tasa, nombre + " no puede ser null");

        if (tasa.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(nombre + " no puede ser negativa");
        }

        return tasa;
    }

    /**
     * @return tasa global de interés del préstamo
     */
    public BigDecimal getTasaInteresTotal() {
        return tasaInteresTotal;
    }

    /**
     * @return tasa de mora por cuota vencida
     */
    public BigDecimal getTasaMoraCuota() {
        return tasaMoraCuota;
    }
}
