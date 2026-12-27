package com.larrysuarez.sirca.domain.caja.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Objects;
import java.util.UUID;

/** Ingreso o egreso contable de caja. */
public final class MovimientoCaja {

    public static final String TIPO_DESEMBOLSO = "DESEMBOLSO";
    public static final String TIPO_PAGO_CUOTA = "PAGO_CUOTA";
    public static final String TIPO_AHORRO = "AHORRO";
    public static final String TIPO_APORTACION_ORDINARIA = "APORTACION_ORDINARIA";

    private final String id;
    private final String socioId;
    private final String nombreCaja;
    private final Dinero monto;
    private final String referenciaId;
    private final String prestamoId;
    private final String tipo;
    private final String registradoPor;
    private final long fechaMillis;

    private MovimientoCaja(String id, String socioId, String nombreCaja, Dinero monto,
                           String referenciaId, String prestamoId, String tipo,
                           String registradoPor, long fechaMillis) {
        this.id = texto(id, "id");
        this.socioId = texto(socioId, "socioId");
        this.nombreCaja = texto(nombreCaja, "nombreCaja");
        this.referenciaId = texto(referenciaId, "referenciaId");
        this.tipo = texto(tipo, "tipo");
        boolean aporte = TIPO_AHORRO.equals(tipo) || TIPO_APORTACION_ORDINARIA.equals(tipo);
        this.prestamoId = aporte && (prestamoId == null || prestamoId.trim().isEmpty())
                ? null : texto(prestamoId, "prestamoId");
        this.registradoPor = texto(registradoPor, "registradoPor");
        this.monto = Objects.requireNonNull(monto, "monto no puede ser null");
        boolean signoValido = TIPO_DESEMBOLSO.equals(tipo)
                ? monto.esNegativo()
                : (TIPO_PAGO_CUOTA.equals(tipo) || aporte) && monto.esPositivo();
        if (!signoValido || fechaMillis <= 0L) {
            throw new IllegalArgumentException("El tipo de movimiento, su signo o fecha no son válidos");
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
                Dinero.de("0.00").restar(principal), prestamoId, prestamoId,
                TIPO_DESEMBOLSO, registradoPor, fechaMillis);
    }

    public static MovimientoCaja pagoCuota(String socioId, String nombreCaja, Dinero monto,
                                            String prestamoId, String registradoPor,
                                            long fechaMillis) {
        if (monto == null || !monto.esPositivo()) {
            throw new IllegalArgumentException("El pago debe ser mayor que cero");
        }
        return new MovimientoCaja(UUID.randomUUID().toString(), socioId, nombreCaja, monto,
                UUID.randomUUID().toString(), prestamoId, TIPO_PAGO_CUOTA,
                registradoPor, fechaMillis);
    }

    public static MovimientoCaja aporte(String id, String socioId, String nombreCaja,
                                        Dinero monto, String tipo, String registradoPor,
                                        long fechaMillis) {
        return new MovimientoCaja(id, socioId, nombreCaja, monto, id, null, tipo,
                registradoPor, fechaMillis);
    }

    /** Reconstruye una fila local validando tipo, signo, referencias y fecha. */
    public static MovimientoCaja restaurarPersistido(
            String id, String socioId, String nombreCaja, Dinero monto, String referenciaId,
            String prestamoId, String tipo, String registradoPor, long fechaMillis
    ) {
        return new MovimientoCaja(id, socioId, nombreCaja, monto, referenciaId, prestamoId,
                tipo, registradoPor, fechaMillis);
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
    public String getPrestamoId() { return prestamoId; }
    public String getTipo() { return tipo; }
    public String getRegistradoPor() { return registradoPor; }
    public long getFechaMillis() { return fechaMillis; }
}
