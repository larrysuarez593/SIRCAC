package com.larrysuarez.sirca.domain.finanzas;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.reglas.ReglasCaja;

import java.util.Objects;

/**
 * Calcula el capital, el interés y el total de una cuota mensual fija.
 * Esta clase pertenece al dominio y no depende de Android ni de la interfaz.
 */
public final class CalculadoraCuota {

    /** Reglas de tasas que se aplicarán a cada cálculo. */
    private final ReglasCaja reglas;

    /**
     * Crea una calculadora asociada a las reglas financieras de una caja.
     *
     * @param reglas tasas que se usarán para calcular las cuotas
     */
    public CalculadoraCuota(ReglasCaja reglas) {
        this.reglas = Objects.requireNonNull(reglas, "reglas no puede ser null");
    }

    /**
     * Calcula la parte de capital de una cuota dividiendo el monto base entre
     * el número de meses. El resultado se redondea a dos decimales.
     *
     * @param montoBase principal del préstamo
     * @param plazoMeses cantidad de cuotas mensuales
     * @return capital correspondiente a una cuota
     */
    public Dinero capitalCuota(Dinero montoBase, int plazoMeses) {
        validarEntrada(montoBase, plazoMeses);
        return montoBase.dividir(plazoMeses);
    }

    /**
     * Calcula el interés mensual fijo como la tasa global aplicada al monto base,
     * repartida entre todos los meses del plazo.
     *
     * @param montoBase principal del préstamo
     * @param plazoMeses cantidad de cuotas mensuales
     * @return interés correspondiente a una cuota
     */
    public Dinero interesCuota(Dinero montoBase, int plazoMeses) {
        validarEntrada(montoBase, plazoMeses);
        return montoBase
                .multiplicar(reglas.getTasaInteresTotal())
                .dividir(plazoMeses);
    }

    /**
     * Suma el capital y el interés mensual para obtener el importe de una cuota.
     *
     * @param montoBase principal del préstamo
     * @param plazoMeses cantidad de cuotas mensuales
     * @return importe total de una cuota
     */
    public Dinero cuotaMensual(Dinero montoBase, int plazoMeses) {
        return capitalCuota(montoBase, plazoMeses)
                .sumar(interesCuota(montoBase, plazoMeses));
    }

    /**
     * Evita cálculos sin monto o con un plazo que no permita repartir el préstamo.
     */
    private static void validarEntrada(Dinero montoBase, int plazoMeses) {
        Objects.requireNonNull(montoBase, "montoBase no puede ser null");

        if (plazoMeses <= 0) {
            throw new IllegalArgumentException("El plazo debe ser mayor que cero");
        }
    }
}
