package com.larrysuarez.sirca.domain.actividades.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Reparto aplicado de manera inmutable sobre una actividad de caja. */
public final class RepartoActividad {
    private final String actividadId;
    private final boolean acumularCentavos;
    private final Dinero residuo;
    private final String aplicadoPor;
    private final long fechaMillis;
    private final List<RepartoSocioActividad> desglose;

    public RepartoActividad(
            String actividadId,
            boolean acumularCentavos,
            Dinero residuo,
            String aplicadoPor,
            long fechaMillis,
            List<RepartoSocioActividad> desglose
    ) {
        this.actividadId = Objects.requireNonNull(actividadId, "actividadId");
        this.acumularCentavos = acumularCentavos;
        this.residuo = Objects.requireNonNull(residuo, "residuo");
        this.aplicadoPor = Objects.requireNonNull(aplicadoPor, "aplicadoPor");
        this.fechaMillis = fechaMillis;
        this.desglose = Collections.unmodifiableList(Objects.requireNonNull(desglose, "desglose"));
    }

    public String getActividadId() { return actividadId; }
    public boolean isAcumularCentavos() { return acumularCentavos; }
    public Dinero getResiduo() { return residuo; }
    public String getAplicadoPor() { return aplicadoPor; }
    public long getFechaMillis() { return fechaMillis; }
    public List<RepartoSocioActividad> getDesglose() { return desglose; }

    public Optional<RepartoSocioActividad> porSocio(String socioId) {
        if (socioId == null) return Optional.empty();
        for (RepartoSocioActividad item : desglose) {
            if (item.getSocioId().equals(socioId)) return Optional.of(item);
        }
        return Optional.empty();
    }

    public Dinero totalCompensado() {
        Dinero suma = Dinero.de("0.00");
        for (RepartoSocioActividad item : desglose) {
            suma = suma.sumar(item.getCompensado());
        }
        return suma;
    }

    public Dinero totalPorRecibir() {
        Dinero suma = Dinero.de("0.00");
        for (RepartoSocioActividad item : desglose) {
            suma = suma.sumar(item.getPorRecibir());
        }
        return suma;
    }
}
