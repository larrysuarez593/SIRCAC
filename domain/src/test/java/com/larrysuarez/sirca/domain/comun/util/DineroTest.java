package com.larrysuarez.sirca.domain.comun.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;

import org.junit.Test;

public class DineroTest {

    @Test
    public void testSuma() {
        String valor = Dinero.de("0.1").sumar(Dinero.de("0.2")).toString();

        assertEquals("0.30", valor);
    }

    @Test
    public void testRedondeo() {
        String valor = Dinero.de("1.235").toString();

        assertEquals("1.24", valor);
    }

    @Test
    public void testCantidadesIguales() {
        assertEquals(Dinero.de("1"), Dinero.de("1.00"));
    }

    @Test
    public void testHashCodeIgual() {
        assertEquals(
                Dinero.de("1").hashCode(),
                Dinero.de("1.00").hashCode()
        );
    }

    @Test
    public void testResta() {
        String valor = Dinero.de("1.00")
                .restar(Dinero.de("0.25"))
                .toString();

        assertEquals("0.75", valor);
    }

    @Test
    public void testRedondeoMitadArriba() {
        assertEquals("1.24", Dinero.de("1.235").toString());
        assertEquals("1.24", Dinero.de("1.234").sumar(Dinero.de("0.006")).toString());
    }

    @Test
    public void testEsInmutableAlSumar() {
        Dinero original = Dinero.de("1.00");
        original.sumar(Dinero.de("2.00"));

        assertEquals("1.00", original.toString());
    }

    @Test
    public void testIgualdadConOtraClase() {
        assertNotEquals("1.00", Dinero.de("1.00"));
    }

    @Test
    public void testNoEsIgualACantidadDistinta() {
        assertNotEquals(Dinero.de("1.00"), Dinero.de("2.00"));
    }

    @Test
    public void testMultiplicar() {
        Dinero resultado = Dinero.de("10.00").multiplicar(new BigDecimal("0.02"));

        assertEquals("0.20", resultado.toString());
    }

    @Test
    public void testMultiplicarRedondeaMitadArriba() {
        Dinero resultado = Dinero.de("1.25").multiplicar(new BigDecimal("1.5"));

        assertEquals("1.88", resultado.toString());
    }

    @Test
    public void testDividir() {
        Dinero resultado = Dinero.de("10.00").dividir(3);

        assertEquals("3.33", resultado.toString());
    }

    @Test
    public void testDividirRedondeaMitadArriba() {
        Dinero resultado = Dinero.de("1.00").dividir(8);

        assertEquals("0.13", resultado.toString());
    }

    @Test
    public void testDividirRechazaCero() {
        assertThrows(IllegalArgumentException.class, () -> Dinero.de("1.00").dividir(0));
    }

    @Test
    public void testMultiplicarNoModificaElOriginal() {
        Dinero original = Dinero.de("10.00");
        original.multiplicar(new BigDecimal("0.02"));

        assertEquals("10.00", original.toString());
    }

    @Test
    public void testIdentificaSiLaCantidadEsPositiva() {
        assertEquals(true, Dinero.de("0.01").esPositivo());
        assertEquals(false, Dinero.de("0.00").esPositivo());
        assertEquals(false, Dinero.de("-0.01").esPositivo());
    }

    @Test
    public void testIdentificaSiLaCantidadEsNegativa() {
        assertEquals(true, Dinero.de("-0.01").esNegativo());
        assertEquals(false, Dinero.de("0.00").esNegativo());
        assertEquals(false, Dinero.de("0.01").esNegativo());
    }

    @Test
    public void testMinimoEntreDosCantidades() {
        assertEquals(Dinero.de("3.00"), Dinero.de("3.00").minimo(Dinero.de("5.00")));
        assertEquals(Dinero.de("3.00"), Dinero.de("5.00").minimo(Dinero.de("3.00")));
    }
}
