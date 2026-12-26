package com.larrysuarez.sirca.domain.actividades.modelo;

import java.util.Objects;

/** Importe que un socio debe por productos o participaciones de una actividad. */
public final class CargoActividad {
    private final String id;
    private final String actividadId;
    private final String socioId;
    private final String concepto;
    private final int cantidad;
    private final String precioUnitario;
    private final String monto;
    private final String registradoPor;
    private final long fechaMillis;

    public CargoActividad(String id, String actividadId, String socioId, String concepto,
            int cantidad, String precioUnitario, String monto, String registradoPor,
            long fechaMillis) {
        this.id = Objects.requireNonNull(id, "id");
        this.actividadId = Objects.requireNonNull(actividadId, "actividadId");
        this.socioId = Objects.requireNonNull(socioId, "socioId");
        this.concepto = Objects.requireNonNull(concepto, "concepto");
        this.cantidad = cantidad;
        this.precioUnitario = Objects.requireNonNull(precioUnitario, "precioUnitario");
        this.monto = Objects.requireNonNull(monto, "monto");
        this.registradoPor = Objects.requireNonNull(registradoPor, "registradoPor");
        this.fechaMillis = fechaMillis;
    }

    public String getId() { return id; }
    public String getActividadId() { return actividadId; }
    public String getSocioId() { return socioId; }
    public String getConcepto() { return concepto; }
    public int getCantidad() { return cantidad; }
    public String getPrecioUnitario() { return precioUnitario; }
    public String getMonto() { return monto; }
    public String getRegistradoPor() { return registradoPor; }
    public long getFechaMillis() { return fechaMillis; }
}
