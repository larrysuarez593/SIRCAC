package com.suarezdigitalsolutions.sirca.core.util;

public class PruebaDinero {
    static void main() {
        Dinero valor1 = Dinero.de("0.1");
        Dinero valor2 = Dinero.de("0.2");

        // Prueba de suma
        Dinero total = valor1.sumar(valor2);
        System.out.println("Valor de la suma: " + total);
    }
}
