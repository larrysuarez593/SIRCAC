package com.larrysuarez.sirca.domain.finanzas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.reglas.ReglasCaja;

import java.math.BigDecimal;

import org.junit.Test;

/** Pruebas de los cálculos de capital, interés y cuota mensual. */
public class CalculadoraCuotaTest {

    private final CalculadoraCuota calculadora =
            new CalculadoraCuota(ReglasCaja.ESTANDAR);

    @Test
    public void calculaCapitalDeCuota() {
        Dinero capital = calculadora.capitalCuota(Dinero.de("10000.00"), 10);

        assertEquals("1000.00", capital.toString());
    }

    @Test
    public void calculaInteresDeCuotaConTasaEstandar() {
        Dinero interes = calculadora.interesCuota(Dinero.de("10000.00"), 10);

        assertEquals("20.00", interes.toString());
    }

    @Test
    public void calculaCuotaMensualCompleta() {
        Dinero cuota = calculadora.cuotaMensual(Dinero.de("10000.00"), 10);

        assertEquals("1020.00", cuota.toString());
    }

    @Test
    public void usaLaTasaConfiguradaEnLasReglas() {
        ReglasCaja reglas = new ReglasCaja(
                new BigDecimal("0.05"),
                new BigDecimal("0.02")
        );
        CalculadoraCuota calculadoraPersonalizada = new CalculadoraCuota(reglas);

        Dinero interes = calculadoraPersonalizada
                .interesCuota(Dinero.de("10000.00"), 10);

        assertEquals("50.00", interes.toString());
    }

    @Test
    public void rechazaUnPlazoDeCeroMeses() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.capitalCuota(Dinero.de("10000.00"), 0)
        );
    }

    @Test
    public void rechazaUnPlazoNegativo() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.interesCuota(Dinero.de("10000.00"), -1)
        );
    }
}
