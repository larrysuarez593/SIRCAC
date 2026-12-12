package com.larrysuarez.sirca.domain.finanzas;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.EstadoPrestamo;
import com.larrysuarez.sirca.domain.model.Prestamo;

import java.util.Calendar;
import java.util.Objects;

/**
 * Calcula el interés y la mora que se han acumulado hasta una fecha dada.
 * Solo procesa préstamos desembolsados que todavía tienen capital pendiente.
 */
public final class DevengoMora {

    /** Tasas financieras configuradas para la caja. */
    private final ReglasCaja reglas;

    /** Calculadora usada para obtener los importes fijos de cada cuota. */
    private final CalculadoraCuota calculadora;

    /**
     * Crea el devengador con las reglas financieras y el calendario de pagos.
     *
     * @param reglas tasas de interés y mora de la caja
     */
    public DevengoMora(ReglasCaja reglas) {
        this.reglas = Objects.requireNonNull(reglas, "reglas no puede ser null");
        this.calculadora = new CalculadoraCuota(reglas);
    }

    /**
     * Acumula el interés por cada cuota vencida hasta la fecha indicada.
     * La mora se suma solo cuando el vencimiento fue antes del día de hoy.
     *
     * @param prestamo préstamo que se actualizará
     * @param ahoraMillis momento de cálculo en milisegundos
     * @param cobrarCuota si es true, permite devengar una cuota antes de su fecha
     * @return préstamo actualizado; el original permanece sin cambios
     */
    public Prestamo devengar(Prestamo prestamo, long ahoraMillis, boolean cobrarCuota) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");

        if (prestamo.getEstado() != EstadoPrestamo.DESEMBOLSADO
                || prestamo.getProximoVencimiento() <= 0L
                || !prestamo.getSaldoPendiente().esPositivo()) {
            return prestamo;
        }

        Dinero interesPorCuota = calculadora.interesCuota(
                prestamo.getMontoBase(),
                prestamo.getPlazoMeses()
        );
        Dinero importeCuota = calculadora.cuotaMensual(
                prestamo.getMontoBase(),
                prestamo.getPlazoMeses()
        );

        Dinero mora = prestamo.getMoraPendiente();
        Dinero interes = prestamo.getInteresPendiente();
        long vencimiento = prestamo.getProximoVencimiento();
        long hoy = inicioDelDia(ahoraMillis);
        boolean cuotaActualYaDevengada = interes.esPositivo();

        while (inicioDelDia(vencimiento) <= hoy) {
            interes = interes.sumar(interesPorCuota);

            // La mora se cobra una vez por cuota vencida, desde el día siguiente.
            if (!cuotaActualYaDevengada && inicioDelDia(vencimiento) < hoy) {
                mora = mora.sumar(importeCuota.multiplicar(reglas.getTasaMoraCuota()));
            }
            cuotaActualYaDevengada = false;

            vencimiento = CalendarioPagos.sumarMes(vencimiento);
        }

        // Si no había una cuota vencida, cobrar hoy puede devengar la cuota actual.
        if (cobrarCuota && vencimiento == prestamo.getProximoVencimiento()
                && !cuotaActualYaDevengada) {
            interes = interes.sumar(interesPorCuota);
            vencimiento = CalendarioPagos.sumarMes(vencimiento);
        }

        return prestamo.conDevengo(mora, interes, vencimiento);
    }

    /**
     * Convierte un instante en el comienzo de su día en la zona horaria local.
     */
    private static long inicioDelDia(long fechaMillis) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(fechaMillis);
        calendario.set(Calendar.HOUR_OF_DAY, 0);
        calendario.set(Calendar.MINUTE, 0);
        calendario.set(Calendar.SECOND, 0);
        calendario.set(Calendar.MILLISECOND, 0);
        return calendario.getTimeInMillis();
    }
}
