package com.larrysuarez.sirca.domain.prestamos.modelo;

/** Estados posibles durante el ciclo de vida de un préstamo. */
public enum EstadoPrestamo {
    /** La solicitud está esperando revisión. */
    SOLICITADO,

    /** El comité aprobó la solicitud. */
    APROBADO,

    /** El préstamo está en preparación para su desembolso. */
    EN_PAPELEO,

    /** El dinero fue entregado y el préstamo puede generar vencimientos. */
    DESEMBOLSADO,

    /** La solicitud fue denegada antes del desembolso. */
    RECHAZADO,

    /** El saldo del préstamo quedó completamente pagado. */
    CANCELADO
}
