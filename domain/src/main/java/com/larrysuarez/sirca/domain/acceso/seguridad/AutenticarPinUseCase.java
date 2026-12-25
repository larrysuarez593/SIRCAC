package com.larrysuarez.sirca.domain.acceso.seguridad;

import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;

import java.util.Arrays;
import java.util.Objects;

/**
 * Comprueba un PIN, aplica el límite de intentos y limpia el arreglo recibido.
 * Sus llamadas de hash son costosas y deben ejecutarse fuera del hilo de interfaz.
 */
public final class AutenticarPinUseCase {

    private final RepositorioCredencialesPin credenciales;
    private final HashPin hasher;
    private final LimitadorIntentos limitador;

    public AutenticarPinUseCase(
            RepositorioCredencialesPin credenciales,
            HashPin hasher,
            LimitadorIntentos limitador
    ) {
        this.credenciales = Objects.requireNonNull(credenciales, "credenciales no puede ser null");
        this.hasher = Objects.requireNonNull(hasher, "hasher no puede ser null");
        this.limitador = Objects.requireNonNull(limitador, "limitador no puede ser null");
    }

    public ResultadoAutenticacionPin ejecutar(String socioId, char[] pin, long ahoraMillis) {
        try {
            if (limitador.estaBloqueado(socioId, ahoraMillis)) {
                return crearResultadoBloqueado(limitador.tiempoRestanteMillis(socioId, ahoraMillis));
            }

            String hashGuardado = credenciales.obtenerHash(socioId);
            boolean coincide = hashGuardado != null && hasher.verificar(pin, hashGuardado);
            if (coincide) {
                if (hasher.requiereRehash(hashGuardado)) {
                    credenciales.actualizarHash(socioId, hasher.hash(pin));
                }
                limitador.registrarExito(socioId);
                return new ResultadoAutenticacionPin(
                        ResultadoAutenticacionPin.Tipo.AUTENTICADO,
                        0L,
                        new SesionAutenticada(socioId)
                );
            }

            return procesarFallo(socioId, ahoraMillis);
        } finally {
            if (pin != null) {
                Arrays.fill(pin, '\0');
            }
        }
    }

    private ResultadoAutenticacionPin procesarFallo(String socioId, long ahoraMillis) {
        EstadoIntentosPin estado = limitador.registrarFallo(socioId, ahoraMillis);
        if (estado.estaBloqueado(ahoraMillis)) {
            return crearResultadoBloqueado(estado.tiempoRestanteMillis(ahoraMillis));
        }
        return new ResultadoAutenticacionPin(
                ResultadoAutenticacionPin.Tipo.PIN_INCORRECTO,
                0L,
                null
        );
    }

    private static ResultadoAutenticacionPin crearResultadoBloqueado(long tiempoRestanteMillis) {
        return new ResultadoAutenticacionPin(
                ResultadoAutenticacionPin.Tipo.BLOQUEADO,
                tiempoRestanteMillis,
                null
        );
    }
}
