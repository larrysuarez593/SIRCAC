package com.larrysuarez.sirca.core.util;

// BigDecimal representa decimales con precisión; es adecuado para cantidades de dinero.
import androidx.annotation.NonNull;

import java.math.BigDecimal;
// RoundingMode permite elegir la regla que se usará al redondear.
import java.math.RoundingMode;
// Objects ofrece utilidades, como calcular el código hash de un objeto.
import java.util.Objects;

/**
 * Representa una cantidad de dinero en lempiras.
 * <p>
 * La clase es inmutable: una vez creado un objeto Dinero, su valor no cambia.
 * Las operaciones como sumar y restar devuelven un objeto nuevo con el resultado.
 */
public final class Dinero {

    // Guarda la cantidad. "Prívate" impide acceder directamente desde otras clases;
    // "final" impide asignarle otro BigDecimal después de construir el objeto.
    private final BigDecimal valor;

    /**
     * Construye un Dinero y normaliza su cantidad a dos decimales.
     * Es privado para que los objetos se creen mediante el método de(...).
     *
     * @param valor cantidad que se guardará
     */
    private Dinero(BigDecimal valor) {
        // setScale(2) fija dos cifras decimales. HALF_UP redondea hacia arriba
        // cuando la tercera cifra decimal es 5 o mayor; por ejemplo, 1.235 -> 1.24.
        this.valor = valor.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Crea un objeto Dinero a partir de texto.
     * Usar texto evita algunos errores de precisión que pueden ocurrir al crear
     * dinero desde un número decimal de tipo double.
     *
     * @param valor cantidad decimal, por ejemplo "125.50"
     * @return un nuevo objeto Dinero con dos decimales
     */
    public static Dinero de(String valor) {
        // Convierte el texto a BigDecimal y lo pasa al constructor para redondearlo.
        return new Dinero(new BigDecimal(valor));
    }

    /**
     * Devuelve la cantidad como texto.
     *
     * @return el valor con dos decimales, por ejemplo "125.50"
     */
    @NonNull
    @Override
    public String toString() {
        // toPlainString evita mostrar la cantidad con notación científica.
        return valor.toPlainString();
    }

    /**
     * Suma otra cantidad a esta y devuelve el resultado como un objeto nuevo.
     *
     * @param dinero cantidad que se sumará
     * @return la suma de ambas cantidades
     */
    public Dinero sumar(Dinero dinero) {
        // BigDecimal.add suma sin modificar ninguno de los dos valores originales.
        BigDecimal nuevoValor = this.valor.add(dinero.valor);

        // El constructor crea el nuevo Dinero y asegura que tenga dos decimales.
        return new Dinero(nuevoValor);
    }

    /**
     * Resta otra cantidad de esta y devuelve el resultado como un objeto nuevo.
     *
     * @param dinero cantidad que se restará
     * @return la diferencia entre esta cantidad y la recibida
     */
    public Dinero restar(Dinero dinero) {
        // subtract resta el valor recibido del valor de este objeto.
        BigDecimal nuevoValor = this.valor.subtract(dinero.valor);

        // Se devuelve un objeto nuevo; este Dinero conserva su valor original.
        return new Dinero(nuevoValor);
    }

    /**
     * Devuelve la menor de dos cantidades sin modificar ninguna de ellas.
     *
     * @param otro cantidad que se comparará con esta
     * @return nueva cantidad con el menor valor
     */
    public Dinero minimo(Dinero otro) {
        Objects.requireNonNull(otro, "otro no puede ser null");
        return new Dinero(valor.min(otro.valor));
    }

    /**
     * Multiplica esta cantidad por un factor y devuelve un objeto nuevo.
     * El resultado se redondea a dos decimales al crear el nuevo Dinero.
     *
     * @param factor multiplicador decimal
     * @return nuevo Dinero con el resultado
     */
    public Dinero multiplicar(BigDecimal factor) {
        Objects.requireNonNull(factor, "factor no puede ser null");
        return new Dinero(valor.multiply(factor));
    }

    /**
     * Divide esta cantidad entre un divisor positivo y devuelve un objeto nuevo.
     * El resultado se redondea a dos decimales con HALF_UP.
     *
     * @param divisor número positivo por el cual dividir
     * @return nuevo Dinero con el resultado
     * @throws IllegalArgumentException si el divisor no es positivo
     */
    public Dinero dividir(int divisor) {
        if (divisor <= 0) {
            throw new IllegalArgumentException("El divisor debe ser mayor que cero");
        }

        BigDecimal nuevoValor = valor.divide(
                BigDecimal.valueOf(divisor),
                2,
                RoundingMode.HALF_UP
        );
        return new Dinero(nuevoValor);
    }

    /**
     * Indica si la cantidad representa un valor mayor que cero.
     *
     * @return true cuando la cantidad es positiva
     */
    public boolean esPositivo() {
        return valor.signum() > 0;
    }

    /**
     * Indica si la cantidad representa un valor menor que cero.
     *
     * @return true cuando la cantidad es negativa
     */
    public boolean esNegativo() {
        return valor.signum() < 0;
    }

    /**
     * Compara este Dinero con otro objeto para determinar si representan
     * la misma cantidad.
     *
     * @param objeto objeto con el que se comparará este Dinero
     * @return true si ambos son Dinero con el mismo valor; false en otro caso
     */
    @Override
    public boolean equals(Object objeto) {
        // Si ambos nombres apuntan al mismo objeto en memoria, son iguales.
        if (this == objeto) {
            return true;
        }

        // Si el otro objeto no es Dinero, no puede representar la misma cantidad.
        if (!(objeto instanceof Dinero)) {
            return false;
        }
        Dinero otro = (Dinero) objeto;

        // Ambos valores se guardan con escala 2, así que equals compara sus cifras
        // decimales: por ejemplo, 1.00 es igual a 1.00.
        return valor.equals(otro.valor);
    }

    /**
     * Calcula un código hash a partir del valor.
     * Java lo usa para organizar objetos en colecciones como HashSet y HashMap.
     * Objetos iguales según equals deben tener el mismo código hash.
     *
     * @return código hash correspondiente a la cantidad guardada
     */
    @Override
    public int hashCode() {
        // Usa el mismo dato que equals, manteniendo coherentes ambos métodos.
        return Objects.hash(valor);
    }
}
