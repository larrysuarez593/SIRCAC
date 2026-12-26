package com.larrysuarez.sirca.domain.sincronizacion.contratos;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import java.util.List;

/**
 * Contrato de persistencia para la bandeja de salida de sincronización.
 */
public interface RepositorioSincronizacion {

    void encolarCambio(CambioPendiente cambio);

    List<CambioPendiente> obtenerPendientes(int limite);

    void marcarSincronizado(String cambioId);

    void marcarConflicto(String cambioId, String codigoConflicto);

    int contarPendientes();
}
