package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.security.Permiso;
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Aplica las transiciones permitidas en el ciclo de vida de un préstamo.
 * Cada operación devuelve una instancia nueva y conserva intacto el original.
 */
public final class TransicionesPrestamo {

    /** No se instancia: las transiciones son operaciones independientes. */
    private TransicionesPrestamo() {
    }

    /**
     * Aprueba una solicitud con votos válidos de miembros distintos del comité.
     * El principal autorizado será el menor de los montos propuestos.
     *
     * @param prestamo préstamo que se aprobará
     * @param votos votos del comité, cada uno asociado a su miembro y monto propuesto
     * @return copia aprobada que conserva el monto solicitado y registra el principal aprobado
     */
    public static Prestamo aprobar(
            Prestamo prestamo,
            Collection<VotoAprobacionPrestamo> votos
    ) {
        validarEstado(prestamo, EstadoPrestamo.SOLICITADO, "aprobar");
        Objects.requireNonNull(votos, "votos no puede ser null");
        List<VotoAprobacionPrestamo> votosCopia = new ArrayList<>(votos);

        Set<String> miembrosQueVotaron = new HashSet<>();
        Dinero montoAprobado = null;
        for (VotoAprobacionPrestamo voto : votosCopia) {
            if (voto == null) {
                throw new IllegalArgumentException("La lista de votos no puede contener valores null");
            }
            if (!prestamo.getId().equals(voto.getPrestamoId())) {
                throw new IllegalArgumentException("El voto pertenece a otra solicitud de préstamo");
            }
            if (!PoliticaDeAcceso.puede(voto.getCargo(), Permiso.APROBAR_CREDITO)) {
                throw new SecurityException("El cargo del voto no puede aprobar créditos");
            }
            if (!miembrosQueVotaron.add(voto.getMiembroId())) {
                throw new IllegalArgumentException("Cada miembro del comité solo puede votar una vez");
            }
            if (!voto.getMontoPropuesto().minimo(prestamo.getMontoSolicitado())
                    .equals(voto.getMontoPropuesto())) {
                throw new IllegalArgumentException(
                        "El monto propuesto no puede superar el monto solicitado"
                );
            }
            montoAprobado = montoAprobado == null
                    ? voto.getMontoPropuesto()
                    : montoAprobado.minimo(voto.getMontoPropuesto());
        }

        if (miembrosQueVotaron.size() < PoliticaDeAcceso.APROBACIONES_REQUERIDAS) {
            throw new IllegalArgumentException(
                    "Se requieren al menos dos votos de miembros distintos del comité de crédito"
            );
        }

        return prestamo.conAprobacion(montoAprobado, votosCopia);
    }

    /**
     * Envía un préstamo aprobado al proceso de preparación del desembolso.
     *
     * @param prestamo préstamo aprobado
     * @return copia del préstamo en estado EN_PAPELEO
     */
    public static Prestamo pasarAPapeleo(Prestamo prestamo) {
        validarEstado(prestamo, EstadoPrestamo.APROBADO, "pasar a papeleo");
        return prestamo.conEstado(EstadoPrestamo.EN_PAPELEO);
    }

    /**
     * Registra el desembolso e inicia el saldo de capital pendiente.
     *
     * @param prestamo préstamo que ya está en preparación
     * @param primerVencimientoMillis fecha del primer vencimiento
     * @return copia desembolsada con el principal como saldo pendiente
     */
    public static Prestamo desembolsar(Prestamo prestamo, long primerVencimientoMillis) {
        validarEstado(prestamo, EstadoPrestamo.EN_PAPELEO, "desembolsar");

        if (!prestamo.getMontoBase().esPositivo()) {
            throw new IllegalArgumentException("El monto del préstamo debe ser mayor que cero");
        }
        if (primerVencimientoMillis <= 0L) {
            throw new IllegalArgumentException("El primer vencimiento debe ser una fecha válida");
        }

        return new Prestamo(
                prestamo.getId(),
                prestamo.getMontoSolicitado(),
                prestamo.getMontoBase(),
                prestamo.getPlazoMeses(),
                EstadoPrestamo.DESEMBOLSADO,
                prestamo.getMontoBase(),
                primerVencimientoMillis,
                Dinero.de("0.00"),
                Dinero.de("0.00"),
                prestamo.getAprobaciones()
        );
    }

    /**
     * Rechaza una solicitud pendiente o anula una aprobación antes del papeleo.
     *
     * @param prestamo solicitud que se rechazará
     * @return copia del préstamo en estado RECHAZADO
     */
    public static Prestamo rechazar(Prestamo prestamo) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");

        if (prestamo.getEstado() != EstadoPrestamo.SOLICITADO
                && prestamo.getEstado() != EstadoPrestamo.APROBADO) {
            throw new IllegalStateException(
                    "Solo se puede rechazar un préstamo solicitado o aprobado"
            );
        }

        return copiarConEstado(prestamo, EstadoPrestamo.RECHAZADO);
    }

    /**
     * Verifica que el préstamo no sea nulo y esté en el estado requerido.
     */
    private static void validarEstado(
            Prestamo prestamo,
            EstadoPrestamo estadoRequerido,
            String operacion
    ) {
        Objects.requireNonNull(prestamo, "prestamo no puede ser null");

        if (prestamo.getEstado() != estadoRequerido) {
            throw new IllegalStateException(
                    "No se puede " + operacion + " un préstamo en estado " + prestamo.getEstado()
            );
        }
    }

    /** Crea una copia del préstamo conservando sus importes y cambiando su estado. */
    private static Prestamo copiarConEstado(Prestamo prestamo, EstadoPrestamo nuevoEstado) {
        return new Prestamo(
                prestamo.getId(),
                prestamo.getMontoSolicitado(),
                prestamo.getMontoBase(),
                prestamo.getPlazoMeses(),
                nuevoEstado,
                prestamo.getSaldoPendiente(),
                prestamo.getProximoVencimiento(),
                prestamo.getMoraPendiente(),
                prestamo.getInteresPendiente(),
                prestamo.getAprobaciones()
        );
    }
}
