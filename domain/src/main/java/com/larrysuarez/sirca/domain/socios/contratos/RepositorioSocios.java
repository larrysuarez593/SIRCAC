package com.larrysuarez.sirca.domain.socios.contratos;

import com.larrysuarez.sirca.domain.repository.RepositorioCargosSocio;

import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;

import java.util.List;
import java.util.Optional;

/** Puerto de dominio para el catálogo de socios y sus cargos actuales. */
public interface RepositorioSocios extends RepositorioCargosSocio {

    /**
     * Busca un socio por su identificador interno.
     *
     * @param socioId identificador estable
     * @return perfil si existe y no se eliminó lógicamente
     */
    Optional<Socio> obtenerPorId(String socioId);

    /** Busca un socio habilitado por documento y caja para iniciar sesión. */
    Optional<Socio> obtenerActivoPorDniYCaja(String dni, String nombreCaja);

    /** Indica si ya hay perfiles que impidan registrar otra caja como instalación inicial. */
    boolean haySociosRegistrados();

    /**
     * Busca el cargo solo cuando el socio está activo y no se eliminó.
     * La implementación debe consultar el catálogo persistente, no el cargo enviado por UI.
     *
     * @param socioId identificador obtenido de una sesión autenticada
     * @return cargo actual o vacío si no puede operar
     */
    @Override
    Optional<Cargo> obtenerCargoActivo(String socioId);

    /**
     * Guarda o actualiza un perfil aplicando la unicidad de DNI dentro de una caja.
     *
     * @param socio perfil que se almacenará
     * @throws IllegalStateException si el DNI ya pertenece a otro socio de la misma caja
     */
    void guardar(Socio socio);

    /** Lista los directivos activos autorizados a custodiar efectivo en una caja. */
    default List<Socio> listarCustodiosActivosPorCaja(String nombreCaja) {
        throw new UnsupportedOperationException("La consulta de custodios no está disponible");
    }

    /** Lista perfiles vigentes o inactivos para la pantalla administrativa. */
    default List<Socio> listarPorCaja(String nombreCaja) {
        throw new UnsupportedOperationException("La consulta de socios no está disponible");
    }

    /** Comprueba si la caja ya tiene un socio activo con ese cargo. */
    default boolean tieneCargoActivoPorCaja(String nombreCaja, Cargo cargo) {
        throw new UnsupportedOperationException("La consulta de cargos no está disponible");
    }

    default boolean existeDniPorCaja(String nombreCaja, String dni) {
        throw new UnsupportedOperationException("La consulta de documentos no está disponible");
    }

    /** Lista todas las filas de socios, incluidas las eliminadas, para auditoría o recuperación. */
    default List<Socio> listarTodos() {
        throw new UnsupportedOperationException("La consulta de socios no está disponible");
    }
}
