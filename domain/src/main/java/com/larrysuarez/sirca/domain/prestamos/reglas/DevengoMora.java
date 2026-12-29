package com.larrysuarez.sirca.domain.prestamos.reglas;

import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;

import com.larrysuarez.sirca.domain.finanzas.CalculadoraCuota;
import com.larrysuarez.sirca.domain.finanzas.CalendarioPagos;
import com.larrysuarez.sirca.domain.caja.reglas.ReglasCaja;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Calendar;
import java.util.Objects;

/**
 * Calcula el interés y la mora que se han acumulado hasta una fecha dada.
 * Solo procesa préstamos desembolsados que todavía tienen capital pendiente.
 */
public final class DevengoMora {

    private final ReglasCaja reglas;
    private final CalculadoraCuota calculadora;

    public DevengoMora(ReglasCaja reglas) {
        this.reglas = Objects.requireNonNull(reglas, "reglas no puede ser null");
        this.calculadora = new CalculadoraCuota(reglas);
    }

    public Prestamo devengar(Prestamo prestamo, long ahoraMillis, boolean cobrarCuota) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");
        if (!debeDevengar(prestamo)) {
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

        long hoy = inicioDelDia(ahoraMillis);
        AcumuladorDevengo acumulador = procesarVencimientos(
                prestamo,
                interesPorCuota,
                importeCuota,
                hoy,
                cobrarCuota
        );

        return prestamo.conDevengo(
                acumulador.mora,
                acumulador.interes,
                acumulador.vencimiento
        );
    }

    private static boolean debeDevengar(Prestamo prestamo) {
        return prestamo.getEstado() == EstadoPrestamo.DESEMBOLSADO
                && prestamo.getProximoVencimiento() > 0L
                && prestamo.getSaldoPendiente().esPositivo();
    }

    private AcumuladorDevengo procesarVencimientos(
            Prestamo prestamo,
            Dinero interesPorCuota,
            Dinero importeCuota,
            long hoy,
            boolean cobrarCuota
    ) {
        Dinero mora = prestamo.getMoraPendiente();
        Dinero interes = prestamo.getInteresPendiente();
        long vencimiento = prestamo.getProximoVencimiento();

        while (inicioDelDia(vencimiento) <= hoy) {
            interes = interes.sumar(interesPorCuota);
            if (inicioDelDia(vencimiento) < hoy) {
                mora = mora.sumar(importeCuota.multiplicar(reglas.getTasaMoraCuota()));
            }
            vencimiento = CalendarioPagos.sumarMes(vencimiento);
        }

        if (cobrarCuota && vencimiento == prestamo.getProximoVencimiento()) {
            interes = interes.sumar(interesPorCuota);
            vencimiento = CalendarioPagos.sumarMes(vencimiento);
        }

        return new AcumuladorDevengo(mora, interes, vencimiento);
    }

    private static final class AcumuladorDevengo {
        final Dinero mora;
        final Dinero interes;
        final long vencimiento;

        AcumuladorDevengo(Dinero mora, Dinero interes, long vencimiento) {
            this.mora = mora;
            this.interes = interes;
            this.vencimiento = vencimiento;
        }
    }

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
