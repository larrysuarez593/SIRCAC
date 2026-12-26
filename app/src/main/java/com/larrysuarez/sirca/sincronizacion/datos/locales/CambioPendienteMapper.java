package com.larrysuarez.sirca.sincronizacion.datos.locales;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoCambioSync;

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
