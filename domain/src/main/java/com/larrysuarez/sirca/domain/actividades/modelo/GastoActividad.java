package com.larrysuarez.sirca.domain.actividades.modelo;

import java.util.Objects;

/** Gasto pagado para organizar una actividad de recaudación. */
public final class GastoActividad {
    private final String id;
    private final String actividadId;
    private final String concepto;
    private final String monto;
    private final String pagadoPor;
    private final String registradoPor;
    private final long fechaMillis;

    public GastoActividad(String id, String actividadId, String concepto, String monto,
            String pagadoPor, String registradoPor, long fechaMillis) {
        this.id = Objects.requireNonNull(id, "id");
        this.actividadId = Objects.requireNonNull(actividadId, "actividadId");
        this.concepto = Objects.requireNonNull(concepto, "concepto");
        this.monto = Objects.requireNonNull(monto, "monto");
        this.pagadoPor = Objects.requireNonNull(pagadoPor, "pagadoPor");
        this.registradoPor = Objects.requireNonNull(registradoPor, "registradoPor");
        this.fechaMillis = fechaMillis;
    }

    public String getId() { return id; }
    public String getActividadId() { return actividadId; }
    public String getConcepto() { return concepto; }
    public String getMonto() { return monto; }
    public String getPagadoPor() { return pagadoPor; }
    public String getRegistradoPor() { return registradoPor; }
    public long getFechaMillis() { return fechaMillis; }
}
