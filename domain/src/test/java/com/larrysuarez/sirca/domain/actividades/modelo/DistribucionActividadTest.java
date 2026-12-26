package com.larrysuarez.sirca.domain.actividades.modelo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import org.junit.Test;

/** Pruebas unitarias para el cálculo de DistribucionActividad. */
public class DistribucionActividadTest {

    @Test
    public void calcularCalculaGananciaYCompensacionCorrectamente() {
        Dinero resultadoActividad = Dinero.de("1000.00");
        int unidadesTotales = 10;
        int unidadesSocio = 2;
        Dinero deudaSocio = Dinero.de("100.00");

        DistribucionActividad distribucion = DistribucionActividad.calcular(
                resultadoActividad, unidadesTotales, unidadesSocio, deudaSocio
        );

        assertEquals(2, distribucion.getUnidades());
        assertEquals(Dinero.de("200.00"), distribucion.getParticipacion());
        assertEquals(Dinero.de("100.00"), distribucion.getDeuda());
        assertEquals(Dinero.de("100.00"), distribucion.getCompensado());
        assertEquals(Dinero.de("100.00"), distribucion.getPorRecibir());
        assertEquals(Dinero.de("0.00"), distribucion.getSaldoPendiente());
    }

    @Test
    public void calcularCalculaPerdidaEIncrementaSaldoPendiente() {
        Dinero resultadoActividad = Dinero.de("-500.00");
        int unidadesTotales = 10;
        int unidadesSocio = 2;
        Dinero deudaSocio = Dinero.de("100.00");

        DistribucionActividad distribucion = DistribucionActividad.calcular(
                resultadoActividad, unidadesTotales, unidadesSocio, deudaSocio
        );

        assertEquals(2, distribucion.getUnidades());
        assertEquals(Dinero.de("-100.00"), distribucion.getParticipacion());
        assertEquals(Dinero.de("100.00"), distribucion.getDeuda());
        assertEquals(Dinero.de("0.00"), distribucion.getCompensado());
        assertEquals(Dinero.de("0.00"), distribucion.getPorRecibir());
        assertEquals(Dinero.de("200.00"), distribucion.getSaldoPendiente());
    }

    @Test
    public void calcularRechazaDatosInvalidos() {
        assertThrows(
                IllegalArgumentException.class,
                () -> DistribucionActividad.calcular(null, 10, 2, Dinero.de("100.00"))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DistribucionActividad.calcular(Dinero.de("100.00"), 0, 2, Dinero.de("100.00"))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DistribucionActividad.calcular(Dinero.de("100.00"), 10, -1, Dinero.de("100.00"))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DistribucionActividad.calcular(Dinero.de("100.00"), 10, 11, Dinero.de("100.00"))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DistribucionActividad.calcular(Dinero.de("100.00"), 10, 2, Dinero.de("-50.00"))
        );
    }
}
