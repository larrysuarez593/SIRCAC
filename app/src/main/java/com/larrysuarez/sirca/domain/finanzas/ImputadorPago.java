package com.larrysuarez.sirca.domain.finanzas;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.EstadoPrestamo;
import com.larrysuarez.sirca.domain.model.Prestamo;

import java.util.Objects;

/**
 * Distribuye los pagos en el orden de mora, interés y capital.
 * No modifica el préstamo recibido; devuelve un resultado con una copia actualizada.
 */
public final class ImputadorPago {

    /**
     * Aplica un pago a un préstamo desembolsado.
     * El excedente sobre la deuda se informa como no aplicado.
     *
     * @param prestamo préstamo que recibirá el pago
     * @param pago importe recibido
     * @return préstamo actualizado y desglose de importes
     */
    public ResultadoPago imputar(Prestamo prestamo, Dinero pago) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");
        Objects.requireNonNull(pago, "pago no puede ser null");

        if (prestamo.getEstado() != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalStateException("Solo se puede pagar un préstamo desembolsado");
        }
        if (pago.esNegativo()) {
            throw new IllegalArgumentException("El pago no puede ser negativo");
        }

        Dinero restante = pago;

        // Primero se cubre la mora acumulada.
        Dinero enMora = restante.minimo(prestamo.getMoraPendiente());
        restante = restante.restar(enMora);

        // El remanente se aplica al interés pendiente.
        Dinero enInteres = restante.minimo(prestamo.getInteresPendiente());
        restante = restante.restar(enInteres);

        // Finalmente, lo que queda reduce el capital del préstamo.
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
}
