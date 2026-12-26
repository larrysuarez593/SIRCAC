package com.larrysuarez.sirca.socios.datos.locales;

import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;

/** Convierte entre el modelo de dominio y la fila de Room sin incluir PIN ni hash. */
final class SocioMapper {

    private SocioMapper() {
    }

    /** Convierte una fila local en un perfil de dominio. */
    static Socio aDominio(SocioEntity entity) {
        if (entity == null) {
            throw new IllegalArgumentException("La entidad de socio no puede ser null");
        }

        Cargo cargo;
        try {
            cargo = Cargo.valueOf(entity.cargo);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new IllegalStateException("El cargo almacenado para el socio no es válido", exception);
        }

        return new Socio(
                entity.id,
                entity.dni,
                entity.nombre,
                entity.telefono,
                cargo,
                entity.nombreCaja,
                entity.activo,
                entity.creadoEnMillis,
                entity.actualizadoEnMillis,
                entity.eliminado
        );
    }

    /** Convierte un perfil de dominio en una fila marcada para sincronización. */
    static SocioEntity deDominio(Socio socio) {
        if (socio == null) {
            throw new IllegalArgumentException("El socio no puede ser null");
        }

        SocioEntity entity = new SocioEntity();
        entity.id = socio.getId();
        entity.dni = socio.getDni();
        entity.nombre = socio.getNombre();
        entity.telefono = socio.getTelefono();
        entity.cargo = socio.getCargo().name();
        entity.nombreCaja = socio.getNombreCaja();
        entity.activo = socio.isActivo();
        entity.creadoEnMillis = socio.getCreadoEnMillis();
        entity.actualizadoEnMillis = socio.getActualizadoEnMillis();
        entity.eliminado = socio.estaEliminado();
        entity.estadoSync = "PENDIENTE";
        return entity;
    }
}
