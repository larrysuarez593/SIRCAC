package com.larrysuarez.sirca.domain.sincronizacion.modelo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class ResultadoEmparejamientoTest {

    private static final String TOKEN_VALIDO = "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4";

    @Test
    public void construyeResultadoPendienteConYSinDispositivoId() {
        ResultadoEmparejamiento sinId = new ResultadoEmparejamiento(TOKEN_VALIDO, EstadoDispositivo.PENDIENTE, null);
        assertEquals(TOKEN_VALIDO, sinId.getToken());
        assertEquals(EstadoDispositivo.PENDIENTE, sinId.getEstado());
        assertNull(sinId.getDispositivoId());

        ResultadoEmparejamiento conId = new ResultadoEmparejamiento(TOKEN_VALIDO, EstadoDispositivo.PENDIENTE, " disp-1 ");
        assertEquals("disp-1", conId.getDispositivoId());
    }

    @Test
    public void rechazaTokenInvalidoOEstadoNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new ResultadoEmparejamiento(null, EstadoDispositivo.PENDIENTE, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultadoEmparejamiento("   ", EstadoDispositivo.PENDIENTE, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultadoEmparejamiento("corto", EstadoDispositivo.PENDIENTE, null));
        assertThrows(NullPointerException.class,
                () -> new ResultadoEmparejamiento(TOKEN_VALIDO, null, null));
    }

    @Test
    public void estadoDispositivoDesdeTextoNoAceptaValoresNoSoportados() {
        assertEquals(EstadoDispositivo.PENDIENTE, EstadoDispositivo.desdeTexto("pendiente"));
        assertEquals(EstadoDispositivo.APROBADO, EstadoDispositivo.desdeTexto("APROBADO"));
        assertEquals(EstadoDispositivo.REVOCADO, EstadoDispositivo.desdeTexto(" revocado "));
        assertThrows(IllegalArgumentException.class, () -> EstadoDispositivo.desdeTexto("REQUIERE_REENROLAR"));
        assertThrows(IllegalArgumentException.class, () -> EstadoDispositivo.desdeTexto("OTRO"));
        assertThrows(IllegalArgumentException.class, () -> EstadoDispositivo.desdeTexto(""));
    }

    @Test
    public void toStringNoExponeElToken() {
        ResultadoEmparejamiento res = new ResultadoEmparejamiento(TOKEN_VALIDO, EstadoDispositivo.PENDIENTE, "disp-9");
        assertFalse(res.toString().contains(TOKEN_VALIDO));
    }
}
