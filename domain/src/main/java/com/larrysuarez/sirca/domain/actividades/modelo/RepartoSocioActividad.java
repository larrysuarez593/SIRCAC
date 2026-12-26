package com.larrysuarez.sirca.domain.actividades.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.math.BigDecimal;
import java.util.Objects;

/** Resultado individual del reparto de una actividad para un socio participante. */
public final class RepartoSocioActividad {
    private final String socioId;
    private final int unidades;
    private final Dinero participacion;
    private final Dinero deuda;
    private final Dinero compensado;
    private final Dinero porRecibir;
    private final Dinero saldoPendiente;

    public RepartoSocioActividad(
            String socioId,
            int unidades,
            Dinero participacion,
            Dinero deuda,
            Dinero compensado,
            Dinero porRecibir,
            Dinero saldoPendiente
    ) {
        this.socioId = Objects.requireNonNull(socioId, "socioId");
        if (unidades <= 0) throw new IllegalArgumentException("unidades debe ser mayor que cero");
        this.unidades = unidades;
        this.participacion = Objects.requireNonNull(participacion, "participacion");
        this.deuda = Objects.requireNonNull(deuda, "deuda");
        this.compensado = Objects.requireNonNull(compensado, "compensado");
        this.porRecibir = Objects.requireNonNull(porRecibir, "porRecibir");
        this.saldoPendiente = Objects.requireNonNull(saldoPendiente, "saldoPendiente");
    }

    public String getSocioId() { return socioId; }
    public int getUnidades() { return unidades; }
    public Dinero getParticipacion() { return participacion; }
    public Dinero getDeuda() { return deuda; }
    public Dinero getCompensado() { return compensado; }
    public Dinero getPorRecibir() { return porRecibir; }
    public Dinero getSaldoPendiente() { return saldoPendiente; }

    /** Devuelve el monto de pérdida asumida si el reparto fue negativo; cero si hubo ganancia. */
    public Dinero perdidaAsumida() {
        if (!participacion.esNegativo()) return Dinero.de("0.00");
        return Dinero.de(new BigDecimal(participacion.toString()).abs().toPlainString());
    }
}
