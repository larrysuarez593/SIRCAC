package com.larrysuarez.sirca.domain.repository;

import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;

import java.util.Optional;

/** Consulta los cargos de socios activos desde el catálogo confiable de la caja. */
public interface RepositorioCargosSocio {

    /**
     * Busca el cargo actual de un socio activo.
     *
     * @param socioId identificador proveniente de una sesión autenticada
     * @return cargo actual o vacío si el socio no existe, está inactivo o fue eliminado
     */
    Optional<Cargo> obtenerCargoActivo(String socioId);
}
