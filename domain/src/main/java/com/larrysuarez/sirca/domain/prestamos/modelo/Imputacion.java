package com.larrysuarez.sirca.domain.prestamos.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Objects;

/**
 * Desglose inmutable de cómo se distribuyó un pago entre las deudas del préstamo.
 */
public final class Imputacion {

    /** Parte del pago destinada a cubrir mora. */
    private final Dinero enMora;

    /** Parte del pago destinada a cubrir interés. */
    private final Dinero enInteres;

    /** Parte del pago destinada a reducir capital. */
    private final Dinero enCapital;

    /** Parte del pago que excede la deuda y queda sin aplicar. */
    private final Dinero noAplicado;

    /**
     * Crea el desglose de un pago.
     *
     * @param enMora importe aplicado a mora
     * @param enInteres importe aplicado a interés
     * @param enCapital importe aplicado a capital
     * @param noAplicado excedente que no se aplicó al préstamo
     */
    public Imputacion(Dinero enMora, Dinero enInteres, Dinero enCapital, Dinero noAplicado) {
        this.enMora = Objects.requireNonNull(enMora, "enMora no puede ser null");
        this.enInteres = Objects.requireNonNull(enInteres, "enInteres no puede ser null");
        this.enCapital = Objects.requireNonNull(enCapital, "enCapital no puede ser null");
        this.noAplicado = Objects.requireNonNull(noAplicado, "noAplicado no puede ser null");
    }

    /** @return importe del pago aplicado a mora */
    public Dinero getEnMora() {
        return enMora;
    }

    /** @return importe del pago aplicado a interés */
    public Dinero getEnInteres() {
        return enInteres;
    }

    /** @return importe del pago aplicado a capital */
    public Dinero getEnCapital() {
        return enCapital;
    }

    /** @return parte del pago que quedó sin aplicar */
    public Dinero getNoAplicado() {
        return noAplicado;
    }

    /** @return suma de los importes aplicados a la deuda */
    public Dinero getTotalAplicado() {
        return enMora.sumar(enInteres).sumar(enCapital);
    }
}
