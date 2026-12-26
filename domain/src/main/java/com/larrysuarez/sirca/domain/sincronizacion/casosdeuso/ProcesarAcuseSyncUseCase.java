package com.larrysuarez.sirca.domain.sincronizacion.casosdeuso;

import com.larrysuarez.sirca.domain.sincronizacion.contratos.RepositorioSincronizacion;
import java.util.Objects;

/**
 * Actualiza el estado de un cambio en la bandeja de salida tras recibir acuse de Supabase.
 */
public class ProcesarAcuseSyncUseCase {

    private final RepositorioSincronizacion repositorio;

    public ProcesarAcuseSyncUseCase(RepositorioSincronizacion repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio es obligatorio");
    }

    public void ejecutar(String cambioId, boolean aceptado, String codigoConflicto) {
        if (cambioId == null || cambioId.trim().isEmpty()) {
            throw new IllegalArgumentException("cambioId es obligatorio");
        }
        if (aceptado) {
            repositorio.marcarSincronizado(cambioId.trim());
            return;
        }
        String codigo = (codigoConflicto == null || codigoConflicto.trim().isEmpty())
                ? "CONFLICTO_DESCONOCIDO"
                : codigoConflicto.trim();
        repositorio.marcarConflicto(cambioId.trim(), codigo);
    }
}
