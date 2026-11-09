package com.suarezdigitalsolutions.sirca.core.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Dinero {

    private final BigDecimal valor; // Almacena la cantidad de dinero en lempiras.

    // Constructor privado para que no se pueda acceder a el desde afuera.
    private Dinero(BigDecimal valor) {
        this.valor = valor.setScale(2, RoundingMode.HALF_UP); // Redondea a 2 decimales.
    }

    // Método para instanciar un nuevo objeto Dinero.
    public static Dinero de(String valor) {
        return new Dinero(new BigDecimal(valor));
    }

    // Sobreescribir toString el valor de BigDecimal.
    @Override
    public String toString() {
        // toPlainString para que no aparezca en notación científica.
        return valor.toPlainString();
    }

    // Método de suma.
    public Dinero sumar(Dinero dinero) {
        BigDecimal nuevoValor = this.valor.add(dinero.valor);

        return new Dinero(nuevoValor);
    }

    // Método de resta.
    public Dinero restar(Dinero dinero) {
        BigDecimal nuevoValor = this.valor.subtract(dinero.valor);

        return new Dinero(nuevoValor);
    }
}
