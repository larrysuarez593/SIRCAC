package com.larrysuarez.sirca.domain.caja.reglas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;

import org.junit.Test;

public class ReglasCajaTest {

    @Test
    public void tasasEstandarSonDosPorCiento() {
        assertEquals(
                0,
                new BigDecimal("0.02").compareTo(
                        ReglasCaja.ESTANDAR.getTasaInteresTotal()
                )
        );
        assertEquals(
                0,
                new BigDecimal("0.02").compareTo(
                        ReglasCaja.ESTANDAR.getTasaMoraCuota()
                )
        );
    }

    @Test
    public void permiteConfigurarTasas() {
        ReglasCaja reglas = new ReglasCaja(
                new BigDecimal("0.05"),
                new BigDecimal("0.03")
        );

        assertEquals(0, new BigDecimal("0.05")
                .compareTo(reglas.getTasaInteresTotal()));
        assertEquals(0, new BigDecimal("0.03")
                .compareTo(reglas.getTasaMoraCuota()));
    }

    @Test
    public void rechazaTasaNegativa() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ReglasCaja(
                        new BigDecimal("-0.01"),
                        new BigDecimal("0.02")
                )
        );
    }
}