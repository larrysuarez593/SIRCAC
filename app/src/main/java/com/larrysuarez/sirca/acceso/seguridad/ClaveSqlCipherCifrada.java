package com.larrysuarez.sirca.acceso.seguridad;

import android.content.Context;

import com.larrysuarez.sirca.comun.seguridad.AlmacenPreferenciasCifradas;
import android.util.Base64;

import java.security.SecureRandom;
import java.util.Arrays;

/** Crea y recupera la clave aleatoria de SQLCipher desde preferencias protegidas por Keystore. */
public final class ClaveSqlCipherCifrada {

    private static final String ARCHIVO_PREFERENCIAS = "clave_bd_cifrada";
    private static final String ALIAS_CLAVE_CIFRADO = "sirca_clave_bd_v1";
    private static final String ALIAS_CLAVE_INDICE = "sirca_indice_clave_bd_v1";
    private static final String IDENTIFICADOR = "sqlcipher_passphrase";
    private static final int LONGITUD_CLAVE_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ClaveSqlCipherCifrada() {
    }

    /** Devuelve los bytes de clave y falla de forma cerrada si Keystore perdió el original. */
    public static byte[] obtener(Context context) {
        AlmacenPreferenciasCifradas almacen = new AlmacenPreferenciasCifradas(
                context,
                ARCHIVO_PREFERENCIAS,
                ALIAS_CLAVE_CIFRADO,
                ALIAS_CLAVE_INDICE
        );

        String claveCodificada = almacen.leer(IDENTIFICADOR);
        if (claveCodificada == null) {
            claveCodificada = crearYGuardar(almacen);
        }

        byte[] clave = Base64.decode(claveCodificada, Base64.NO_WRAP);
        if (clave.length != LONGITUD_CLAVE_BYTES) {
            Arrays.fill(clave, (byte) 0);
            throw new IllegalStateException("La clave cifrada de la base de datos no es válida");
        }
        return clave;
    }

    /** Genera la clave una sola vez y resuelve de forma segura una inicialización concurrente. */
    private static String crearYGuardar(AlmacenPreferenciasCifradas almacen) {
        byte[] clave = new byte[LONGITUD_CLAVE_BYTES];
        RANDOM.nextBytes(clave);
        String codificada = Base64.encodeToString(clave, Base64.NO_WRAP);
        Arrays.fill(clave, (byte) 0);

        if (almacen.guardarSiAusente(IDENTIFICADOR, codificada)) {
            return codificada;
        }

        String existente = almacen.leer(IDENTIFICADOR);
        if (existente == null) {
            throw new IllegalStateException("No se pudo recuperar la clave de la base de datos");
        }
        return existente;
    }
}
