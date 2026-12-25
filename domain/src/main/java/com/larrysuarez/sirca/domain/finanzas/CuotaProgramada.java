package com.larrysuarez.sirca.domain.finanzas;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Objects;

/**
 * Datos calculados para una cuota dentro del calendario de un préstamo.
 * La clase es inmutable para que una cuota ya generada no cambie por accidente.
 */
public final class CuotaProgramada {

    /** Posición de la cuota, comenzando por uno. */
    private final int numero;

    /** Fecha de vencimiento en milisegundos desde el inicio de Unix. */
    private final long vence;

    /** Importe total que se debe pagar en esta cuota. */
    private final Dinero cuota;

    /** Parte de interés incluida en la cuota. */
    private final Dinero interes;

    /** Parte de capital incluida en la cuota. */
    private final Dinero capital;

    /** Capital que queda pendiente después de aplicar esta cuota. */
    private final Dinero saldo;

    /**
     * Crea una cuota con todos sus valores calculados.
     *
     * @param numero posición de la cuota, empezando por uno
     * @param vence fecha de vencimiento en milisegundos
     * @param cuota importe total a pagar
     * @param interes parte de interés
     * @param capital parte de capital
     * @param saldo saldo de capital restante después de la cuota
     */
    public CuotaProgramada(
            int numero,
            long vence,
            Dinero cuota,
            Dinero interes,
            Dinero capital,
            Dinero saldo
    ) {
        if (numero <= 0) {
            throw new IllegalArgumentException("El número de cuota debe ser mayor que cero");
        }

        this.numero = numero;
        this.vence = vence;
        this.cuota = Objects.requireNonNull(cuota, "cuota no puede ser null");
        this.interes = Objects.requireNonNull(interes, "interes no puede ser null");
        this.capital = Objects.requireNonNull(capital, "capital no puede ser null");
        this.saldo = Objects.requireNonNull(saldo, "saldo no puede ser null");
    }

    /** @return número de esta cuota dentro del calendario */
    public int getNumero() {

        return numero;
    }

    /** @return vencimiento como milisegundos desde el inicio de Unix */
    public long getVence() {
        return vence;
    }

    /** @return importe total de la cuota */
    public Dinero getCuota() {
        return cuota;
    }

    /** @return parte de interés de la cuota */
    public Dinero getInteres() {
        return interes;
    }

    /** @return parte de capital de la cuota */
    public Dinero getCapital() {
        return capital;
    }

    /** @return capital pendiente después de la cuota */
    public Dinero getSaldo() {
        return saldo;
    }
}
