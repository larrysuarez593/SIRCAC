package com.larrysuarez.sirca.domain.acceso.seguridad;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Define los permisos por cargo y las reglas para asignar cargos en la caja rural. */
public final class PoliticaDeAcceso {

    /** Votos de miembros distintos requeridos para aprobar un préstamo. */
    public static final int APROBACIONES_REQUERIDAS = 2;

    /** Permisos administrativos compartidos por los cargos de la directiva. */
    private static final Set<Permiso> PERMISOS_OPERATIVOS = conjuntoInmutable(EnumSet.of(
            Permiso.GESTIONAR_SOCIOS,
            Permiso.REGISTRAR_AHORROS,
            Permiso.GESTIONAR_ACTIVIDADES,
            Permiso.GESTIONAR_PRESTAMOS,
            Permiso.RESPALDAR_DATOS,
            Permiso.CONFIGURAR_CAJA,
            Permiso.VER_REPORTES,
            Permiso.CUSTODIAR_EFECTIVO,
            Permiso.VER_SINCRONIZACION
    ));

    /** No se instancia: la política solo ofrece decisiones estáticas. */
    private PoliticaDeAcceso() {
    }

    /**
     * Devuelve los permisos que corresponden a un cargo.
     * Un cargo ausente no recibe permisos administrativos.
     *
     * @param cargo cargo que se consultará
     * @return conjunto inmutable de permisos asignados
     */
    public static Set<Permiso> permisosDe(Cargo cargo) {
        if (cargo == null) {
            return Collections.emptySet();
        }

        switch (cargo) {
            case PRESIDENTE:
                return conPermisos(Permiso.VALIDAR_EXPEDIENTE, Permiso.VINCULAR_DISPOSITIVO);
            case VICEPRESIDENTE:
                return conPermisos(Permiso.VALIDAR_EXPEDIENTE);
            case TESORERO:
                return conPermisos(Permiso.DESEMBOLSAR, Permiso.VINCULAR_DISPOSITIVO);
            case COMITE_CREDITO:
                return Collections.singleton(Permiso.APROBAR_CREDITO);
            case COMITE_FISCALIZACION:
                return Collections.singleton(Permiso.VER_REPORTES);
            case SECRETARIO:
            case SOCIO_COMUN:
            default:
                return Collections.emptySet();
        }
    }

    /**
     * Indica si el cargo tiene un permiso concreto.
     * Los valores ausentes siempre producen una denegación.
     *
     * @param cargo cargo del usuario activo
     * @param permiso operación solicitada
     * @return true únicamente cuando la matriz asigna el permiso al cargo
     */
    public static boolean puede(Cargo cargo, Permiso permiso) {
        return cargo != null && permiso != null && permisosDe(cargo).contains(permiso);
    }

    /**
     * Comprueba si el actor puede asignar el cargo solicitado.
     * Los cargos administrativos solo los puede asignar la presidencia; los demás
     * requieren el permiso de gestión de socios.
     *
     * @param actor cargo de quien realiza la asignación
     * @param nuevo cargo que se desea asignar
     * @return true si la jerarquía de la especificación permite la asignación
     */
    public static boolean puedeAsignarCargo(Cargo actor, Cargo nuevo) {
        if (actor == null || nuevo == null) {
            return false;
        }

        if (esAdministrativo(nuevo)) {
            return actor == Cargo.PRESIDENTE;
        }

        return puede(actor, Permiso.GESTIONAR_SOCIOS);
    }

    /** Indica si el cargo forma parte de la directiva administrativa. */
    private static boolean esAdministrativo(Cargo cargo) {
        return cargo == Cargo.PRESIDENTE
                || cargo == Cargo.VICEPRESIDENTE
                || cargo == Cargo.TESORERO;
    }

    /** Crea una copia inmutable del conjunto operativo con un permiso adicional. */
    private static Set<Permiso> conPermisos(Permiso... adicionales) {
        EnumSet<Permiso> permisos = EnumSet.copyOf(PoliticaDeAcceso.PERMISOS_OPERATIVOS);
        for (Permiso adicional : adicionales) {
            permisos.add(adicional);
        }
        return conjuntoInmutable(permisos);
    }

    /** Impide que los consumidores modifiquen los permisos definidos por la política. */
    private static Set<Permiso> conjuntoInmutable(Set<Permiso> permisos) {
        return Collections.unmodifiableSet(permisos);
    }
}
