package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;

import org.junit.Test;

/** Pruebas del bloqueo progresivo y el aislamiento de intentos por socio. */
public class LimitadorIntentosTest {

    @Test
    public void bloqueaDespuesDeCincoFallosDuranteTreintaSegundos() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos limitador = new LimitadorIntentos(almacen);
        long ahora = 1_000_000L;

        for (int intento = 0; intento < 4; intento++) {
            limitador.registrarFallo("socio-1", ahora);
        }
        assertFalse(limitador.estaBloqueado("socio-1", ahora));

        EstadoIntentosPin estado = limitador.registrarFallo("socio-1", ahora);

        assertEquals(5, estado.getFallosConsecutivos());
        assertEquals(30_000L, estado.tiempoRestanteMillis(ahora));
        assertTrue(limitador.estaBloqueado("socio-1", ahora));
        assertFalse(limitador.estaBloqueado("socio-1", ahora + 30_000L));
    }

    @Test
    public void duplicaLaDuracionEnElSiguienteBloqueo() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos limitador = new LimitadorIntentos(almacen);
        long ahora = 2_000_000L;

        for (int intento = 0; intento < 5; intento++) {
            limitador.registrarFallo("socio-1", ahora);
        }
        ahora += 30_000L;

        EstadoIntentosPin estado = limitador.registrarFallo("socio-1", ahora);

        assertEquals(6, estado.getFallosConsecutivos());
        assertEquals(60_000L, estado.tiempoRestanteMillis(ahora));
    }

    @Test
    public void noCuentaIntentosRealizadosMientrasEstaBloqueado() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos limitador = new LimitadorIntentos(almacen);
        long ahora = 3_000_000L;

        for (int intento = 0; intento < 5; intento++) {
            limitador.registrarFallo("socio-1", ahora);
        }
        EstadoIntentosPin inicial = almacen.cargar("socio-1");

        EstadoIntentosPin duranteBloqueo = limitador.registrarFallo("socio-1", ahora + 5_000L);

        assertEquals(inicial.getFallosConsecutivos(), duranteBloqueo.getFallosConsecutivos());
        assertEquals(inicial.getBloqueadoHastaMillis(), duranteBloqueo.getBloqueadoHastaMillis());
    }

    @Test
    public void reiniciaLosFallosTrasUnaAutenticacionCorrecta() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos limitador = new LimitadorIntentos(almacen);

        for (int intento = 0; intento < 4; intento++) {
            limitador.registrarFallo("socio-1", 4_000_000L);
        }
        limitador.registrarExito("socio-1");

        assertEquals(0, almacen.cargar("socio-1").getFallosConsecutivos());
        assertFalse(limitador.estaBloqueado("socio-1", 4_000_000L));
    }

    @Test
    public void mantieneLosContadoresSeparadosPorSocio() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos limitador = new LimitadorIntentos(almacen);

        for (int intento = 0; intento < 5; intento++) {
            limitador.registrarFallo("socio-1", 5_000_000L);
        }

        assertTrue(limitador.estaBloqueado("socio-1", 5_000_000L));
        assertFalse(limitador.estaBloqueado("socio-2", 5_000_000L));
    }

    @Test
    public void conservaElEstadoCuandoSeCreaOtraInstanciaDelLimitador() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos primero = new LimitadorIntentos(almacen);

        for (int intento = 0; intento < 5; intento++) {
            primero.registrarFallo("socio-1", 6_000_000L);
        }

        LimitadorIntentos segundo = new LimitadorIntentos(almacen);
        assertTrue(segundo.estaBloqueado("socio-1", 6_000_000L));
    }

    @Test
    public void limitaElBloqueoMaximoAQuinceMinutos() {
        AlmacenEnMemoria almacen = new AlmacenEnMemoria();
        LimitadorIntentos limitador = new LimitadorIntentos(almacen);
        long ahora = 7_000_000L;
        EstadoIntentosPin estado = EstadoIntentosPin.sinFallos();

        for (int fallo = 1; fallo < LimitadorIntentos.FALLOS_ANTES_DEL_BLOQUEO; fallo++) {
            estado = limitador.registrarFallo("socio-1", ahora);
        }

        long duracionUltimoBloqueo = 0L;
        for (int fallo = LimitadorIntentos.FALLOS_ANTES_DEL_BLOQUEO; fallo <= 10; fallo++) {
            estado = limitador.registrarFallo("socio-1", ahora);
            duracionUltimoBloqueo = estado.getBloqueadoHastaMillis() - ahora;
            ahora = estado.getBloqueadoHastaMillis();
        }

        assertEquals(10, estado.getFallosConsecutivos());
        assertEquals(LimitadorIntentos.BLOQUEO_MAXIMO_MILLIS, duracionUltimoBloqueo);
    }

    @Test
    public void rechazaUnIdentificadorVacio() {
        LimitadorIntentos limitador = new LimitadorIntentos(new AlmacenEnMemoria());

        assertThrows(
                IllegalArgumentException.class,
                () -> limitador.registrarFallo(" ", 1_000L)
        );
    }

    @Test
    public void rechazaUnaMarcaDeTiempoNegativa() {
        LimitadorIntentos limitador = new LimitadorIntentos(new AlmacenEnMemoria());

        assertThrows(
                IllegalArgumentException.class,
                () -> limitador.estaBloqueado("socio-1", -1L)
        );
    }

    /** Almacén de prueba que conserva el estado solo durante cada test. */
    private static final class AlmacenEnMemoria implements AlmacenIntentosPin {

        private final Map<String, EstadoIntentosPin> estados = new HashMap<>();

        @Override
        public EstadoIntentosPin cargar(String socioId) {
            return estados.get(socioId);
        }

        @Override
        public void guardar(String socioId, EstadoIntentosPin estado) {
            estados.put(socioId, estado);
        }
    }
}
