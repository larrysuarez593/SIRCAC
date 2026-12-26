package com.larrysuarez.sirca.domain.actividades.modelo;

import java.util.Objects;

/** Pago parcial o total recibido para una actividad. */
public final class PagoActividad {
    private final String id;
    private final String actividadId;
    private final String socioId;
    private final String monto;
    private final String observacion;
    private final String registradoPor;
    private final long fechaMillis;

    public PagoActividad(String id, String actividadId, String socioId, String monto,
            String observacion, String registradoPor, long fechaMillis) {
        this.id = Objects.requireNonNull(id, "id");
        this.actividadId = Objects.requireNonNull(actividadId, "actividadId");
        this.socioId = Objects.requireNonNull(socioId, "socioId");
        this.monto = Objects.requireNonNull(monto, "monto");
        this.observacion = Objects.requireNonNull(observacion, "observacion");
        this.registradoPor = Objects.requireNonNull(registradoPor, "registradoPor");
        this.fechaMillis = fechaMillis;
    }

    public String getId() { return id; }
    public String getActividadId() { return actividadId; }
    public String getSocioId() { return socioId; }
    public String getMonto() { return monto; }
    public String getObservacion() { return observacion; }
    public String getRegistradoPor() { return registradoPor; }
    public long getFechaMillis() { return fechaMillis; }
}
