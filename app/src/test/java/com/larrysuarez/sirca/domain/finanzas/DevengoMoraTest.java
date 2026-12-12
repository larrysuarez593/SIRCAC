package com.larrysuarez.sirca.domain.finanzas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.EstadoPrestamo;
import com.larrysuarez.sirca.domain.model.Prestamo;

import java.util.Calendar;

import org.junit.Test;

/** Pruebas de devengo diario de interés y mora. */
public class DevengoMoraTest {

    private final DevengoMora devengo = new DevengoMora(ReglasCaja.ESTANDAR);

    @Test
    public void devengaInteresElDiaDelVencimientoSinGenerarMora() {
        Prestamo actualizado = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.JANUARY, 15)),
                fechaHora(2026, Calendar.JANUARY, 15, 23),
                false
        );

        assertEquals("20.00", actualizado.getInteresPendiente().toString());
        assertEquals("0.00", actualizado.getMoraPendiente().toString());
        assertEquals(vencimiento(2026, Calendar.FEBRUARY, 15),
                actualizado.getProximoVencimiento());
    }

    @Test
    public void generaMoraDesdeElDiaSiguienteAlVencimiento() {
        Prestamo actualizado = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.JANUARY, 15)),
                fechaHora(2026, Calendar.JANUARY, 16, 9),
                false
        );

        assertEquals("20.00", actualizado.getInteresPendiente().toString());
        assertEquals("20.40", actualizado.getMoraPendiente().toString());
    }

    @Test
    public void noVuelveACobrarMoraDeCuotasVencidasEnLlamadasPosteriores() {
        Prestamo primerDevengo = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.JANUARY, 15)),
                fechaHora(2026, Calendar.JANUARY, 16, 9),
                false
        );

        Prestamo segundoDevengo = devengo.devengar(
                primerDevengo,
                fechaHora(2026, Calendar.JANUARY, 17, 9),
                false
        );

        assertEquals("20.40", segundoDevengo.getMoraPendiente().toString());
        assertEquals("20.00", segundoDevengo.getInteresPendiente().toString());
    }

    @Test
    public void generaMoraParaCadaNuevaCuotaVencidaAunqueLaAnteriorSigaPendiente() {
        Prestamo primerDevengo = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.JANUARY, 15)),
                fechaHora(2026, Calendar.JANUARY, 16, 9),
                false
        );

        Prestamo segundoDevengo = devengo.devengar(
                primerDevengo,
                fechaHora(2026, Calendar.FEBRUARY, 16, 9),
                false
        );

        assertEquals("40.80", segundoDevengo.getMoraPendiente().toString());
        assertEquals("40.00", segundoDevengo.getInteresPendiente().toString());
    }

    @Test
    public void cobrarCuotaVencidaNoDuplicaElInteresDeLaCuotaActual() {
        Prestamo actualizado = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.JANUARY, 15)),
                fechaHora(2026, Calendar.JANUARY, 16, 9),
                true
        );

        assertEquals("20.00", actualizado.getInteresPendiente().toString());
        assertEquals("20.40", actualizado.getMoraPendiente().toString());
        assertEquals(vencimiento(2026, Calendar.FEBRUARY, 15),
                actualizado.getProximoVencimiento());
    }

    @Test
    public void procesaTodosLosVencimientosAtrasados() {
        Prestamo actualizado = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.JANUARY, 15)),
                fechaHora(2026, Calendar.APRIL, 1, 9),
                false
        );

        assertEquals("60.00", actualizado.getInteresPendiente().toString());
        assertEquals("20.40", actualizado.getMoraPendiente().toString());
        assertEquals(vencimiento(2026, Calendar.APRIL, 15),
                actualizado.getProximoVencimiento());
    }

    @Test
    public void puedeDevengarUnaCuotaAntesDeSuVencimientoAlCobrarla() {
        Prestamo actualizado = devengo.devengar(
                prestamoDesembolsado(vencimiento(2026, Calendar.FEBRUARY, 15)),
                fechaHora(2026, Calendar.JANUARY, 15, 9),
                true
        );

        assertEquals("20.00", actualizado.getInteresPendiente().toString());
        assertEquals(vencimiento(2026, Calendar.MARCH, 15),
                actualizado.getProximoVencimiento());
    }

    @Test
    public void devengaUnaCuotaAdelantadaCuandoYaExisteInteresPendiente() {
        Prestamo prestamoConInteres = new Prestamo(
                "prestamo-1",
                Dinero.de("10000.00"),
                10,
                EstadoPrestamo.DESEMBOLSADO,
                Dinero.de("10000.00"),
                vencimiento(2026, Calendar.FEBRUARY, 15),
                Dinero.de("0.00"),
                Dinero.de("10.00")
        );

        Prestamo actualizado = devengo.devengar(
                prestamoConInteres,
                fechaHora(2026, Calendar.JANUARY, 15, 9),
                true
        );

        assertEquals("30.00", actualizado.getInteresPendiente().toString());
        assertEquals(vencimiento(2026, Calendar.MARCH, 15),
                actualizado.getProximoVencimiento());
    }

    @Test
    public void noCambiaPrestamosQueNoEstanDesembolsados() {
        Prestamo aprobado = new Prestamo(
                "prestamo-2", Dinero.de("10000"), 10, EstadoPrestamo.APROBADO,
                Dinero.de("10000"), vencimiento(2026, Calendar.JANUARY, 15),
                Dinero.de("0"), Dinero.de("0")
        );

        assertSame(aprobado, devengo.devengar(
                aprobado,
                fechaHora(2026, Calendar.JANUARY, 16, 9),
                false
        ));
    }

    @Test
    public void noCambiaPrestamoSinCapitalPendiente() {
        Prestamo pagado = new Prestamo(
                "prestamo-3", Dinero.de("10000"), 10, EstadoPrestamo.DESEMBOLSADO,
                Dinero.de("0"), vencimiento(2026, Calendar.JANUARY, 15),
                Dinero.de("0"), Dinero.de("0")
        );

        assertSame(pagado, devengo.devengar(
                pagado,
                fechaHora(2026, Calendar.JANUARY, 16, 9),
                false
        ));
    }

    /** Crea un préstamo desembolsado sin intereses ni mora previos. */
    private static Prestamo prestamoDesembolsado(long proximoVencimiento) {
        return new Prestamo(
                "prestamo-1",
                Dinero.de("10000.00"),
                10,
                EstadoPrestamo.DESEMBOLSADO,
                Dinero.de("10000.00"),
                proximoVencimiento,
                Dinero.de("0.00"),
                Dinero.de("0.00")
        );
    }

    /** Crea un instante local en una fecha y hora concretas para las pruebas. */
    private static long fechaHora(int year, int month, int day, int hour) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month, day, hour, 0, 0);
        return calendar.getTimeInMillis();
    }

    /** Devuelve el instante local del mediodía de una fecha de vencimiento. */
    private static long vencimiento(int year, int month, int day) {
        return fechaHora(year, month, day, 12);
    }
}
