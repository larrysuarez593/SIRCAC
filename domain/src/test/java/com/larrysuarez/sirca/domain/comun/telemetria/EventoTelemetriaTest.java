package com.larrysuarez.sirca.domain.comun.telemetria;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class EventoTelemetriaTest {

    @Test
    public void normalizaModuloYMensajeNulosOVacios() {
        EventoTelemetria evento = new EventoTelemetria(1000L, NivelEvento.INFO, "  ", null, null);

        assertEquals(1000L, evento.getTimestampMs());
        assertEquals(NivelEvento.INFO, evento.getNivel());
        assertEquals("general", evento.getModulo());
        assertEquals("", evento.getMensaje());
        assertNull(evento.getDuracionMs());
    }

    @Test
    public void conservaDuracionCuandoSeEspecifica() {
        EventoTelemetria evento = new EventoTelemetria(2000L, NivelEvento.WARN, "caja", "Carga lenta", 450L);

        assertEquals(NivelEvento.WARN, evento.getNivel());
        assertEquals("caja", evento.getModulo());
        assertEquals("Carga lenta", evento.getMensaje());
        assertEquals(Long.valueOf(450L), evento.getDuracionMs());
    }
}
