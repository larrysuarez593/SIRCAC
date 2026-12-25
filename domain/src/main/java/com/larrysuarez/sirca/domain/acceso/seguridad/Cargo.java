package com.larrysuarez.sirca.domain.acceso.seguridad;

/** Cargos que una persona puede tener dentro de una caja rural. */
public enum Cargo {

    /** Máxima autoridad administrativa de la caja. */
    PRESIDENTE,

    /** Apoya a la presidencia y puede validar expedientes de crédito. */
    VICEPRESIDENTE,

    /** Administra los cobros, desembolsos y arqueos de efectivo. */
    TESORERO,

    /** Evalúa solicitudes y emite votos sobre créditos. */
    COMITE_CREDITO,

    /** Revisa reportes y movimientos para fiscalizar la caja. */
    COMITE_FISCALIZACION,

    /** Cargo de apoyo sin permisos administrativos asignados. */
    SECRETARIO,

    /** Socio sin un cargo administrativo o de comité. */
    SOCIO_COMUN
}
