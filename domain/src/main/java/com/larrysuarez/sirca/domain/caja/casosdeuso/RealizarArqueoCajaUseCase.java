package com.larrysuarez.sirca.domain.caja.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioArqueosCaja;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;

import java.util.Objects;

/** Autoriza y persiste el conteo físico frente a la liquidez calculada de la caja. */
public final class RealizarArqueoCajaUseCase {
    private final RepositorioArqueosCaja arqueos;
    private final RepositorioSocios socios;
    private final GestorSesion sesion;

    public RealizarArqueoCajaUseCase(RepositorioArqueosCaja arqueos,
                                    RepositorioSocios socios, GestorSesion sesion) {
        this.arqueos = Objects.requireNonNull(arqueos);
        this.socios = Objects.requireNonNull(socios);
        this.sesion = Objects.requireNonNull(sesion);
    }

    public ArqueoCaja ejecutar(Dinero efectivoContado, String observaciones,
                              long ahoraEpochMillis, long ahoraMonotonoMillis) {
        if (efectivoContado == null || efectivoContado.esNegativo() || ahoraEpochMillis <= 0L) {
            throw new IllegalArgumentException("El monto contado y la fecha deben ser válidos");
        }
        String socioId = sesion.obtenerSesionActiva(ahoraMonotonoMillis)
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada"))
                .getSocioId();
        Socio operador = socios.obtenerPorId(socioId)
                .orElseThrow(() -> new SecurityException("El usuario no existe o está inactivo"));
        if (!operador.puede(Permiso.VER_REPORTES)) {
            throw new SecurityException("El cargo actual no puede registrar arqueos");
        }
        return arqueos.registrar(operador.getNombreCaja(), operador.getId(),
                efectivoContado, observaciones, ahoraEpochMillis);
    }
}
