package com.larrysuarez.sirca.comun.seguridad;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Guarda valores cifrados con AES-GCM y oculta las claves de preferencias con HMAC.
 * Cada tipo de dato usa su propio archivo y sus propios alias de Android Keystore.
 */
public final class AlmacenPreferenciasCifradas {

    private static final String PROVEEDOR = "AndroidKeyStore";
    private static final String TRANSFORMACION = "AES/GCM/NoPadding";
    private static final int LONGITUD_IV_BYTES = 12;
    private static final int LONGITUD_TAG_BITS = 128;

    private final SharedPreferences preferencias;
    private final String aliasClaveCifrado;
    private final String aliasClaveIndice;

    public AlmacenPreferenciasCifradas(
            Context context,
            String nombreArchivo,
            String aliasClaveCifrado,
            String aliasClaveIndice
    ) {
        if (context == null) {
            throw new IllegalArgumentException("El contexto no puede ser null");
        }
        preferencias = context.getApplicationContext().getSharedPreferences(
                nombreArchivo,
                Context.MODE_PRIVATE
        );
        this.aliasClaveCifrado = aliasClaveCifrado;
        this.aliasClaveIndice = aliasClaveIndice;
    }

    public synchronized String leer(String identificador) {
        String clavePreferencia = clavePara(identificador);
        String valorCodificado = preferencias.getString(clavePreferencia, null);
        if (valorCodificado == null) {
            return null;
        }

        byte[] cifrado = null;
        try {
            cifrado = Base64.decode(valorCodificado, Base64.NO_WRAP);
            if (cifrado.length <= LONGITUD_IV_BYTES) {
                throw new IllegalStateException("El registro cifrado está incompleto");
            }
            return descifrarBytes(cifrado, clavePreferencia);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException exception) {
            throw new IllegalStateException("No se pudo leer el dato cifrado", exception);
        } finally {
            if (cifrado != null) {
                Arrays.fill(cifrado, (byte) 0);
            }
        }
    }

    private String descifrarBytes(byte[] cifrado, String clavePreferencia) throws GeneralSecurityException, IOException {
        byte[] iv = Arrays.copyOfRange(cifrado, 0, LONGITUD_IV_BYTES);
        byte[] contenido = Arrays.copyOfRange(cifrado, LONGITUD_IV_BYTES, cifrado.length);
        byte[] claro = null;
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMACION);
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    obtenerClaveCifrado(),
                    new GCMParameterSpec(LONGITUD_TAG_BITS, iv)
            );
            cipher.updateAAD(clavePreferencia.getBytes(StandardCharsets.UTF_8));
            claro = cipher.doFinal(contenido);
            return new String(claro, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(iv, (byte) 0);
            Arrays.fill(contenido, (byte) 0);
            if (claro != null) Arrays.fill(claro, (byte) 0);
        }
    }

    public synchronized void guardar(String identificador, String valor) {
        if (valor == null) {
            throw new IllegalArgumentException("El valor no puede ser null");
        }
        String clavePreferencia = clavePara(identificador);
        synchronized (preferencias) {
            guardarCifrado(clavePreferencia, valor);
        }
    }

    public synchronized boolean guardarSiAusente(String identificador, String valor) {
        if (valor == null) {
            throw new IllegalArgumentException("El valor no puede ser null");
        }
        String clavePreferencia = clavePara(identificador);
        synchronized (preferencias) {
            if (preferencias.contains(clavePreferencia)) {
                return false;
            }
            guardarCifrado(clavePreferencia, valor);
            return true;
        }
    }

    private void guardarCifrado(String clavePreferencia, String valor) {
        byte[] claro = valor.getBytes(StandardCharsets.UTF_8);
        byte[] cifrado = null;
        try {
            cifrado = encriptarBytes(claro, clavePreferencia);
            String valorCodificado = Base64.encodeToString(cifrado, Base64.NO_WRAP);
            boolean guardado = preferencias.edit().putString(clavePreferencia, valorCodificado).commit();
            if (!guardado) {
                throw new IllegalStateException("No se pudo guardar el dato cifrado");
            }
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalStateException("No se pudo cifrar el dato", exception);
        } finally {
            Arrays.fill(claro, (byte) 0);
            if (cifrado != null) Arrays.fill(cifrado, (byte) 0);
        }
    }

    private byte[] encriptarBytes(byte[] claro, String clavePreferencia) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMACION);
        cipher.init(Cipher.ENCRYPT_MODE, obtenerClaveCifrado());
        cipher.updateAAD(clavePreferencia.getBytes(StandardCharsets.UTF_8));
        byte[] iv = cipher.getIV();
        if (iv == null || iv.length != LONGITUD_IV_BYTES) {
            throw new IllegalStateException("El proveedor generó una IV AES-GCM inválida");
        }
        byte[] contenido = cipher.doFinal(claro);
        byte[] cifrado = new byte[iv.length + contenido.length];
        System.arraycopy(iv, 0, cifrado, 0, iv.length);
        System.arraycopy(contenido, 0, cifrado, iv.length, contenido.length);
        Arrays.fill(iv, (byte) 0);
        Arrays.fill(contenido, (byte) 0);
        return cifrado;
    }

    private String clavePara(String identificador) {
        if (identificador == null || identificador.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador no puede estar vacío");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(obtenerClaveIndice());
            byte[] hash = mac.doFinal(identificador.trim().getBytes(StandardCharsets.UTF_8));
            try {
                return "s_" + Base64.encodeToString(hash, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            } finally {
                Arrays.fill(hash, (byte) 0);
            }
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalStateException("No se pudo proteger el identificador", exception);
        }
    }

    private SecretKey obtenerClaveCifrado() throws GeneralSecurityException, IOException {
        KeyStore keyStore = cargarKeyStore();
        if (keyStore.containsAlias(aliasClaveCifrado)) {
            return leerClave(keyStore, aliasClaveCifrado);
        }
        asegurarNoPerderDatosSinClave();
        KeyGenerator generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVEEDOR);
        generador.init(new KeyGenParameterSpec.Builder(
                aliasClaveCifrado,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generador.generateKey();
    }

    private SecretKey obtenerClaveIndice() throws GeneralSecurityException, IOException {
        KeyStore keyStore = cargarKeyStore();
        if (keyStore.containsAlias(aliasClaveIndice)) {
            return leerClave(keyStore, aliasClaveIndice);
        }
        asegurarNoPerderDatosSinClave();
        KeyGenerator generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, PROVEEDOR);
        generador.init(new KeyGenParameterSpec.Builder(
                aliasClaveIndice,
                KeyProperties.PURPOSE_SIGN
        ).setDigests(KeyProperties.DIGEST_SHA256).build());
        return generador.generateKey();
    }

    private void asegurarNoPerderDatosSinClave() {
        Map<String, ?> existentes = preferencias.getAll();
        if (!existentes.isEmpty()) {
            throw new IllegalStateException(
                    "Falta una clave de Android Keystore necesaria para leer los datos guardados"
            );
        }
    }

    private static KeyStore cargarKeyStore() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(PROVEEDOR);
        keyStore.load(null);
        return keyStore;
    }

    private static SecretKey leerClave(KeyStore keyStore, String alias)
            throws GeneralSecurityException {
        KeyStore.Entry entrada = keyStore.getEntry(alias, null);
        if (!(entrada instanceof KeyStore.SecretKeyEntry)) {
            throw new GeneralSecurityException("La clave protegida no está disponible");
        }
        return ((KeyStore.SecretKeyEntry) entrada).getSecretKey();
    }
}
