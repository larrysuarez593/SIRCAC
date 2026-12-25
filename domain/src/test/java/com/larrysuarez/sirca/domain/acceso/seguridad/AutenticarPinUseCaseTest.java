package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;

import org.junit.Test;

/** Pruebas de la integración entre hash de PIN y bloqueo de intentos. */
public class AutenticarPinUseCaseTest {

    private static final int ITERACIONES_DE_PRUEBA = 100_000;

    @Test
    public void permiteElAccesoConElPinCorrectoYReiniciaFallos() {
        ContextoPrueba contexto = new ContextoPrueba();
        contexto.credenciales.guardarHashSiNoExiste("socio-1", contexto.hasher.hash("4829".toCharArray()));
        contexto.limitador.registrarFallo("socio-1", 1_000L);

        char[] pin = "4829".toCharArray();
        ResultadoAutenticacionPin resultado = contexto.caso.ejecutar("socio-1", pin, 2_000L);

        assertEquals(ResultadoAutenticacionPin.Tipo.AUTENTICADO, resultado.getTipo());
        assertNotNull(resultado.getSesion());
        assertEquals("socio-1", resultado.getSesion().getSocioId());
        assertEquals(0, contexto.almacenIntentos.cargar("socio-1").getFallosConsecutivos());
        assertArrayLimpiado(pin);
    }

    @Test
    public void cuentaUnPinIncorrecto() {
        ContextoPrueba contexto = contextoConPin();
        char[] pin = "1111".toCharArray();

        ResultadoAutenticacionPin resultado = contexto.caso.ejecutar("socio-1", pin, 3_000L);

        assertEquals(ResultadoAutenticacionPin.Tipo.PIN_INCORRECTO, resultado.getTipo());
        assertNull(resultado.getSesion());
        assertEquals(1, contexto.almacenIntentos.cargar("socio-1").getFallosConsecutivos());
        assertArrayLimpiado(pin);
    }

    @Test
    public void noRevelaSiElSocioTienePinConfigurado() {
        ContextoPrueba contexto = new ContextoPrueba();
        char[] pin = "4829".toCharArray();

        ResultadoAutenticacionPin resultado = contexto.caso.ejecutar("socio-sin-pin", pin, 4_000L);

        assertEquals(ResultadoAutenticacionPin.Tipo.PIN_INCORRECTO, resultado.getTipo());
        assertEquals(1, contexto.almacenIntentos.cargar("socio-sin-pin").getFallosConsecutivos());
        assertArrayLimpiado(pin);
    }

    @Test
    public void devuelveElBloqueoCuandoSeAlcanzaElLimiteDeFallos() {
        ContextoPrueba contexto = contextoConPin();
        long ahora = 5_000L;

        for (int intento = 0; intento < 4; intento++) {
            contexto.caso.ejecutar("socio-1", "1111".toCharArray(), ahora);
        }
        ResultadoAutenticacionPin resultado = contexto.caso.ejecutar(
                "socio-1",
                "1111".toCharArray(),
                ahora
        );

        assertEquals(ResultadoAutenticacionPin.Tipo.BLOQUEADO, resultado.getTipo());
        assertEquals(LimitadorIntentos.BLOQUEO_INICIAL_MILLIS,
                resultado.getEsperaRestanteMillis());
    }

    @Test
    public void noConsultaCredencialesMientrasElSocioEstaBloqueado() {
        ContextoPrueba contexto = contextoConPin();
        long ahora = 6_000L;
        for (int intento = 0; intento < 5; intento++) {
            contexto.limitador.registrarFallo("socio-1", ahora);
        }
        int consultasAntes = contexto.credenciales.consultas;

        ResultadoAutenticacionPin resultado = contexto.caso.ejecutar(
                "socio-1",
                "4829".toCharArray(),
                ahora
        );

        assertEquals(ResultadoAutenticacionPin.Tipo.BLOQUEADO, resultado.getTipo());
        assertEquals(consultasAntes, contexto.credenciales.consultas);
    }

    @Test
    public void limpiaElArregloDelPinAunqueElIdentificadorSeaInvalido() {
        ContextoPrueba contexto = new ContextoPrueba();
        char[] pin = "4829".toCharArray();

        assertThrows(
                IllegalArgumentException.class,
                () -> contexto.caso.ejecutar(" ", pin, 7_000L)
        );

        assertArrayLimpiado(pin);
    }

    private static ContextoPrueba contextoConPin() {
        ContextoPrueba contexto = new ContextoPrueba();
        contexto.credenciales.guardarHashSiNoExiste("socio-1", contexto.hasher.hash("4829".toCharArray()));
        return contexto;
    }

    /** Comprueba que cada carácter recibido haya sido sobrescrito. */
    private static void assertArrayLimpiado(char[] pin) {
        for (char caracter : pin) {
            assertEquals('\0', caracter);
        }
    }

    /** Agrupa dependencias de prueba para mantener cada escenario breve. */
    private static final class ContextoPrueba {

        private final AlmacenIntentosEnMemoria almacenIntentos = new AlmacenIntentosEnMemoria();
        private final RepositorioEnMemoria credenciales = new RepositorioEnMemoria();
        private final HashPin hasher = new HashPin(
                ITERACIONES_DE_PRUEBA,
                new SecureRandom(),
                false
        );
        private final LimitadorIntentos limitador = new LimitadorIntentos(almacenIntentos);
        private final AutenticarPinUseCase caso = new AutenticarPinUseCase(
                credenciales,
                hasher,
                limitador
        );
    }

    private static final class AlmacenIntentosEnMemoria implements AlmacenIntentosPin {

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

    private static final class RepositorioEnMemoria implements RepositorioCredencialesPin {

        private final Map<String, String> hashes = new HashMap<>();
        private int consultas;

        @Override
        public String obtenerHash(String socioId) {
            consultas++;
            return hashes.get(socioId);
        }

        @Override
        public boolean guardarHashSiNoExiste(String socioId, String hash) {
            if (hashes.containsKey(socioId)) {
                return false;
            }
            hashes.put(socioId, hash);
            return true;
        }
    }
}
