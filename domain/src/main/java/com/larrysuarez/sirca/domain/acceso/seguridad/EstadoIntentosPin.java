package com.larrysuarez.sirca.domain.acceso.seguridad;

/**
 * Snapshot inmutable de los fallos consecutivos y del bloqueo de un socio.
 * La capa de datos debe persistir estos valores entre reinicios de la aplicación.
 */
public final class EstadoIntentosPin {

    private static final EstadoIntentosPin SIN_FALLOS = new EstadoIntentosPin(0, 0L);

    /** Cantidad de intentos fallidos consecutivos registrados. */
    private final int fallosConsecutivos;

    /** Instante hasta el cual se bloquea el acceso, en milisegundos. */
    private final long bloqueadoHastaMillis;

    /**
     * Crea un estado persistible del control de intentos.
     *
     * @param fallosConsecutivos cantidad de fallos acumulados
     * @param bloqueadoHastaMillis fin del bloqueo, o cero si no hay bloqueo
     */
    public EstadoIntentosPin(int fallosConsecutivos, long bloqueadoHastaMillis) {
        if (fallosConsecutivos < 0 || bloqueadoHastaMillis < 0L) {
            throw new IllegalArgumentException("El estado de intentos no puede tener valores negativos");
        }

        this.fallosConsecutivos = fallosConsecutivos;
        this.bloqueadoHastaMillis = bloqueadoHastaMillis;
    }

    /** @return estado inicial sin fallos ni bloqueo */
    public static EstadoIntentosPin sinFallos() {
        return SIN_FALLOS;
    }

    /** @return cantidad de intentos fallidos consecutivos */
    public int getFallosConsecutivos() {
        return fallosConsecutivos;
    }

    /** @return instante hasta el cual permanece bloqueado el acceso */
    public long getBloqueadoHastaMillis() {
        return bloqueadoHastaMillis;
    }

    /**
     * Indica si el bloqueo continúa activo en el instante recibido.
     *
     * @param ahoraMillis instante actual del reloj
     * @return true mientras la hora actual sea anterior al fin del bloqueo
     */
    public boolean estaBloqueado(long ahoraMillis) {
        return bloqueadoHastaMillis > ahoraMillis;
    }

    /**
     * Calcula cuánto falta para que venza el bloqueo.
     *
     * @param ahoraMillis instante actual del reloj
     * @return milisegundos restantes, o cero si ya está desbloqueado
     */
    public long tiempoRestanteMillis(long ahoraMillis) {
        return Math.max(0L, bloqueadoHastaMillis - ahoraMillis);
    }
}
