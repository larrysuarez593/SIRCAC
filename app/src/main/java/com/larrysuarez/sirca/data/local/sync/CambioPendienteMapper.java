package com.larrysuarez.sirca.data.local.sync;

import com.larrysuarez.sirca.domain.model.CambioPendiente;
import com.larrysuarez.sirca.domain.model.EstadoCambioSync;

/**
 * Convierte entre {@link CambioPendiente} de dominio y {@link CambioPendienteEntity} de Room.
 */
public final class CambioPendienteMapper {

    private CambioPendienteMapper() {
    }

    public static CambioPendienteEntity aEntidad(CambioPendiente modelo) {
        CambioPendienteEntity entidad = new CambioPendienteEntity();
        entidad.cambioId = modelo.getCambioId();
        entidad.entidad = modelo.getEntidad();
        entidad.entidadId = modelo.getEntidadId();
        entidad.versionLocal = modelo.getVersionLocal();
        entidad.registradoEn = modelo.getRegistradoEn();
        entidad.eliminado = modelo.isEliminado();
        entidad.datosJson = modelo.getDatosJson();
        entidad.estado = modelo.getEstado().name();
        entidad.codigoConflicto = modelo.getCodigoConflicto();
        return entidad;
    }

    public static CambioPendiente aModelo(CambioPendienteEntity entidad) {
        return new CambioPendiente(
                entidad.cambioId,
                entidad.entidad,
                entidad.entidadId,
                entidad.versionLocal,
                entidad.registradoEn,
                entidad.eliminado,
                entidad.datosJson,
                EstadoCambioSync.valueOf(entidad.estado),
                entidad.codigoConflicto
        );
    }
}
