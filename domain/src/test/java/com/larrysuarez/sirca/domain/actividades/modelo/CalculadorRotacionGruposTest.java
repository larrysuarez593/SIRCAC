package com.larrysuarez.sirca.domain.actividades.modelo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Pruebas unitarias para la rotación mensual de grupos. */
public class CalculadorRotacionGruposTest {

    @Test
    public void rotaCiclicamentePorMesCalendario() {
        List<GrupoTurno> grupos = List.of(
                new GrupoTurno("1", "Grupo A", 1, List.of("s1")),
                new GrupoTurno("2", "Grupo B", 2, List.of("s2")),
                new GrupoTurno("3", "Grupo C", 3, List.of("s3"))
        );
        long enero = fecha(2026, Calendar.JANUARY, 15);
        long febrero = fecha(2026, Calendar.FEBRUARY, 10);
        long marzo = fecha(2026, Calendar.MARCH, 20);
        long abril = fecha(2026, Calendar.APRIL, 5);

        assertEquals("Grupo A", CalculadorRotacionGrupos.sugerir(grupos, enero, enero).getNombre());
        assertEquals("Grupo B", CalculadorRotacionGrupos.sugerir(grupos, enero, febrero).getNombre());
        assertEquals("Grupo C", CalculadorRotacionGrupos.sugerir(grupos, enero, marzo).getNombre());
        assertEquals("Grupo A", CalculadorRotacionGrupos.sugerir(grupos, enero, abril).getNombre());
    }

    @Test
    public void devuelveNullCuandoFaltanDatos() {
        assertNull(CalculadorRotacionGrupos.sugerir(Collections.emptyList(), 1000L, 2000L));
        assertNull(CalculadorRotacionGrupos.sugerir(
                List.of(new GrupoTurno("1", "Grupo A", 1, List.of("s1"))), 0L, 2000L));
    }

    private static long fecha(int anio, int mes, int dia) {
        Calendar c = Calendar.getInstance();
        c.set(anio, mes, dia, 12, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
