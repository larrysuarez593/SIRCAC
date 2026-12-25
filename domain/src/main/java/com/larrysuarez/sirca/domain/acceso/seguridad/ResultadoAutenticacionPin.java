package com.larrysuarez.sirca.domain.acceso.seguridad;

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
    private final SesionAutenticada sesion;

    /** Crea resultados internos y exige una sesión solo para una autenticación correcta. */
    ResultadoAutenticacionPin(
            Tipo tipo,
            long esperaRestanteMillis,
            SesionAutenticada sesion
    ) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de resultado no puede ser null");
        }
        if (esperaRestanteMillis < 0L) {
            throw new IllegalArgumentException("El tiempo de espera no puede ser negativo");
        }
        if ((tipo == Tipo.AUTENTICADO) == (sesion == null)) {
            throw new IllegalArgumentException(
                    "Solo una autenticación correcta puede incluir una sesión"
            );
        }

        this.tipo = tipo;
        this.esperaRestanteMillis = esperaRestanteMillis;
        this.sesion = sesion;
    }

    /** @return resultado de la comprobación del PIN */
    public Tipo getTipo() {
        return tipo;
    }

    /** @return tiempo de bloqueo restante; cero si no existe un bloqueo activo */
    public long getEsperaRestanteMillis() {
        return esperaRestanteMillis;
    }

    /**
     * Devuelve la identidad activa tras un PIN correcto.
     *
     * @return sesión autenticada o null si el PIN no fue aceptado
     */
    public SesionAutenticada getSesion() {
        return sesion;
    }
}
