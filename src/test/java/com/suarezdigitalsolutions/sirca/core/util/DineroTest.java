package com.suarezdigitalsolutions.sirca.core.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DineroTest {
    @Test
    public void testSumar() {
        Dinero valor1 = Dinero.de("0.1");
        Dinero valor2 = Dinero.de("0.2");

        Dinero total = valor1.sumar(valor2);

        assertEquals("0.30", total.toString());
    }
}
