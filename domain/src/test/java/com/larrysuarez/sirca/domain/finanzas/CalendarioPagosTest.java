package com.larrysuarez.sirca.domain.finanzas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.reglas.ReglasCaja;

import java.util.Calendar;
import java.util.List;

import org.junit.Test;

/** Pruebas del orden de vencimientos y los importes del calendario. */
public class CalendarioPagosTest {

    private final CalendarioPagos calendario = new CalendarioPagos(
            new CalculadoraCuota(ReglasCaja.ESTANDAR)
    );

    @Test
    public void generaUnaCuotaPorCadaMesDelPlazo() {
        List<CuotaProgramada> cuotas = calendario.tabla(
                Dinero.de("1000.00"),
                3,
                fechaMillis(2026, Calendar.JANUARY, 15)
        );

        assertEquals(3, cuotas.size());
        assertEquals(1, cuotas.get(0).getNumero());
        assertEquals(2, cuotas.get(1).getNumero());
        assertEquals(3, cuotas.get(2).getNumero());
    }

    @Test
    public void programaVencimientosMensualesEnElMismoDia() {
        List<CuotaProgramada> cuotas = calendario.tabla(
                Dinero.de("1000.00"),
                3,
                fechaMillis(2026, Calendar.JANUARY, 15)
        );

        assertEquals(15, diaDelMes(cuotas.get(0).getVence()));
        assertEquals(Calendar.FEBRUARY, mes(cuotas.get(0).getVence()));
        assertEquals(15, diaDelMes(cuotas.get(1).getVence()));
        assertEquals(Calendar.MARCH, mes(cuotas.get(1).getVence()));
    }

    @Test
    public void ultimaCuotaAbsorbeLosCentavosDeRedondeo() {
        List<CuotaProgramada> cuotas = calendario.tabla(
                Dinero.de("1000.00"),
                3,
                fechaMillis(2026, Calendar.JANUARY, 15)
        );

        assertEquals("333.33", cuotas.get(0).getCapital().toString());
        assertEquals("333.33", cuotas.get(1).getCapital().toString());
        assertEquals("333.34", cuotas.get(2).getCapital().toString());
        assertEquals("0.00", cuotas.get(2).getSaldo().toString());
    }

    @Test
    public void ajustaVencimientoCuandoElMesNoTieneEseDia() {
        List<CuotaProgramada> cuotas = calendario.tabla(
                Dinero.de("1000.00"),
                2,
                fechaMillis(2025, Calendar.JANUARY, 31)
        );

        assertEquals(28, diaDelMes(cuotas.get(0).getVence()));
        assertEquals(Calendar.FEBRUARY, mes(cuotas.get(0).getVence()));
        // El siguiente vencimiento se calcula desde el anterior: 28 de marzo.
        assertEquals(28, diaDelMes(cuotas.get(1).getVence()));
        assertEquals(Calendar.MARCH, mes(cuotas.get(1).getVence()));
    }

    @Test
    public void rechazaUnPlazoNoPositivo() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calendario.tabla(
                        Dinero.de("1000.00"),
                        0,
                        fechaMillis(2026, Calendar.JANUARY, 15)
                )
        );
    }

    @Test
    public void devuelveUnaListaInmutable() {
        List<CuotaProgramada> cuotas = calendario.tabla(
                Dinero.de("1000.00"),
                1,
                fechaMillis(2026, Calendar.JANUARY, 15)
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> cuotas.add(cuotas.get(0))
        );
    }

    /** Crea una fecha local de prueba para evitar depender de una zona UTC fija. */
    private static long fechaMillis(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month, day, 12, 0, 0);
        return calendar.getTimeInMillis();
    }

    /** Extrae el día local del mes desde un vencimiento. */
    private static int diaDelMes(long fechaMillis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(fechaMillis);
        return calendar.get(Calendar.DAY_OF_MONTH);
    }

    /** Extrae el mes local desde un vencimiento. */
    private static int mes(long fechaMillis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(fechaMillis);
        return calendar.get(Calendar.MONTH);
    }
}
