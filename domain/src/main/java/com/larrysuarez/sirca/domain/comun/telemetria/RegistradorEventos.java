package com.larrysuarez.sirca.domain.comun.telemetria;

import java.util.List;

/**
 * Contrato multiplataforma para registrar eventos y metricas locales sin dependencias de red.
 */
public interface RegistradorEventos {
    void registrar(NivelEvento nivel, String modulo, String mensaje);

    void registrarConDuracion(NivelEvento nivel, String modulo, String mensaje, long duracionMs);

    List<EventoTelemetria> obtenerRecientes(int limite);

    String exportarJsonl();
}
