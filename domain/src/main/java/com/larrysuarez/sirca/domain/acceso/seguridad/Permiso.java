package com.larrysuarez.sirca.domain.acceso.seguridad;

/** Operaciones administrativas que la política de acceso puede autorizar. */
public enum Permiso {

    /** Registrar, editar o desactivar socios. */
    GESTIONAR_SOCIOS,

    /** Registrar depósitos de ahorro o aportaciones. */
    REGISTRAR_AHORROS,

    /** Crear y administrar actividades independientes de préstamos y ahorros. */
    GESTIONAR_ACTIVIDADES,

    /** Crear solicitudes de crédito. */
    GESTIONAR_PRESTAMOS,

    /** Emitir un voto en el comité de crédito. */
    APROBAR_CREDITO,

    /** Exportar o restaurar copias de seguridad. */
    RESPALDAR_DATOS,

    /** Modificar los datos institucionales de la caja. */
    CONFIGURAR_CAJA,

    /** Validar un expediente o anular una aprobación antes del desembolso. */
    VALIDAR_EXPEDIENTE,

    /** Autorizar la entrega de efectivo de un crédito. */
    DESEMBOLSAR,

    /** Custodiar efectivo de caja y transferirlo entre miembros de la directiva. */
    CUSTODIAR_EFECTIVO,

    /** Consultar reportes financieros y arqueos. */
    VER_REPORTES,

    /** Vincular este dispositivo a la caja con un código emitido por el Administrador. */
    VINCULAR_DISPOSITIVO,

    /** Consultar el estado de sincronización de este dispositivo. */
    VER_SINCRONIZACION
}
