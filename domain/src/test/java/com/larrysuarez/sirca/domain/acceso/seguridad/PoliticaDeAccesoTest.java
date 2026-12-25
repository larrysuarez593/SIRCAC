package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Comprueba la matriz de cargos y la asignación jerárquica de permisos. */
public class PoliticaDeAccesoTest {

    @Test
    public void presidenciaYVicepresidenciaPuedenValidarExpedientes() {
        assertTrue(PoliticaDeAcceso.puede(Cargo.PRESIDENTE, Permiso.VALIDAR_EXPEDIENTE));
        assertTrue(PoliticaDeAcceso.puede(Cargo.VICEPRESIDENTE, Permiso.VALIDAR_EXPEDIENTE));
        assertFalse(PoliticaDeAcceso.puede(Cargo.TESORERO, Permiso.VALIDAR_EXPEDIENTE));
    }

    @Test
    public void soloTesoreroPuedeDesembolsar() {
        assertTrue(PoliticaDeAcceso.puede(Cargo.TESORERO, Permiso.DESEMBOLSAR));
        assertFalse(PoliticaDeAcceso.puede(Cargo.PRESIDENTE, Permiso.DESEMBOLSAR));
        assertFalse(PoliticaDeAcceso.puede(Cargo.VICEPRESIDENTE, Permiso.DESEMBOLSAR));
    }

    @Test
    public void comitesSoloRecibenLosPermisosDefinidosParaSuFuncion() {
        assertTrue(PoliticaDeAcceso.puede(Cargo.COMITE_CREDITO, Permiso.APROBAR_CREDITO));
        assertFalse(PoliticaDeAcceso.puede(Cargo.COMITE_CREDITO, Permiso.GESTIONAR_SOCIOS));
        assertTrue(PoliticaDeAcceso.puede(Cargo.COMITE_FISCALIZACION, Permiso.VER_REPORTES));
        assertFalse(PoliticaDeAcceso.puede(Cargo.COMITE_FISCALIZACION, Permiso.REGISTRAR_AHORROS));
    }

    @Test
    public void soloPresidenciaAsignaCargosAdministrativos() {
        assertTrue(PoliticaDeAcceso.puedeAsignarCargo(Cargo.PRESIDENTE, Cargo.TESORERO));
        assertFalse(PoliticaDeAcceso.puedeAsignarCargo(Cargo.VICEPRESIDENTE, Cargo.TESORERO));
        assertFalse(PoliticaDeAcceso.puedeAsignarCargo(Cargo.TESORERO, Cargo.VICEPRESIDENTE));
    }

    @Test
    public void cargosOperativosPuedenAsignarComitePeroSocioComunNo() {
        assertTrue(PoliticaDeAcceso.puedeAsignarCargo(Cargo.TESORERO, Cargo.COMITE_CREDITO));
        assertFalse(PoliticaDeAcceso.puedeAsignarCargo(Cargo.SOCIO_COMUN, Cargo.COMITE_CREDITO));
    }

    @Test
    public void valoresAusentesNoRecibenPermisosNiPuedenAsignarCargos() {
        assertFalse(PoliticaDeAcceso.puede(null, Permiso.GESTIONAR_SOCIOS));
        assertFalse(PoliticaDeAcceso.puede(Cargo.PRESIDENTE, null));
        assertFalse(PoliticaDeAcceso.puedeAsignarCargo(null, Cargo.TESORERO));
        assertFalse(PoliticaDeAcceso.puedeAsignarCargo(Cargo.PRESIDENTE, null));
    }

    @Test
    public void exponePermisosComoConjuntoInmutable() {
        assertThrows(
                UnsupportedOperationException.class,
                () -> PoliticaDeAcceso.permisosDe(Cargo.PRESIDENTE).clear()
        );
    }
}
