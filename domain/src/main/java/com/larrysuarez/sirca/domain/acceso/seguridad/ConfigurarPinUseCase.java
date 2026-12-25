package com.larrysuarez.sirca.domain.acceso.seguridad;

import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;

import java.util.Arrays;
import java.util.Objects;

/** Configura el primer PIN de un socio sin permitir reemplazos accidentales. */
public final class ConfigurarPinUseCase {

    private final RepositorioCredencialesPin credenciales;
    private final HashPin hasher;

    /** Crea el caso de uso para inicializar credenciales una sola vez. */
    public ConfigurarPinUseCase(RepositorioCredencialesPin credenciales, HashPin hasher) {
        this.credenciales = Objects.requireNonNull(credenciales, "credenciales no puede ser null");
        this.hasher = Objects.requireNonNull(hasher, "hasher no puede ser null");
    }

    /**
     * Guarda el primer PIN del socio. El arreglo se limpia incluso si falla la validación.
     * Esta operación costosa debe ejecutarse fuera del hilo de interfaz.
     *
     * @param socioId identificador del socio
     * @param pin PIN mutable de cuatro a seis dígitos
     * @return true si la configuración se guardó; false si ya existía un PIN
     */
    public boolean ejecutar(String socioId, char[] pin) {
        try {
            if (socioId == null || socioId.trim().isEmpty()) {
                throw new IllegalArgumentException("El identificador del socio no puede estar vacío");
            }
            if (credenciales.obtenerHash(socioId) != null) {
                return false;
            }
            if (esPinTrivial(pin)) {
                throw new IllegalArgumentException("El PIN es demasiado simple: evita repetidos y secuencias");
            }
            String hash = hasher.hash(pin);
            return credenciales.guardarHashSiNoExiste(socioId, hash);
        } finally {
            if (pin != null) {
                Arrays.fill(pin, '\0');
            }
        }
    }

    /** Detecta PIN de un solo dígito repetido o en secuencia ascendente/descendente. */
    static boolean esPinTrivial(char[] pin) {
        if (pin == null || pin.length < 4 || pin.length > 6) return false;
        boolean repetido = true;
        boolean ascendente = true;
        boolean descendente = true;
        for (int i = 1; i < pin.length; i++) {
            repetido &= pin[i] == pin[0];
            ascendente &= pin[i] == pin[i - 1] + 1;
            descendente &= pin[i] == pin[i - 1] - 1;
        }
        return repetido || ascendente || descendente;
    }
}
