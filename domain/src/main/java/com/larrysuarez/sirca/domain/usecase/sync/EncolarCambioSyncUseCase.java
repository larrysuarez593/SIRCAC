package com.larrysuarez.sirca.domain.usecase.sync;

import com.larrysuarez.sirca.domain.model.CambioPendiente;
import com.larrysuarez.sirca.domain.model.EstadoCambioSync;
import com.larrysuarez.sirca.domain.repository.RepositorioSincronizacion;
import java.util.Objects;
import java.util.UUID;

/**
 * Encola un cambio local en la bandeja de salida para su posterior envío a Supabase.
 */
public class EncolarCambioSyncUseCase {

    private final RepositorioSincronizacion repositorio;

    public EncolarCambioSyncUseCase(RepositorioSincronizacion repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio es obligatorio");
    }

    public CambioPendiente ejecutar(
            String entidad,
            String entidadId,
            long versionLocal,
            long registradoEn,
            boolean eliminado,
            String datosJson
    ) {
        if (entidad == null || entidad.trim().isEmpty()) {
            throw new IllegalArgumentException("La entidad es obligatoria");
        }
        if (entidadId == null || entidadId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador de entidad es obligatorio");
        }
        CambioPendiente cambio = new CambioPendiente(
                UUID.randomUUID().toString(),
                entidad.trim(),
                entidadId.trim(),
                versionLocal,
                registradoEn,
                eliminado,
                datosJson,
                EstadoCambioSync.PENDIENTE,
                null
        );
        repositorio.encolarCambio(cambio);
        return cambio;
    }
}
