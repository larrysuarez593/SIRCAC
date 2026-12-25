package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pruebas del ciclo de vida y vencimiento de la sesión en memoria. */
public class GestorSesionTest {

    @Test
    public void soloIniciaConUnResultadoAutenticado() {
        GestorSesion gestor = new GestorSesion();
        ResultadoAutenticacionPin fallo = new ResultadoAutenticacionPin(
                ResultadoAutenticacionPin.Tipo.PIN_INCORRECTO,
                0L,
                null
        );

        assertFalse(gestor.iniciar(fallo, 10L));
        assertTrue(gestor.obtenerSesionActiva(10L).isEmpty());
    }

    @Test
    public void venceAlCumplirseCincoMinutosSinActividad() {
        GestorSesion gestor = gestorAutenticado("socio-1", 100L);

        assertTrue(gestor.obtenerSesionActiva(
                100L + GestorSesion.INACTIVIDAD_MAXIMA_MILLIS - 1L
        ).isPresent());
        assertTrue(gestor.obtenerSesionActiva(
                100L + GestorSesion.INACTIVIDAD_MAXIMA_MILLIS
        ).isEmpty());
    }

    @Test
    public void actividadRealAmpliaElTiempoAntesDelCierre() {
        GestorSesion gestor = gestorAutenticado("socio-1", 100L);

        assertTrue(gestor.registrarActividad(200L));
        assertTrue(gestor.obtenerSesionActiva(
                200L + GestorSesion.INACTIVIDAD_MAXIMA_MILLIS - 1L
        ).isPresent());
        assertTrue(gestor.obtenerSesionActiva(
                200L + GestorSesion.INACTIVIDAD_MAXIMA_MILLIS
        ).isEmpty());
    }

    @Test
    public void relojMonotonicoQueRetrocedeCierraLaSesion() {
        GestorSesion gestor = gestorAutenticado("socio-1", 100L);

        assertFalse(gestor.registrarActividad(99L));
        assertTrue(gestor.obtenerSesionActiva(100L).isEmpty());
    }

    @Test
    public void cerrarEliminaLaIdentidadActiva() {
        GestorSesion gestor = gestorAutenticado("socio-1", 100L);

        gestor.cerrar();

        assertTrue(gestor.obtenerSesionActiva(101L).isEmpty());
    }

    @Test
    public void elResultadoDeAutenticacionNoPuedeReabrirUnaSesionCerrada() {
        ResultadoAutenticacionPin resultado = resultadoAutenticado("socio-1");
        GestorSesion primero = new GestorSesion();
        GestorSesion segundo = new GestorSesion();

        assertTrue(primero.iniciar(resultado, 1L));
        primero.cerrar();

        assertFalse(segundo.iniciar(resultado, 2L));
    }

    @Test
    public void rechazaInstantesNegativos() {
        GestorSesion gestor = new GestorSesion();

        assertThrows(IllegalArgumentException.class, () -> gestor.iniciar(null, -1L));
        assertThrows(IllegalArgumentException.class, () -> gestor.obtenerSesionActiva(-1L));
        assertThrows(IllegalArgumentException.class, () -> gestor.registrarActividad(-1L));
    }

    private static GestorSesion gestorAutenticado(String socioId, long instante) {
        GestorSesion gestor = new GestorSesion();
        assertTrue(gestor.iniciar(resultadoAutenticado(socioId), instante));
        assertEquals(socioId, gestor.obtenerSesionActiva(instante).get().getSocioId());
        return gestor;
    }

    private static ResultadoAutenticacionPin resultadoAutenticado(String socioId) {
        return new ResultadoAutenticacionPin(
                ResultadoAutenticacionPin.Tipo.AUTENTICADO,
                0L,
                new SesionAutenticada(socioId)
        );
    }
}
