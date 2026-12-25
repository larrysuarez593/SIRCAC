package com.larrysuarez.sirca.domain.acceso.seguridad;

import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;

import java.util.Objects;

/**
 * Aplica bloqueos progresivos por intentos de PIN fallidos, separados por socio.
 * El estado se delega a un almacén para que pueda sobrevivir al cierre de la app.
 */
public final class LimitadorIntentos {

    /** Número de fallos permitidos antes de iniciar bloqueos temporales. */
    public static final int FALLOS_ANTES_DEL_BLOQUEO = 5;

    /** Primer bloqueo después de alcanzar el límite de fallos. */
    public static final long BLOQUEO_INICIAL_MILLIS = 30_000L;

    /** Duración máxima de un bloqueo progresivo. */
    public static final long BLOQUEO_MAXIMO_MILLIS = 15 * 60_000L;

    /** Almacén persistente que conserva los intentos por socio. */
    private final AlmacenIntentosPin almacen;

    /**
     * Crea el limitador con el almacén que conservará los estados.
     *
     * @param almacen almacenamiento durable de intentos
     */
    public LimitadorIntentos(AlmacenIntentosPin almacen) {
        this.almacen = Objects.requireNonNull(almacen, "almacen no puede ser null");
    }

    /**
     * Comprueba si un socio puede intentar autenticarse en este momento.
     *
     * @param socioId identificador del socio
     * @param ahoraMillis instante actual en milisegundos
     * @return true si existe un bloqueo activo
     */
    public synchronized boolean estaBloqueado(String socioId, long ahoraMillis) {
        validarTiempo(ahoraMillis);
        return cargarEstado(socioId).estaBloqueado(ahoraMillis);
    }

    /**
     * Devuelve el tiempo que falta para permitir otro intento.
     *
     * @param socioId identificador del socio
     * @param ahoraMillis instante actual en milisegundos
     * @return milisegundos restantes de bloqueo, o cero si puede intentar
     */
    public synchronized long tiempoRestanteMillis(String socioId, long ahoraMillis) {
        validarTiempo(ahoraMillis);
        return cargarEstado(socioId).tiempoRestanteMillis(ahoraMillis);
    }

    /**
     * Registra un fallo y activa un bloqueo al quinto fallo consecutivo.
     * Cada bloqueo posterior duplica su duración hasta alcanzar quince minutos.
     * Los intentos enviados durante un bloqueo no aumentan el contador.
     *
     * @param socioId identificador del socio
     * @param ahoraMillis instante del fallo en milisegundos
     * @return estado actualizado que debe usarse para mostrar el tiempo de espera
     */
    public synchronized EstadoIntentosPin registrarFallo(String socioId, long ahoraMillis) {
        validarTiempo(ahoraMillis);
        String idValidado = validarSocioId(socioId);
        EstadoIntentosPin estadoActual = cargarEstado(idValidado);

        if (estadoActual.estaBloqueado(ahoraMillis)) {
            return estadoActual;
        }

        int fallos = Math.min(estadoActual.getFallosConsecutivos() + 1,
                fallosMaximosRegistrados());
        long duracionBloqueo = calcularDuracionBloqueo(fallos);
        long bloqueadoHasta = duracionBloqueo == 0L
                ? 0L
                : sumarConSaturacion(ahoraMillis, duracionBloqueo);

        EstadoIntentosPin nuevoEstado = new EstadoIntentosPin(fallos, bloqueadoHasta);
        almacen.guardar(idValidado, nuevoEstado);
        return nuevoEstado;
    }

    /**
     * Reinicia el contador después de autenticar correctamente al socio.
     *
     * @param socioId identificador del socio autenticado
     */
    public synchronized void registrarExito(String socioId) {
        almacen.guardar(validarSocioId(socioId), EstadoIntentosPin.sinFallos());
    }

    /** Carga el estado del socio y trata la ausencia de registro como estado inicial. */
    private EstadoIntentosPin cargarEstado(String socioId) {
        EstadoIntentosPin estado = almacen.cargar(validarSocioId(socioId));
        return estado == null ? EstadoIntentosPin.sinFallos() : estado;
    }

    /** Calcula el bloqueo exponencial sin superar el máximo configurado. */
    private static long calcularDuracionBloqueo(int fallos) {
        if (fallos < FALLOS_ANTES_DEL_BLOQUEO) {
            return 0L;
        }

        long duracion = BLOQUEO_INICIAL_MILLIS;
        int duplicaciones = fallos - FALLOS_ANTES_DEL_BLOQUEO;
        for (int indice = 0; indice < duplicaciones; indice++) {
            if (duracion >= BLOQUEO_MAXIMO_MILLIS / 2L) {
                return BLOQUEO_MAXIMO_MILLIS;
            }
            duracion *= 2L;
        }
        return Math.min(duracion, BLOQUEO_MAXIMO_MILLIS);
    }

    /** Limita el contador para que no crezca indefinidamente después del bloqueo máximo. */
    private static int fallosMaximosRegistrados() {
        int fallos = FALLOS_ANTES_DEL_BLOQUEO;
        long duracion = BLOQUEO_INICIAL_MILLIS;
        while (duracion < BLOQUEO_MAXIMO_MILLIS) {
            duracion = Math.min(duracion * 2L, BLOQUEO_MAXIMO_MILLIS);
            fallos++;
        }
        return fallos;
    }

    /** Evita desbordar el instante de fin ante valores extremos del reloj. */
    private static long sumarConSaturacion(long instante, long duracion) {
        if (instante > Long.MAX_VALUE - duracion) {
            return Long.MAX_VALUE;
        }
        return instante + duracion;
    }

    /** Asegura que el identificador del socio sea utilizable como clave persistente. */
    private static String validarSocioId(String socioId) {
        if (socioId == null || socioId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del socio no puede estar vacío");
        }
        return socioId.trim();
    }

    /** Evita usar marcas de tiempo negativas en los cálculos de bloqueo. */
    private static void validarTiempo(long ahoraMillis) {
        if (ahoraMillis < 0L) {
            throw new IllegalArgumentException("La hora actual no puede ser negativa");
        }
    }
}
