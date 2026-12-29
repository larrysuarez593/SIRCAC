package com.larrysuarez.sirca.domain.caja.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import java.util.Objects;
import java.util.UUID;

/** Traspaso de efectivo entre dos custodios de una misma caja. */
public final class TransferenciaEfectivo {

    public enum Estado { PENDIENTE, RECIBIDA, CANCELADA }

    private final String id;
    private final String nombreCaja;
    private final String remitenteId;
    private final String destinatarioId;
    private final Dinero monto;
    private final Estado estado;
    private final long creadaEnMillis;
    private final long resueltaEnMillis;
    private final String resueltaPor;

    private TransferenciaEfectivo(
            String id,
            String nombreCaja,
            String remitenteId,
            String destinatarioId,
            Dinero monto,
            Estado estado,
            long creadaEnMillis,
            long resueltaEnMillis,
            String resueltaPor
    ) {
        this.id = obligatorio(id, "id");
        this.nombreCaja = obligatorio(nombreCaja, "nombreCaja");
        this.remitenteId = obligatorio(remitenteId, "remitenteId");
        this.destinatarioId = obligatorio(destinatarioId, "destinatarioId");
        if (this.remitenteId.equals(this.destinatarioId)) {
            throw new IllegalArgumentException("El remitente y destinatario deben ser distintos");
        }
        this.monto = Objects.requireNonNull(monto, "monto no puede ser null");
        this.estado = Objects.requireNonNull(estado, "estado no puede ser null");
        if (!monto.esPositivo() || creadaEnMillis <= 0L || resueltaEnMillis < 0L) {
            throw new IllegalArgumentException("El monto o las fechas de transferencia no son válidos");
        }
        if (estado == Estado.PENDIENTE && (resueltaEnMillis != 0L || resueltaPor != null)) {
            throw new IllegalArgumentException("Una transferencia pendiente no puede estar resuelta");
        }
        if (estado != Estado.PENDIENTE
                && (resueltaEnMillis <= 0L || resueltaPor == null || resueltaPor.trim().isEmpty())) {
            throw new IllegalArgumentException("Una transferencia resuelta requiere actor y fecha");
        }
        this.creadaEnMillis = creadaEnMillis;
        this.resueltaEnMillis = resueltaEnMillis;
        this.resueltaPor = resueltaPor == null ? null : resueltaPor.trim();
    }

    public static TransferenciaEfectivo pendiente(
            String nombreCaja,
            String remitenteId,
            String destinatarioId,
            Dinero monto,
            long creadaEnMillis
    ) {
        return new TransferenciaEfectivo(
                UUID.randomUUID().toString(), nombreCaja, remitenteId, destinatarioId,
                monto, Estado.PENDIENTE, creadaEnMillis, 0L, null
        );
    }

    public static TransferenciaEfectivo restaurar(
            String id,
            String nombreCaja,
            String remitenteId,
            String destinatarioId,
            Dinero monto,
            Estado estado,
            long creadaEnMillis,
            long resueltaEnMillis,
            String resueltaPor
    ) {
        return new TransferenciaEfectivo(
                id, nombreCaja, remitenteId, destinatarioId, monto, estado,
                creadaEnMillis, resueltaEnMillis, resueltaPor
        );
    }

    public TransferenciaEfectivo confirmar(String actorId, long ahoraMillis) {
        if (estado != Estado.PENDIENTE || !destinatarioId.equals(actorId)) {
            throw new IllegalStateException("Solo el destinatario puede confirmar una transferencia pendiente");
        }
        return new TransferenciaEfectivo(
                id, nombreCaja, remitenteId, destinatarioId, monto, Estado.RECIBIDA,
                creadaEnMillis, ahoraMillis, actorId
        );
    }

    public TransferenciaEfectivo cancelar(String actorId, long ahoraMillis) {
        if (estado != Estado.PENDIENTE || !remitenteId.equals(actorId)) {
            throw new IllegalStateException("Solo el remitente puede cancelar una transferencia pendiente");
        }
        return new TransferenciaEfectivo(
                id, nombreCaja, remitenteId, destinatarioId, monto, Estado.CANCELADA,
                creadaEnMillis, ahoraMillis, actorId
        );
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío");
        }
        return valor.trim();
    }

    public String getId() { return id; }
    public String getNombreCaja() { return nombreCaja; }
    public String getRemitenteId() { return remitenteId; }
    public String getDestinatarioId() { return destinatarioId; }
    public Dinero getMonto() { return monto; }
    public Estado getEstado() { return estado; }
    public long getCreadaEnMillis() { return creadaEnMillis; }
    public long getResueltaEnMillis() { return resueltaEnMillis; }
    public String getResueltaPor() { return resueltaPor; }
}
