package com.larrysuarez.sirca.domain.prestamos.reglas;

import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Objects;

/**
 * Distribuye los pagos en el orden de mora, interés y capital.
 * No modifica el préstamo recibido; devuelve un resultado con una copia actualizada.
 */
public final class ImputadorPago {

    public ResultadoPago imputar(Prestamo prestamo, Dinero pago) {
        validarParametros(prestamo, pago);

        Dinero restante = pago;
        Dinero enMora = restante.minimo(prestamo.getMoraPendiente());
        restante = restante.restar(enMora);

        Dinero enInteres = restante.minimo(prestamo.getInteresPendiente());
        restante = restante.restar(enInteres);

        Dinero enCapital = restante.minimo(prestamo.getSaldoPendiente());
        restante = restante.restar(enCapital);

        Prestamo actualizado = prestamo.conPago(
                prestamo.getSaldoPendiente().restar(enCapital),
                prestamo.getMoraPendiente().restar(enMora),
                prestamo.getInteresPendiente().restar(enInteres)
        );
        Imputacion imputacion = new Imputacion(enMora, enInteres, enCapital, restante);

        return new ResultadoPago(actualizado, imputacion);
    }

    private static void validarParametros(Prestamo prestamo, Dinero pago) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");
        Objects.requireNonNull(pago, "pago no puede ser null");
        if (prestamo.getEstado() != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalStateException("Solo se puede pagar un préstamo desembolsado");
        }
        if (pago.esNegativo()) {
            throw new IllegalArgumentException("El pago no puede ser negativo");
        }
    }
}
