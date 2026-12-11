package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;

import java.util.Objects;
import java.util.UUID;

/** Egreso de caja vinculado al desembolso de un préstamo. */
public final class MovimientoCaja {

    public static final String TIPO_DESEMBOLSO = "DESEMBOLSO";

    private final String id;
    private final String socioId;
    private final String nombreCaja;
    private final Dinero monto;
    private final String referenciaId;
    private final String registradoPor;
    private final long fechaMillis;

    private MovimientoCaja(String id, String socioId, String nombreCaja, Dinero monto,
                           String referenciaId, String registradoPor, long fechaMillis) {
        this.id = texto(id, "id");
        this.socioId = texto(socioId, "socioId");
        this.nombreCaja = texto(nombreCaja, "nombreCaja");
        this.referenciaId = texto(referenciaId, "referenciaId");
        this.registradoPor = texto(registradoPor, "registradoPor");
        this.monto = Objects.requireNonNull(monto, "monto no puede ser null");
        if (!monto.esNegativo() || fechaMillis <= 0L) {
            throw new IllegalArgumentException("El egreso debe ser negativo y tener fecha válida");
        }
        this.fechaMillis = fechaMillis;
    }

    public static MovimientoCaja desembolso(String socioId, String nombreCaja, Dinero principal,
                                             String prestamoId, String registradoPor,
                                             long fechaMillis) {
        Objects.requireNonNull(principal, "principal no puede ser null");
        if (!principal.esPositivo()) {
            throw new IllegalArgumentException("El principal debe ser mayor que cero");
        }
        return new MovimientoCaja(UUID.randomUUID().toString(), socioId, nombreCaja,
                Dinero.de("0.00").restar(principal), prestamoId, registradoPor, fechaMillis);
    }

    private static String texto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío");
        }
        return valor.trim();
    }

    public String getId() { return id; }
    public String getSocioId() { return socioId; }
    public String getNombreCaja() { return nombreCaja; }
    public Dinero getMonto() { return monto; }
    public String getReferenciaId() { return referenciaId; }
    public String getRegistradoPor() { return registradoPor; }
    public long getFechaMillis() { return fechaMillis; }
}
