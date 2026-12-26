package com.larrysuarez.sirca.domain.prestamos.reglas;

import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;


import java.util.Objects;

/** Resultado inmutable de aplicar un pago a un préstamo. */
public final class ResultadoPago {

    /** Préstamo actualizado después del cobro. */
    private final Prestamo prestamo;

    /** Desglose del pago según el orden de prelación. */
    private final Imputacion imputacion;

    /**
     * Crea el resultado de un pago.
     *
     * @param prestamo préstamo actualizado
     * @param imputacion desglose del importe pagado
     */
    public ResultadoPago(Prestamo prestamo, Imputacion imputacion) {
        this.prestamo = Objects.requireNonNull(prestamo, "prestamo no puede ser null");
        this.imputacion = Objects.requireNonNull(imputacion, "imputacion no puede ser null");
    }

    /** @return préstamo después de aplicar el pago */
    public Prestamo getPrestamo() {
        return prestamo;
    }

    /** @return detalle de cómo se distribuyó el pago */
    public Imputacion getImputacion() {
        return imputacion;
    }
}
