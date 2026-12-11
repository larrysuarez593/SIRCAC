package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;

import java.util.Objects;
import java.util.Set;

/**
 * Aplica las transiciones permitidas en el ciclo de vida de un préstamo.
 * Cada operación devuelve una instancia nueva y conserva intacto el original.
 */
public final class TransicionesPrestamo {

    /** Cantidad mínima de votos distintos que necesita una aprobación. */
    private static final int VOTOS_MINIMOS_PARA_APROBAR = 2;

    /** No se instancia: las transiciones son operaciones independientes. */
    private TransicionesPrestamo() {
    }

    /**
     * Aprueba una solicitud cuando alcanza el quórum del comité de crédito.
     *
     * @param prestamo préstamo que se aprobará
     * @param identificadoresAprobadores identificadores únicos de quienes votaron a favor
     * @return copia del préstamo en estado APROBADO
     */
    public static Prestamo aprobar(
            Prestamo prestamo,
            Set<String> identificadoresAprobadores
    ) {
        validarEstado(prestamo, EstadoPrestamo.SOLICITADO, "aprobar");
        Objects.requireNonNull(
                identificadoresAprobadores,
                "identificadoresAprobadores no puede ser null"
        );

        for (String identificador : identificadoresAprobadores) {
            if (identificador == null || identificador.trim().isEmpty()) {
                throw new IllegalArgumentException("Cada voto debe tener un identificador válido");
            }
        }

        if (identificadoresAprobadores.size() < VOTOS_MINIMOS_PARA_APROBAR) {
            throw new IllegalArgumentException(
                    "Se requieren al menos dos votos distintos para aprobar el préstamo"
            );
        }

        return copiarConEstado(prestamo, EstadoPrestamo.APROBADO);
    }

    /**
     * Envía un préstamo aprobado al proceso de preparación del desembolso.
     *
     * @param prestamo préstamo aprobado
     * @return copia del préstamo en estado EN_PAPELEO
     */
    public static Prestamo pasarAPapeleo(Prestamo prestamo) {
        validarEstado(prestamo, EstadoPrestamo.APROBADO, "pasar a papeleo");
        return copiarConEstado(prestamo, EstadoPrestamo.EN_PAPELEO);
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
                prestamo.getMontoBase(),
                prestamo.getPlazoMeses(),
                EstadoPrestamo.DESEMBOLSADO,
                prestamo.getMontoBase(),
                primerVencimientoMillis,
                Dinero.de("0.00"),
                Dinero.de("0.00")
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
                prestamo.getMontoBase(),
                prestamo.getPlazoMeses(),
                nuevoEstado,
                prestamo.getSaldoPendiente(),
                prestamo.getProximoVencimiento(),
                prestamo.getMoraPendiente(),
                prestamo.getInteresPendiente()
        );
    }
}
