package com.larrysuarez.sirca.domain.actividades.casosdeuso;

import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion;
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioGrupos;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;

import java.util.List;
import java.util.Objects;

/** Administra grupos de turno y su rotación mensual bajo permiso de actividades. */
public final class GestionarGruposTurnoUseCase {

    public static final class EstadoGrupos {
        private final List<GrupoTurno> grupos;
        private final ConfiguracionRotacion configuracion;

        public EstadoGrupos(List<GrupoTurno> grupos, ConfiguracionRotacion configuracion) {
            this.grupos = grupos;
            this.configuracion = configuracion;
        }

        public List<GrupoTurno> getGrupos() { return grupos; }
        public ConfiguracionRotacion getConfiguracion() { return configuracion; }
    }

    private final RepositorioGrupos grupos;
    private final RepositorioSocios socios;
    private final GestorSesion sesion;

    public GestionarGruposTurnoUseCase(
            RepositorioGrupos grupos,
            RepositorioSocios socios,
            GestorSesion sesion
    ) {
        this.grupos = Objects.requireNonNull(grupos, "grupos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.sesion = Objects.requireNonNull(sesion, "sesion no puede ser null");
    }

    public EstadoGrupos crear(String nombre, List<String> socioIds, long ahoraMonotonoMillis) {
        Socio actor = actor(ahoraMonotonoMillis);
        grupos.crear(actor.getNombreCaja(), nombre, socioIds);
        return consultarEstado(actor.getNombreCaja());
    }

    public EstadoGrupos actualizarIntegrantes(
            String grupoId,
            List<String> socioIds,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        grupos.actualizarIntegrantes(actor.getNombreCaja(), grupoId, socioIds);
        return consultarEstado(actor.getNombreCaja());
    }

    public EstadoGrupos mover(String grupoId, int desplazamiento, long ahoraMonotonoMillis) {
        Socio actor = actor(ahoraMonotonoMillis);
        grupos.mover(actor.getNombreCaja(), grupoId, desplazamiento);
        return consultarEstado(actor.getNombreCaja());
    }

    public EstadoGrupos configurarRotacion(
            long mesInicioMillis,
            boolean activa,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        grupos.configurarRotacion(actor.getNombreCaja(), mesInicioMillis, activa);
        return consultarEstado(actor.getNombreCaja());
    }

    private EstadoGrupos consultarEstado(String caja) {
        return new EstadoGrupos(grupos.listar(caja), grupos.obtenerConfiguracion(caja));
    }

    private Socio actor(long ahoraMonotonoMillis) {
        String socioId = sesion.obtenerSesionActiva(ahoraMonotonoMillis)
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada"))
                .getSocioId();
        Socio actor = socios.obtenerPorId(socioId)
                .orElseThrow(() -> new SecurityException("El usuario no existe o está inactivo"));
        if (!actor.esActivo() || !actor.puede(Permiso.GESTIONAR_ACTIVIDADES)) {
            throw new SecurityException("El cargo actual no puede gestionar grupos de turno");
        }
        return actor;
    }
}
