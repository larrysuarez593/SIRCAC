package com.larrysuarez.sirca.domain.sincronizacion.modelo;

import java.util.Objects;

/**
 * Representa un cambio local pendiente de sincronización en la bandeja de salida.
 */
public class CambioPendiente {

    private final String cambioId;
    private final String entidad;
    private final String entidadId;
    private final long versionLocal;
    private final long registradoEn;
    private final boolean eliminado;
    private final String datosJson;
    private final EstadoCambioSync estado;
    private final String codigoConflicto;

    public CambioPendiente(
            String cambioId,
            String entidad,
            String entidadId,
            long versionLocal,
            long registradoEn,
            boolean eliminado,
            String datosJson,
            EstadoCambioSync estado,
            String codigoConflicto
    ) {
        this.cambioId = Objects.requireNonNull(cambioId, "cambioId es obligatorio");
        this.entidad = Objects.requireNonNull(entidad, "entidad es obligatoria");
        this.entidadId = Objects.requireNonNull(entidadId, "entidadId es obligatorio");
        this.versionLocal = versionLocal;
        this.registradoEn = registradoEn;
        this.eliminado = eliminado;
        this.datosJson = datosJson != null ? datosJson : "{}";
        this.estado = estado != null ? estado : EstadoCambioSync.PENDIENTE;
        this.codigoConflicto = codigoConflicto;
    }

    public String getCambioId() {
        return cambioId;
    }

    public String getEntidad() {
        return entidad;
    }

    public String getEntidadId() {
        return entidadId;
    }

    public long getVersionLocal() {
        return versionLocal;
    }

    public long getRegistradoEn() {
        return registradoEn;
    }

    public boolean isEliminado() {
        return eliminado;
    }

    public String getDatosJson() {
        return datosJson;
    }

    public EstadoCambioSync getEstado() {
        return estado;
    }

    public String getCodigoConflicto() {
        return codigoConflicto;
    }
}
