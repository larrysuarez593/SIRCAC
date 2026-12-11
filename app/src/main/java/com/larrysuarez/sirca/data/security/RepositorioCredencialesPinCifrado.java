package com.larrysuarez.sirca.data.security;

import android.content.Context;

import com.larrysuarez.sirca.domain.security.HashPin;
import com.larrysuarez.sirca.domain.security.RepositorioCredencialesPin;

/** Guarda hashes de PIN cifrados con una clave independiente del almacén de intentos. */
public final class RepositorioCredencialesPinCifrado implements RepositorioCredencialesPin {

    private static final String ARCHIVO_PREFERENCIAS = "credenciales_pin_cifradas";
    private static final String ALIAS_CLAVE = "sirca_credenciales_pin_v1";
    private static final String ALIAS_INDICE = "sirca_indice_credenciales_pin_v1";

    private final AlmacenPreferenciasCifradas almacen;

    /** Crea el repositorio cifrado usando el contexto de aplicación. */
    public RepositorioCredencialesPinCifrado(Context context) {
        almacen = new AlmacenPreferenciasCifradas(
                context,
                ARCHIVO_PREFERENCIAS,
                ALIAS_CLAVE,
                ALIAS_INDICE
        );
    }

    @Override
    public synchronized String obtenerHash(String socioId) {
        String hash = almacen.leer(socioId);
        if (hash != null && !HashPin.tieneFormatoValido(hash)) {
            throw new IllegalStateException("La credencial de PIN guardada está malformada");
        }
        return hash;
    }

    @Override
    public synchronized boolean guardarHashSiNoExiste(String socioId, String hash) {
        if (!HashPin.tieneFormatoValido(hash)) {
            throw new IllegalArgumentException("Solo se pueden guardar hashes de PIN válidos");
        }
        return almacen.guardarSiAusente(socioId, hash);
    }
}
