package com.larrysuarez.sirca.domain.prestamos.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.VotoAprobacionPrestamo;
import com.larrysuarez.sirca.domain.repository.RepositorioCargosSocio;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.PoliticaDeAcceso;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Objects;
import java.util.Optional;

/** Autoriza un voto consultando el cargo activo de la sesión, nunca uno ingresado por UI. */
public final class CrearVotoAprobacionUseCase {

    private final RepositorioCargosSocio cargosSocios;
    private final GestorSesion gestorSesion;

    /** Crea el caso de uso con el catálogo de cargos y la sesión de la aplicación. */
    public CrearVotoAprobacionUseCase(
            RepositorioCargosSocio cargosSocios,
            GestorSesion gestorSesion
    ) {
        this.cargosSocios = Objects.requireNonNull(
                cargosSocios,
                "cargosSocios no puede ser null"
        );
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
    }

    /**
     * Crea un voto solo si la sesión pertenece a un miembro activo del comité de crédito.
     * La consulta local debe ejecutarse fuera del hilo principal.
     */
    public VotoAprobacionPrestamo ejecutar(
            Prestamo prestamo,
            Dinero montoPropuesto,
            long ahoraMonotonoMillis
    ) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");
        if (prestamo.getEstado() != EstadoPrestamo.SOLICITADO) {
            throw new IllegalStateException("Solo se puede votar una solicitud pendiente");
        }
        Optional<SesionAutenticada> sesionEncontrada =
                gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (sesionEncontrada.isEmpty()) {
            throw new SecurityException("Se requiere una sesión autenticada para votar");
        }
        Objects.requireNonNull(montoPropuesto, "montoPropuesto no puede ser null");

        String socioId = sesionEncontrada.get().getSocioId();
        if (socioId.equals(prestamo.getSocioId())) {
            throw new SecurityException("No puedes votar la aprobación de tu propio préstamo");
        }
        Optional<Cargo> cargoEncontrado = cargosSocios.obtenerCargoActivo(socioId);
        if (cargoEncontrado == null || cargoEncontrado.isEmpty()) {
            throw new SecurityException("El socio no existe o no está activo en la caja");
        }

        Cargo cargo = cargoEncontrado.get();
        if (!PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)) {
            throw new SecurityException("El cargo actual no permite aprobar créditos");
        }

        return new VotoAprobacionPrestamo(
                prestamo.getId(),
                socioId,
                cargo,
                montoPropuesto
        );
    }
}
