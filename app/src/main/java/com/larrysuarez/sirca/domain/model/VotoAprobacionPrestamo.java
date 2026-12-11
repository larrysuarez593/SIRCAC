package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.security.Cargo;
import com.larrysuarez.sirca.domain.security.Permiso;
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso;

import java.util.Objects;

/** Voto individual de un miembro del comité con el monto de crédito que propone. */
public final class VotoAprobacionPrestamo {

    /** Identificador estable del miembro que emitió el voto. */
    private final String miembroId;

    /** Cargo declarado para el miembro al registrar el voto. */
    private final Cargo cargo;

    /** Principal máximo que el miembro propone autorizar. */
    private final Dinero montoPropuesto;

    /**
     * Crea un voto válido únicamente para un miembro del comité de crédito.
     *
     * @param miembroId identificador del miembro que vota
     * @param cargo cargo del miembro
     * @param montoPropuesto importe que propone aprobar
     */
    public VotoAprobacionPrestamo(String miembroId, Cargo cargo, Dinero montoPropuesto) {
        if (miembroId == null || miembroId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del miembro no puede estar vacío");
        }
        if (!PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)) {
            throw new IllegalArgumentException("Solo puede votar un miembro del comité de crédito");
        }

        this.miembroId = miembroId.trim();
        this.cargo = cargo;
        this.montoPropuesto = Objects.requireNonNull(
                montoPropuesto,
                "montoPropuesto no puede ser null"
        );
        if (!montoPropuesto.esPositivo()) {
            throw new IllegalArgumentException("El monto propuesto debe ser mayor que cero");
        }
    }

    /** @return identificador del miembro que emitió el voto */
    public String getMiembroId() {
        return miembroId;
    }

    /** @return cargo del miembro al emitir el voto */
    public Cargo getCargo() {
        return cargo;
    }

    /** @return importe propuesto para el crédito */
    public Dinero getMontoPropuesto() {
        return montoPropuesto;
    }
}
