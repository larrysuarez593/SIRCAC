package com.larrysuarez.sirca.domain.acceso.seguridad;

import java.util.Optional;

/** Mantiene una sesión en memoria y la cierra al vencer el periodo de inactividad. */
public final class GestorSesion {

    /** Tiempo máximo sin actividad permitido por la especificación de SIRCAC. */
    public static final long INACTIVIDAD_MAXIMA_MILLIS = 300_000L;

    private SesionAutenticada sesionActiva;
    private long ultimaActividadMillis;

    /** Inicia una sesión solo con un resultado de PIN correcto y de un solo uso. */
    public synchronized boolean iniciar(
            ResultadoAutenticacionPin resultado,
            long ahoraMonotonoMillis
    ) {
        validarInstante(ahoraMonotonoMillis);
        if (resultado == null
                || resultado.getTipo() != ResultadoAutenticacionPin.Tipo.AUTENTICADO) {
            return false;
        }

        SesionAutenticada nuevaSesion = resultado.getSesion();
        if (nuevaSesion == null || !nuevaSesion.consumir()) {
            return false;
        }

        sesionActiva = nuevaSesion;
        ultimaActividadMillis = ahoraMonotonoMillis;
        return true;
    }

    /** Devuelve la sesión vigente o la cierra si venció o el reloj retrocedió. */
    public synchronized Optional<SesionAutenticada> obtenerSesionActiva(
            long ahoraMonotonoMillis
    ) {
        validarInstante(ahoraMonotonoMillis);
        if (sesionActiva == null || estaVencida(ahoraMonotonoMillis)) {
            return Optional.empty();
        }
        return Optional.of(sesionActiva);
    }

    /** Actualiza el tiempo de actividad solo si la sesión todavía está vigente. */
    public synchronized boolean registrarActividad(long ahoraMonotonoMillis) {
        validarInstante(ahoraMonotonoMillis);
        if (sesionActiva == null || estaVencida(ahoraMonotonoMillis)) {
            return false;
        }
        ultimaActividadMillis = ahoraMonotonoMillis;
        return true;
    }

    /** Cierra la sesión y elimina la referencia al socio activo. */
    public synchronized void cerrar() {
        sesionActiva = null;
        ultimaActividadMillis = 0L;
    }

    /** Cierra la sesión cuando el tiempo avanzó demasiado o retrocedió. */
    private boolean estaVencida(long ahoraMonotonoMillis) {
        if (ahoraMonotonoMillis < ultimaActividadMillis
                || ahoraMonotonoMillis - ultimaActividadMillis >= INACTIVIDAD_MAXIMA_MILLIS) {
            cerrar();
            return true;
        }
        return false;
    }

    /** El reloj monotónico debe entregar milisegundos no negativos. */
    private static void validarInstante(long ahoraMonotonoMillis) {
        if (ahoraMonotonoMillis < 0L) {
            throw new IllegalArgumentException("El instante monotónico no puede ser negativo");
        }
    }
}
