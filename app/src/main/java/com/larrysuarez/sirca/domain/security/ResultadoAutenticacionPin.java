package com.larrysuarez.sirca.domain.security;

/** Resultado de una comprobación de PIN, sin incluir datos secretos. */
public final class ResultadoAutenticacionPin {

    /** Resultado general de la operación de autenticación. */
    public enum Tipo {
        /** El PIN coincide y la sesión puede continuar. */
        AUTENTICADO,

        /** El PIN no coincide o el socio no tiene un PIN configurado. */
        PIN_INCORRECTO,

        /** Hay que esperar antes de permitir otra comprobación. */
        BLOQUEADO
    }

    private final Tipo tipo;
    private final long esperaRestanteMillis;

    /** Crea un resultado inmutable para que la interfaz pueda mostrar el estado. */
    public ResultadoAutenticacionPin(Tipo tipo, long esperaRestanteMillis) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de resultado no puede ser null");
        }
        if (esperaRestanteMillis < 0L) {
            throw new IllegalArgumentException("El tiempo de espera no puede ser negativo");
        }

        this.tipo = tipo;
        this.esperaRestanteMillis = esperaRestanteMillis;
    }

    /** @return resultado de la comprobación del PIN */
    public Tipo getTipo() {
        return tipo;
    }

    /** @return tiempo de bloqueo restante; cero si no existe un bloqueo activo */
    public long getEsperaRestanteMillis() {
        return esperaRestanteMillis;
    }
}
