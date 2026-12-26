package com.larrysuarez.sirca.domain.actividades.contratos;

import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion;
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno;

import java.util.List;

/** Puerto de dominio para grupos de turno y configuración de rotación mensual. */
public interface RepositorioGrupos {

    GrupoTurno crear(String caja, String nombre, List<String> socioIds);

    List<GrupoTurno> listar(String caja);

    void actualizarIntegrantes(String caja, String grupoId, List<String> socioIds);

    void mover(String caja, String grupoId, int desplazamiento);

    void configurarRotacion(String caja, long mesInicioMillis, boolean activa);

    ConfiguracionRotacion obtenerConfiguracion(String caja);

    GrupoTurno sugerir(String caja, long fechaMillis);
}
