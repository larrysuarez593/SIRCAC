package com.larrysuarez.sirca.domain.sincronizacion.contratos;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.ResultadoEmparejamiento;
import java.util.List;

/**
 * Contrato para comunicarse con las Edge Functions de Supabase (sync-pair, sync-push, sync-pull).
 */
public interface ClienteSincronizacionRemota {

    ResultadoEmparejamiento canjearCodigoEmparejamiento(String codigoEmparejamiento, String idInstalacion);

    /**
     * Solicita la vinculación de una nueva instalación usando la sesión autenticada
     * y el token de un dispositivo aprobado (enviado en el encabezado X-Device-Token).
     */
    ResultadoEmparejamiento solicitarVinculacionPorSesion(
            String jwtSesion,
            String tokenDispositivoAutorizante,
            String cajaId,
            String idInstalacion
    );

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
