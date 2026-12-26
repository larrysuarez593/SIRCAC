package com.larrysuarez.sirca.domain.sincronizacion.modelo;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/** Código de emparejamiento normalizado de 8 caracteres alfanuméricos ([A-Z0-9]{8}). */
public final class CodigoEmparejamiento {

    private static final Pattern FORMATO_VALIDO = Pattern.compile("^[A-Z0-9]{8}$");

    private final String valor;

    private CodigoEmparejamiento(String valor) {
        this.valor = valor;
    }

    public static CodigoEmparejamiento de(String entrada) {
        if (entrada == null || entrada.isBlank()) {
            throw new IllegalArgumentException("codigoEmparejamiento es obligatorio");
        }
        String normalizado = entrada.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (!FORMATO_VALIDO.matcher(normalizado).matches()) {
            throw new IllegalArgumentException("El código debe tener 8 letras o números");
        }
        return new CodigoEmparejamiento(normalizado);
    }

    public String getValor() {
        return valor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CodigoEmparejamiento)) {
            return false;
        }
        CodigoEmparejamiento that = (CodigoEmparejamiento) o;
        return valor.equals(that.valor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor);
    }

    @Override
    public String toString() {
        return "CodigoEmparejamiento[***]";
    }
}
