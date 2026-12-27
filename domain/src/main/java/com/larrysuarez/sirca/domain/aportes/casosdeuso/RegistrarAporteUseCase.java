package com.larrysuarez.sirca.domain.aportes.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.aportes.modelo.Aporte;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.aportes.contratos.RepositorioAportes;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;

import java.util.Objects;

/** Verifica sesión, permiso y pertenencia a caja antes de recibir un aporte. */
public final class RegistrarAporteUseCase {
    private final RepositorioAportes aportes;
    private final RepositorioSocios socios;
    private final GestorSesion sesion;

    public RegistrarAporteUseCase(RepositorioAportes aportes, RepositorioSocios socios,
                                  GestorSesion sesion) {
        this.aportes = Objects.requireNonNull(aportes);
        this.socios = Objects.requireNonNull(socios);
        this.sesion = Objects.requireNonNull(sesion);
    }

    public Aporte ejecutar(String socioId, Dinero monto, String tipo, String observaciones,
                           long ahoraEpochMillis, long ahoraMonotonoMillis) {
        if (monto == null || !monto.esPositivo() || ahoraEpochMillis <= 0L) {
            throw new IllegalArgumentException("El monto y la fecha deben ser válidos");
        }
        String actorId = sesion.obtenerSesionActiva(ahoraMonotonoMillis)
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada"))
                .getSocioId();
        Socio actor = socios.obtenerPorId(actorId)
                .orElseThrow(() -> new SecurityException("El operador no existe o está inactivo"));
        Socio socio = socios.obtenerPorId(socioId)
                .orElseThrow(() -> new IllegalArgumentException("El socio no existe"));
        if (!actor.puede(Permiso.REGISTRAR_AHORROS)) {
            throw new SecurityException("El cargo actual no puede registrar ahorros");
        }
        if (!actor.getNombreCaja().equalsIgnoreCase(socio.getNombreCaja())) {
            throw new SecurityException("El socio pertenece a otra caja");
        }
        if (!socio.esActivo()) {
            throw new IllegalArgumentException("Solo se pueden registrar aportes a socios activos");
        }
        return aportes.registrar(Aporte.crear(socio.getId(), actor.getNombreCaja(), monto,
                tipo, observaciones, actorId, ahoraEpochMillis));
    }
}
