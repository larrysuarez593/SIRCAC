package com.larrysuarez.sirca.domain.aportes.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Objects;
import java.util.UUID;

/** Depósito de ahorro o aportación ordinaria de un socio. */
public final class Aporte {
    public static final String AHORRO = "AHORRO";
    public static final String APORTACION_ORDINARIA = "APORTACION_ORDINARIA";

    private final String id;
    private final String socioId;
    private final String nombreCaja;
    private final Dinero monto;
    private final String tipo;
    private final String observaciones;
    private final String registradoPor;
    private final long fechaMillis;

    private Aporte(String id, String socioId, String nombreCaja, Dinero monto, String tipo,
                   String observaciones, String registradoPor, long fechaMillis) {
        this.id = requerido(id, "id");
        this.socioId = requerido(socioId, "socioId");
        this.nombreCaja = requerido(nombreCaja, "nombreCaja");
        this.monto = Objects.requireNonNull(monto, "monto no puede ser null");
        if (!monto.esPositivo() || (!AHORRO.equals(tipo) && !APORTACION_ORDINARIA.equals(tipo))
                || fechaMillis <= 0L) {
            throw new IllegalArgumentException("El monto, tipo o fecha del aporte no son válidos");
        }
        this.tipo = tipo;
        this.observaciones = observaciones == null ? "" : observaciones.trim();
        this.registradoPor = requerido(registradoPor, "registradoPor");
        this.fechaMillis = fechaMillis;
    }

    public static Aporte crear(String socioId, String caja, Dinero monto, String tipo,
                               String observaciones, String registradoPor, long fechaMillis) {
        return new Aporte(UUID.randomUUID().toString(), socioId, caja, monto, tipo,
                observaciones, registradoPor, fechaMillis);
    }

    public static Aporte restaurar(String id, String socioId, String caja, Dinero monto,
                                   String tipo, String observaciones, String registradoPor,
                                   long fechaMillis) {
        return new Aporte(id, socioId, caja, monto, tipo, observaciones, registradoPor, fechaMillis);
    }

    private static String requerido(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException(campo + " es obligatorio");
        return valor.trim();
    }

    public String getId() { return id; }
    public String getSocioId() { return socioId; }
    public String getNombreCaja() { return nombreCaja; }
    public Dinero getMonto() { return monto; }
    public String getTipo() { return tipo; }
    public String getObservaciones() { return observaciones; }
    public String getRegistradoPor() { return registradoPor; }
    public long getFechaMillis() { return fechaMillis; }
}
