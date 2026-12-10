package com.larrysuarez.sirca.domain.finanzas;

import java.math.BigDecimal;
import java.util.Objects;

public final class ReglasCaja {

    public static final ReglasCaja ESTANDAR =
            new ReglasCaja(new BigDecimal("0.02"), new BigDecimal("0.02"));

    private final BigDecimal tasaInteresTotal;
    private final BigDecimal tasaMoraCuota;

    public ReglasCaja(BigDecimal tasaInteresTotal, BigDecimal tasaMoraCuota) {
        this.tasaInteresTotal = validarTasa(tasaInteresTotal, "tasaInteresTotal");
        this.tasaMoraCuota = validarTasa(tasaMoraCuota, "tasaMoraCuota");
    }

    private static BigDecimal validarTasa(BigDecimal tasa, String nombre) {
        Objects.requireNonNull(tasa, nombre + " no puede ser null");

        if (tasa.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(nombre + " no puede ser negativa");
        }

        return tasa;
    }

    public BigDecimal getTasaInteresTotal() {
        return tasaInteresTotal;
    }

    public BigDecimal getTasaMoraCuota() {
        return tasaMoraCuota;
    }
}