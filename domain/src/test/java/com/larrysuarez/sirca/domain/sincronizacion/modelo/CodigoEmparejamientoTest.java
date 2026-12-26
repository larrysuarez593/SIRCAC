package com.larrysuarez.sirca.domain.sincronizacion.modelo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class CodigoEmparejamientoTest {

    @Test
    public void normalizaMinusculasEspaciosYGuiones() {
        CodigoEmparejamiento codigo = CodigoEmparejamiento.de(" ab12 - cd34 ");
        assertEquals("AB12CD34", codigo.getValor());
    }

    @Test
    public void aceptaOchoCaracteresAlfanumericosIncluyendoCeroYLetraO() {
        CodigoEmparejamiento codigo = CodigoEmparejamiento.de("0O1I2A3Z");
        assertEquals("0O1I2A3Z", codigo.getValor());
    }

    @Test
    public void rechazaNuloVacioLongitudIncorrectaYSimbolos() {
        assertThrows(IllegalArgumentException.class, () -> CodigoEmparejamiento.de(null));
        assertThrows(IllegalArgumentException.class, () -> CodigoEmparejamiento.de("   "));
        assertThrows(IllegalArgumentException.class, () -> CodigoEmparejamiento.de("ABC1234"));
        assertThrows(IllegalArgumentException.class, () -> CodigoEmparejamiento.de("ABC123456"));
        assertThrows(IllegalArgumentException.class, () -> CodigoEmparejamiento.de("ABCD123!"));
        assertThrows(IllegalArgumentException.class, () -> CodigoEmparejamiento.de("ABCD123Á"));
    }

    @Test
    public void toStringNoExponeElCodigo() {
        CodigoEmparejamiento codigo = CodigoEmparejamiento.de("WXYZ2345");
        assertFalse(codigo.toString().contains("WXYZ2345"));
    }
}
