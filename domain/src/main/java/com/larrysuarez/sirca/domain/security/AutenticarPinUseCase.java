package com.larrysuarez.sirca.domain.security;

import com.larrysuarez.sirca.domain.repository.RepositorioCredencialesPin;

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

    /**
     * Crea el caso de uso con las dependencias de credenciales y protección contra intentos.
     *
     * @param credenciales repositorio de hashes de PIN
     * @param hasher generador y verificador de hashes
     * @param limitador bloqueo progresivo por PIN incorrecto
     */
    public AutenticarPinUseCase(
            RepositorioCredencialesPin credenciales,
            HashPin hasher,
            LimitadorIntentos limitador
    ) {
        this.credenciales = Objects.requireNonNull(credenciales, "credenciales no puede ser null");
        this.hasher = Objects.requireNonNull(hasher, "hasher no puede ser null");
        this.limitador = Objects.requireNonNull(limitador, "limitador no puede ser null");
    }

    /**
     * Valida el PIN de un socio y registra el resultado en el limitador.
     * El arreglo de PIN se sobrescribe antes de retornar, incluso ante errores.
     *
     * @param socioId identificador del socio
     * @param pin PIN ingresado como caracteres mutables
     * @param ahoraMillis instante actual en milisegundos
     * @return resultado sin incluir el PIN ni el hash
     */
    public ResultadoAutenticacionPin ejecutar(String socioId, char[] pin, long ahoraMillis) {
        try {
            if (limitador.estaBloqueado(socioId, ahoraMillis)) {
                return new ResultadoAutenticacionPin(
                        ResultadoAutenticacionPin.Tipo.BLOQUEADO,
                        limitador.tiempoRestanteMillis(socioId, ahoraMillis),
                        null
                );
            }

            String hashGuardado = credenciales.obtenerHash(socioId);
            boolean coincide = hashGuardado != null && hasher.verificar(pin, hashGuardado);
            if (coincide) {
                limitador.registrarExito(socioId);
                return new ResultadoAutenticacionPin(
                        ResultadoAutenticacionPin.Tipo.AUTENTICADO,
                        0L,
                        new SesionAutenticada(socioId)
                );
            }

            EstadoIntentosPin estado = limitador.registrarFallo(socioId, ahoraMillis);
            if (estado.estaBloqueado(ahoraMillis)) {
                return new ResultadoAutenticacionPin(
                        ResultadoAutenticacionPin.Tipo.BLOQUEADO,
                        estado.tiempoRestanteMillis(ahoraMillis),
                        null
                );
            }

            return new ResultadoAutenticacionPin(
                    ResultadoAutenticacionPin.Tipo.PIN_INCORRECTO,
                    0L,
                    null
            );
        } finally {
            if (pin != null) {
                Arrays.fill(pin, '\0');
            }
        }
    }
}
