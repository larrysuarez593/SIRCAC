package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;

import java.util.Objects;

/**
 * Representa los datos financieros principales de un préstamo.
 * Es inmutable: los cambios de saldo o devengo producen una instancia nueva.
 */
public final class Prestamo {

    /** Identificador estable del préstamo. */
    private final String id;

    /** Principal originalmente financiado. */
    private final Dinero montoBase;

    /** Cantidad de cuotas mensuales acordadas. */
    private final int plazoMeses;

    /** Situación actual del préstamo dentro de su ciclo de vida. */
    private final EstadoPrestamo estado;

    /** Capital que aún debe el socio. */
    private final Dinero saldoPendiente;

    /** Vencimiento pendiente más cercano, expresado en milisegundos. */
    private final long proximoVencimiento;

    /** Mora acumulada que todavía no se ha pagado. */
    private final Dinero moraPendiente;

    /** Interés acumulado que todavía no se ha pagado. */
    private final Dinero interesPendiente;

    /**
     * Crea una copia completa del estado financiero del préstamo.
     *
     * @param id identificador estable del préstamo
     * @param montoBase principal originalmente financiado
     * @param plazoMeses cantidad de cuotas mensuales acordadas
     * @param estado estado actual del préstamo
     * @param saldoPendiente capital que aún debe el socio
     * @param proximoVencimiento próximo vencimiento en milisegundos
     * @param moraPendiente mora acumulada todavía no pagada
     * @param interesPendiente interés acumulado todavía no pagado
     */
    public Prestamo(
            String id,
            Dinero montoBase,
            int plazoMeses,
            EstadoPrestamo estado,
            Dinero saldoPendiente,
            long proximoVencimiento,
            Dinero moraPendiente,
            Dinero interesPendiente
    ) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador no puede estar vacío");
        }
        if (plazoMeses <= 0) {
            throw new IllegalArgumentException("El plazo debe ser mayor que cero");
        }

        this.id = id;
        this.montoBase = Objects.requireNonNull(montoBase, "montoBase no puede ser null");
        this.plazoMeses = plazoMeses;
        this.estado = Objects.requireNonNull(estado, "estado no puede ser null");
        this.saldoPendiente = Objects.requireNonNull(
                saldoPendiente,
                "saldoPendiente no puede ser null"
        );
        this.proximoVencimiento = proximoVencimiento;
        this.moraPendiente = Objects.requireNonNull(
                moraPendiente,
                "moraPendiente no puede ser null"
        );
        this.interesPendiente = Objects.requireNonNull(
                interesPendiente,
                "interesPendiente no puede ser null"
        );

        if (this.montoBase.esNegativo()
                || this.saldoPendiente.esNegativo()
                || this.moraPendiente.esNegativo()
                || this.interesPendiente.esNegativo()) {
            throw new IllegalArgumentException("Los importes del préstamo no pueden ser negativos");
        }
    }

    /** @return identificador estable del préstamo */
    public String getId() {
        return id;
    }

    /** @return principal originalmente financiado */
    public Dinero getMontoBase() {
        return montoBase;
    }

    /** @return cantidad de cuotas mensuales acordadas */
    public int getPlazoMeses() {
        return plazoMeses;
    }

    /** @return estado actual del préstamo */
    public EstadoPrestamo getEstado() {
        return estado;
    }

    /** @return capital que aún debe el socio */
    public Dinero getSaldoPendiente() {
        return saldoPendiente;
    }

    /** @return próximo vencimiento en milisegundos */
    public long getProximoVencimiento() {
        return proximoVencimiento;
    }

    /** @return mora acumulada que todavía no se ha pagado */
    public Dinero getMoraPendiente() {
        return moraPendiente;
    }

    /** @return interés acumulado que todavía no se ha pagado */
    public Dinero getInteresPendiente() {
        return interesPendiente;
    }

    /**
     * Devuelve una nueva instancia con los importes y la fecha actualizados
     * por el proceso de devengo. Solo se permite para préstamos desembolsados.
     *
     * @param nuevaMora mora acumulada después del devengo
     * @param nuevoInteres interés acumulado después del devengo
     * @param nuevoProximoVencimiento siguiente fecha de vencimiento
     * @return copia del préstamo con el devengo aplicado
     */
    public Prestamo conDevengo(
            Dinero nuevaMora,
            Dinero nuevoInteres,
            long nuevoProximoVencimiento
    ) {
        if (estado != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalStateException("Solo se puede devengar un préstamo desembolsado");
        }

        return new Prestamo(
                id,
                montoBase,
                plazoMeses,
                estado,
                saldoPendiente,
                nuevoProximoVencimiento,
                nuevaMora,
                nuevoInteres
        );
    }

    /**
     * Devuelve una copia con el resultado de un pago aplicado.
     * El préstamo cambia a CANCELADO cuando ya no queda capital, mora ni interés.
     *
     * @param nuevoSaldo capital pendiente después del pago
     * @param nuevaMora mora pendiente después del pago
     * @param nuevoInteres interés pendiente después del pago
     * @return copia del préstamo con los saldos actualizados
     */
    public Prestamo conPago(Dinero nuevoSaldo, Dinero nuevaMora, Dinero nuevoInteres) {
        if (estado != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalStateException("Solo se puede aplicar un pago a un préstamo desembolsado");
        }

        Objects.requireNonNull(nuevoSaldo, "nuevoSaldo no puede ser null");
        Objects.requireNonNull(nuevaMora, "nuevaMora no puede ser null");
        Objects.requireNonNull(nuevoInteres, "nuevoInteres no puede ser null");

        EstadoPrestamo nuevoEstado = EstadoPrestamo.DESEMBOLSADO;
        Dinero cero = Dinero.de("0.00");
        if (nuevoSaldo.equals(cero) && nuevaMora.equals(cero) && nuevoInteres.equals(cero)) {
            nuevoEstado = EstadoPrestamo.CANCELADO;
        }

        return new Prestamo(
                id,
                montoBase,
                plazoMeses,
                nuevoEstado,
                nuevoSaldo,
                proximoVencimiento,
                nuevaMora,
                nuevoInteres
        );
    }
}
