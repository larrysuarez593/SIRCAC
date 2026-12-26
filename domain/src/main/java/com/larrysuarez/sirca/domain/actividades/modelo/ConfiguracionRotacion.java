package com.larrysuarez.sirca.domain.actividades.modelo;

/** Configuración de activación y mes inicial de la rotación de grupos. */
public final class ConfiguracionRotacion {
    private final long mesInicioMillis;
    private final boolean activa;

    public ConfiguracionRotacion(long mesInicioMillis, boolean activa) {
        this.mesInicioMillis = mesInicioMillis;
        this.activa = activa;
    }

    public long getMesInicioMillis() { return mesInicioMillis; }
    public boolean getActiva() { return activa; }
}
