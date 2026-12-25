package com.larrysuarez.sirca.comun.telemetria;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.comun.telemetria.EventoTelemetria;
import com.larrysuarez.sirca.domain.comun.telemetria.NivelEvento;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class RegistradorEventosArchivoTest {
    @Rule
    public TemporaryFolder carpetaTemporal = new TemporaryFolder();

    @Test
    public void escribeLeeYExportaTextoJsonEscapado() {
        RegistradorEventosArchivo registrador = crearRegistrador();
        registrador.registrarConDuracion(NivelEvento.WARN, "módulo\tuno", "línea \"uno\"\notra", 320L);

        List<EventoTelemetria> recientes = registrador.obtenerRecientes(1);
        assertEquals("módulo\tuno", recientes.get(0).getModulo());
        assertEquals("línea \"uno\"\notra", recientes.get(0).getMensaje());
        assertEquals(Long.valueOf(320L), recientes.get(0).getDuracionMs());
        assertTrue(registrador.exportarJsonl().contains("\\n"));
    }

    @Test
    public void conservaRecientesDeArchivoActualYRotado() {
        RegistradorEventosArchivo registrador = crearRegistrador();
        String mensaje = IntStream.range(0, 4096).mapToObj(i -> "x").collect(Collectors.joining());
        for (int i = 0; i < 160; i++) {
            registrador.registrar(NivelEvento.INFO, "prueba", mensaje);
        }

        assertEquals(160, registrador.obtenerRecientes(200).size());
        assertEquals(160, registrador.exportarJsonl().lines().count());
    }

    @Test
    public void devuelveListaVaciaParaLimitesNoPositivos() {
        RegistradorEventosArchivo registrador = crearRegistrador();

        assertTrue(registrador.obtenerRecientes(0).isEmpty());
        assertTrue(registrador.obtenerRecientes(-1).isEmpty());
    }

    private RegistradorEventosArchivo crearRegistrador() {
        File directorio = new File(carpetaTemporal.getRoot(), "logs");
        return new RegistradorEventosArchivo(directorio);
    }
}
