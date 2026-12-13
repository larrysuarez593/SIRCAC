package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calcula la participación y compensación de deuda de una persona en una actividad. */
public final class DistribucionActividad {
    private final int unidades;
    private final Dinero participacion;
    private final Dinero deuda;
    private final Dinero compensado;
    private final Dinero porRecibir;
    private final Dinero saldoPendiente;

    private DistribucionActividad(int unidades, Dinero participacion, Dinero deuda,
            Dinero compensado, Dinero porRecibir, Dinero saldoPendiente) {
        this.unidades = unidades;
        this.participacion = participacion;
        this.deuda = deuda;
        this.compensado = compensado;
        this.porRecibir = porRecibir;
        this.saldoPendiente = saldoPendiente;
    }

    public static DistribucionActividad calcular(Dinero resultadoActividad,
            int unidadesTotales, int unidadesSocio, Dinero deudaSocio) {
        if (resultadoActividad == null || deudaSocio == null || unidadesTotales <= 0
                || unidadesSocio < 0 || unidadesSocio > unidadesTotales
                || new BigDecimal(deudaSocio.toString()).signum() < 0) {
            throw new IllegalArgumentException("Los datos del reparto no son válidos");
        }
        Dinero parte = Dinero.de(new BigDecimal(resultadoActividad.toString())
                .multiply(BigDecimal.valueOf(unidadesSocio))
                .divide(BigDecimal.valueOf(unidadesTotales), 2, RoundingMode.HALF_UP));
        if (new BigDecimal(parte.toString()).signum() < 0) {
            Dinero perdida = Dinero.de(new BigDecimal(parte.toString()).abs().toString());
            return new DistribucionActividad(unidadesSocio, parte, deudaSocio,
                    Dinero.de("0.00"), Dinero.de("0.00"), deudaSocio.sumar(perdida));
        }
        Dinero ganancia = parte;
        Dinero compensado = ganancia.minimo(deudaSocio);
        Dinero restante = deudaSocio.restar(compensado);
        Dinero recibir = ganancia.restar(compensado);
        return new DistribucionActividad(unidadesSocio, parte, deudaSocio,
                compensado, recibir, restante);
    }

    public int getUnidades() { return unidades; }
    public Dinero getParticipacion() { return participacion; }
    public Dinero getDeuda() { return deuda; }
    public Dinero getCompensado() { return compensado; }
    public Dinero getPorRecibir() { return porRecibir; }
    public Dinero getSaldoPendiente() { return saldoPendiente; }
}
