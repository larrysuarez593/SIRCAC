package com.larrysuarez.sirca.domain.finanzas;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Genera el calendario mensual de pagos de un préstamo.
 * Cada vencimiento se calcula sumando un mes al vencimiento anterior. Si el día
 * no existe en el mes siguiente, Calendar ajusta la fecha al último día de ese mes.
 */
public final class CalendarioPagos {

    /**
     * Servicio del dominio que calcula capital e interés de cada cuota.
     */
    private final CalculadoraCuota calculadora;

    /**
     * Crea un calendario que usa la calculadora financiera recibida.
     *
     * @param calculadora lógica para calcular las partes de cada cuota
     */
    public CalendarioPagos(CalculadoraCuota calculadora) {
        this.calculadora = Objects.requireNonNull(
                calculadora,
                "calculadora no puede ser null"
        );
    }

    /**
     * Avanza una fecha un mes calendario conservando su hora local.
     * Calendar ajusta automáticamente días como el 31 al último día del mes destino.
     *
     * @param fechaMillis fecha en milisegundos desde el inicio de Unix
     * @return fecha un mes después
     */
    public static long sumarMes(long fechaMillis) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(fechaMillis);
        calendario.add(Calendar.MONTH, 1);
        return calendario.getTimeInMillis();
    }

    /**
     * Construye todas las cuotas y ajusta el capital de la última para que el
     * saldo final sea exactamente cero, incluso cuando hubo redondeos.
     *
     * @param montoBase    principal del préstamo
     * @param plazoMeses   cantidad de cuotas mensuales
     * @param inicioMillis fecha base desde la que se calcula el primer vencimiento
     * @return lista inmutable de cuotas ordenadas por vencimiento
     */
    public List<CuotaProgramada> tabla(Dinero montoBase, int plazoMeses, long inicioMillis) {
        Objects.requireNonNull(montoBase, "montoBase no puede ser null");

        if (plazoMeses <= 0) {
            throw new IllegalArgumentException("El plazo debe ser mayor que cero");
        }

        Dinero capitalNormal = calculadora.capitalCuota(montoBase, plazoMeses);
        Dinero interes = calculadora.interesCuota(montoBase, plazoMeses);
        Dinero saldo = montoBase;
        long vence = inicioMillis;
        List<CuotaProgramada> cuotas = new ArrayList<>(plazoMeses);

        for (int numero = 1; numero <= plazoMeses; numero++) {
            vence = sumarMes(vence);

            // La última cuota recibe el saldo restante para absorber centavos de redondeo.
            Dinero capital = numero == plazoMeses ? saldo : capitalNormal;
            saldo = saldo.restar(capital);
            Dinero importeCuota = capital.sumar(interes);

            cuotas.add(new CuotaProgramada(
                    numero,
                    vence,
                    importeCuota,
                    interes,
                    capital,
                    saldo
            ));
        }

        return Collections.unmodifiableList(cuotas);
    }
}
