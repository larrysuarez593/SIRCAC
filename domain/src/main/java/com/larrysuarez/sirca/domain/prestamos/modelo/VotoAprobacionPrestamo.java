package com.larrysuarez.sirca.domain.prestamos.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.PoliticaDeAcceso;

import java.util.Objects;

/** Voto individual de un miembro del comité con el monto de crédito que propone. */
public final class VotoAprobacionPrestamo {

    /** Identificador estable de la solicitud que recibe el voto. */
    private final String prestamoId;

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
    public VotoAprobacionPrestamo(
            String prestamoId,
            String miembroId,
            Cargo cargo,
            Dinero montoPropuesto
    ) {
        if (prestamoId == null || prestamoId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
        }
        if (miembroId == null || miembroId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del miembro no puede estar vacío");
        }
        if (!PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)) {
            throw new IllegalArgumentException("Solo puede votar un miembro del comité de crédito");
        }

        this.prestamoId = prestamoId.trim();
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

    /** Reconstruye un voto local y vuelve a validar cargo e importe persistidos. */
    public static VotoAprobacionPrestamo restaurarPersistido(
            String prestamoId,
            String miembroId,
            Cargo cargo,
            Dinero montoPropuesto
    ) {
        return new VotoAprobacionPrestamo(prestamoId, miembroId, cargo, montoPropuesto);
    }

    /** @return identificador de la solicitud asociada */
    public String getPrestamoId() {
        return prestamoId;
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
