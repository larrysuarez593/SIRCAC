package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PoliticaDeAccesoSincronizacionTest {

    @Test
    public void presidenteYTesoreroPuedenVincularDispositivo() {
        assertTrue(PoliticaDeAcceso.puede(Cargo.PRESIDENTE, Permiso.VINCULAR_DISPOSITIVO));
        assertTrue(PoliticaDeAcceso.puede(Cargo.TESORERO, Permiso.VINCULAR_DISPOSITIVO));
    }

    @Test
    public void otrosCargosNoPuedenVincularDispositivo() {
        for (Cargo cargo : Cargo.values()) {
            if (cargo != Cargo.PRESIDENTE && cargo != Cargo.TESORERO) {
                assertFalse(PoliticaDeAcceso.puede(cargo, Permiso.VINCULAR_DISPOSITIVO));
            }
        }
        assertFalse(PoliticaDeAcceso.puede(null, Permiso.VINCULAR_DISPOSITIVO));
    }

    @Test
    public void laDirectivaPuedeVerLaSincronizacion() {
        assertTrue(PoliticaDeAcceso.puede(Cargo.PRESIDENTE, Permiso.VER_SINCRONIZACION));
        assertTrue(PoliticaDeAcceso.puede(Cargo.VICEPRESIDENTE, Permiso.VER_SINCRONIZACION));
        assertTrue(PoliticaDeAcceso.puede(Cargo.TESORERO, Permiso.VER_SINCRONIZACION));
    }

    @Test
    public void quienNoEsDirectivaNoVeLaSincronizacion() {
        for (Cargo cargo : Cargo.values()) {
            if (cargo != Cargo.PRESIDENTE && cargo != Cargo.VICEPRESIDENTE && cargo != Cargo.TESORERO) {
                assertFalse(PoliticaDeAcceso.puede(cargo, Permiso.VER_SINCRONIZACION));
            }
        }
        assertFalse(PoliticaDeAcceso.puede(null, Permiso.VER_SINCRONIZACION));
    }
}
