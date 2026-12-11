package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.security.Cargo;
import com.larrysuarez.sirca.domain.security.Permiso;
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso;
import com.larrysuarez.sirca.domain.security.RepositorioCargosSocio;
import com.larrysuarez.sirca.domain.security.SesionAutenticada;

import java.util.Objects;
import java.util.Optional;

/** Autoriza un voto consultando el cargo activo de la sesión, nunca uno ingresado por UI. */
public final class CrearVotoAprobacionUseCase {

    private final RepositorioCargosSocio cargosSocios;

    /** Crea el caso de uso con el catálogo confiable de cargos de socios. */
    public CrearVotoAprobacionUseCase(RepositorioCargosSocio cargosSocios) {
        this.cargosSocios = Objects.requireNonNull(
                cargosSocios,
                "cargosSocios no puede ser null"
        );
    }

    /**
     * Crea un voto solo si la sesión pertenece a un miembro activo del comité de crédito.
     *
     * @param prestamo solicitud que recibirá el voto
     * @param sesion identidad creada tras verificar el PIN
     * @param montoPropuesto importe propuesto para aprobación
     * @return voto asociado al préstamo, al socio autenticado y a su cargo actual
     */
    public VotoAprobacionPrestamo ejecutar(
            Prestamo prestamo,
            SesionAutenticada sesion,
            Dinero montoPropuesto
    ) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");
        if (prestamo.getEstado() != EstadoPrestamo.SOLICITADO) {
            throw new IllegalStateException("Solo se puede votar una solicitud pendiente");
        }
        if (sesion == null) {
            throw new SecurityException("Se requiere una sesión autenticada para votar");
        }
        Objects.requireNonNull(montoPropuesto, "montoPropuesto no puede ser null");

        Optional<Cargo> cargoEncontrado = cargosSocios.obtenerCargoActivo(sesion.getSocioId());
        if (cargoEncontrado == null || !cargoEncontrado.isPresent()) {
            throw new SecurityException("El socio no existe o no está activo en la caja");
        }

        Cargo cargo = cargoEncontrado.get();
        if (!PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)) {
            throw new SecurityException("El cargo actual no permite aprobar créditos");
        }

        return new VotoAprobacionPrestamo(
                prestamo.getId(),
                sesion.getSocioId(),
                cargo,
                montoPropuesto
        );
    }
}
