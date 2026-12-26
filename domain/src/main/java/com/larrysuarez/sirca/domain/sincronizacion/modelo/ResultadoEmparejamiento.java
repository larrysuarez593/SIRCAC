package com.larrysuarez.sirca.domain.sincronizacion.modelo;

import java.util.Objects;

/** Resultado de una solicitud o canje de emparejamiento devuelto por sync-pair. */
public final class ResultadoEmparejamiento {

    public static final int MIN_TOKEN_LENGTH = 32;
    public static final int MAX_TOKEN_LENGTH = 256;

    private final String token;
    private final EstadoDispositivo estado;
    private final String dispositivoId;

    public ResultadoEmparejamiento(String token, EstadoDispositivo estado, String dispositivoId) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("token es obligatorio");
        }
        String tokenLimpio = token.trim();
        if (tokenLimpio.length() < MIN_TOKEN_LENGTH || tokenLimpio.length() > MAX_TOKEN_LENGTH) {
            throw new IllegalArgumentException("El token devuelto tiene una longitud inválida");
        }
        this.token = tokenLimpio;
        this.estado = Objects.requireNonNull(estado, "estado es obligatorio");
        if (dispositivoId == null || dispositivoId.isBlank()) {
            this.dispositivoId = null;
        } else {
            this.dispositivoId = dispositivoId.trim();
        }
    }

    public String getToken() {
        return token;
    }

    public EstadoDispositivo getEstado() {
        return estado;
    }

    public String getDispositivoId() {
        return dispositivoId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ResultadoEmparejamiento)) {
            return false;
        }
        ResultadoEmparejamiento that = (ResultadoEmparejamiento) o;
        return token.equals(that.token)
                && estado == that.estado
                && Objects.equals(dispositivoId, that.dispositivoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(token, estado, dispositivoId);
    }

    @Override
    public String toString() {
        return "ResultadoEmparejamiento{estado=" + estado
                + ", dispositivoId=" + dispositivoId
                + ", token=***}";
    }
}
