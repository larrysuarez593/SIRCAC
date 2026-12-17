package com.larrysuarez.sirca.domain.repository;

import com.larrysuarez.sirca.domain.model.CambioPendiente;
import java.util.List;

/**
 * Contrato para comunicarse con las Edge Functions de Supabase (sync-pair, sync-push, sync-pull).
 */
public interface ClienteSincronizacionRemota {

    String emparejarDispositivo(String codigoEmparejamiento, String idInstalacion);

    List<AcuseCambio> enviarCambios(String token, List<CambioPendiente> cambios);

    ResultadoPull obtenerCambios(String token, String cursorActual);

    final class AcuseCambio {
        private final String cambioId;
        private final boolean aceptado;
        private final String codigoConflicto;

        public AcuseCambio(String cambioId, boolean aceptado, String codigoConflicto) {
            this.cambioId = cambioId;
            this.aceptado = aceptado;
            this.codigoConflicto = codigoConflicto;
        }

        public String getCambioId() {
            return cambioId;
        }

        public boolean isAceptado() {
            return aceptado;
        }

        public String getCodigoConflicto() {
            return codigoConflicto;
        }
    }

    final class ResultadoPull {
        private final String nuevoCursor;
        private final List<CambioPendiente> cambios;

        public ResultadoPull(String nuevoCursor, List<CambioPendiente> cambios) {
            this.nuevoCursor = nuevoCursor;
            this.cambios = cambios;
        }

        public String getNuevoCursor() {
            return nuevoCursor;
        }

        public List<CambioPendiente> getCambios() {
            return cambios;
        }
    }
}
