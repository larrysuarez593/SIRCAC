package com.larrysuarez.sirca.domain.comun.telemetria;

import java.util.Objects;

/**
 * Evento inmutable de telemetria o diagnostico local, portable entre plataformas JVM.
 */
public final class EventoTelemetria {
    private final long timestampMs;
    private final NivelEvento nivel;
    private final String modulo;
    private final String mensaje;
    private final Long duracionMs;

    public EventoTelemetria(
            long timestampMs,
            NivelEvento nivel,
            String modulo,
            String mensaje,
            Long duracionMs
    ) {
        this.timestampMs = timestampMs;
        this.nivel = Objects.requireNonNull(nivel, "nivel");
        this.modulo = normalizarTexto(modulo, "general");
        this.mensaje = normalizarTexto(mensaje, "");
        this.duracionMs = duracionMs;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public NivelEvento getNivel() {
        return nivel;
    }

    public String getModulo() {
        return modulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public Long getDuracionMs() {
        return duracionMs;
    }

    private static String normalizarTexto(String valor, String predeterminado) {
        if (valor == null) {
            return predeterminado;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? predeterminado : limpio;
    }
}
