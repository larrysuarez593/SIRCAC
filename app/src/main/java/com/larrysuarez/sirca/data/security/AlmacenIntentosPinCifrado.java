package com.larrysuarez.sirca.data.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import com.larrysuarez.sirca.domain.security.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.security.EstadoIntentosPin;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.io.IOException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Guarda el estado de intentos cifrado con una clave protegida por Android Keystore. */
public final class AlmacenIntentosPinCifrado implements AlmacenIntentosPin {

    private static final String ARCHIVO_PREFERENCIAS = "intentos_pin_cifrados";
    private static final String ALIAS_CLAVE = "sirca_intentos_pin_v1";
    private static final String ALIAS_INDICE = "sirca_indice_intentos_pin_v1";
    private static final String PROVEEDOR = "AndroidKeyStore";
    private static final String TRANSFORMACION = "AES/GCM/NoPadding";
    private static final int LONGITUD_TAG_BITS = 128;

    private final SharedPreferences preferencias;

    public AlmacenIntentosPinCifrado(Context context) {
        preferencias = context.getApplicationContext().getSharedPreferences(
                ARCHIVO_PREFERENCIAS,
                Context.MODE_PRIVATE
        );
    }

    @Override
    public synchronized EstadoIntentosPin cargar(String socioId) {
        String clavePreferencia = clavePara(socioId);
        String valor = preferencias.getString(clavePreferencia, null);
        if (valor == null) {
            return null;
        }

        byte[] cifrado = null;
        byte[] claro = null;
        try {
            cifrado = Base64.decode(valor, Base64.NO_WRAP);
            if (cifrado.length <= 12) {
                throw new IllegalStateException("Registro cifrado de intentos inválido");
            }
            byte[] iv = Arrays.copyOfRange(cifrado, 0, 12);
            byte[] contenido = Arrays.copyOfRange(cifrado, 12, cifrado.length);
            try {
                Cipher cipher = Cipher.getInstance(TRANSFORMACION);
                cipher.init(Cipher.DECRYPT_MODE, obtenerClave(), new GCMParameterSpec(LONGITUD_TAG_BITS, iv));
                cipher.updateAAD(clavePreferencia.getBytes(StandardCharsets.UTF_8));
                claro = cipher.doFinal(contenido);
                return decodificarEstado(new String(claro, StandardCharsets.UTF_8));
            } finally {
                Arrays.fill(iv, (byte) 0);
                Arrays.fill(contenido, (byte) 0);
            }
        } catch (GeneralSecurityException | IOException | IllegalArgumentException exception) {
            // No se restablece silenciosamente un registro ilegible: podría quitar un bloqueo activo.
            throw new IllegalStateException("No se pudo leer el estado seguro de intentos", exception);
        } finally {
            if (cifrado != null) Arrays.fill(cifrado, (byte) 0);
            if (claro != null) Arrays.fill(claro, (byte) 0);
        }
    }

    @Override
    public synchronized void guardar(String socioId, EstadoIntentosPin estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado de intentos no puede ser null");
        }

        byte[] claro = (estado.getFallosConsecutivos() + ":" + estado.getBloqueadoHastaMillis())
                .getBytes(StandardCharsets.UTF_8);
        byte[] cifrado = null;
        try {
            String clavePreferencia = clavePara(socioId);
            Cipher cipher = Cipher.getInstance(TRANSFORMACION);
            cipher.init(Cipher.ENCRYPT_MODE, obtenerClave());
            cipher.updateAAD(clavePreferencia.getBytes(StandardCharsets.UTF_8));
            byte[] iv = cipher.getIV();
            byte[] contenido = cipher.doFinal(claro);
            cifrado = new byte[iv.length + contenido.length];
            System.arraycopy(iv, 0, cifrado, 0, iv.length);
            System.arraycopy(contenido, 0, cifrado, iv.length, contenido.length);
            Arrays.fill(iv, (byte) 0);
            Arrays.fill(contenido, (byte) 0);

            String valor = Base64.encodeToString(cifrado, Base64.NO_WRAP);
            boolean guardado = preferencias.edit().putString(clavePreferencia, valor).commit();
            if (!guardado) {
                throw new IllegalStateException("No se pudo guardar el estado de intentos");
            }
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalStateException("No se pudo cifrar el estado de intentos", exception);
        } finally {
            Arrays.fill(claro, (byte) 0);
            if (cifrado != null) Arrays.fill(cifrado, (byte) 0);
        }
    }

    /** Usa un HMAC para que los identificadores no queden visibles ni sean fáciles de adivinar. */
    private static String clavePara(String socioId) {
        if (socioId == null || socioId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del socio no puede estar vacío");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(obtenerClaveIndice());
            byte[] hash = mac.doFinal(socioId.trim().getBytes(StandardCharsets.UTF_8));
            try {
                return "s_" + Base64.encodeToString(hash, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            } finally {
                Arrays.fill(hash, (byte) 0);
            }
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalStateException("No se pudo proteger el identificador del socio", exception);
        }
    }

    /** Clave HMAC independiente para calcular claves opacas de preferencias. */
    private static SecretKey obtenerClaveIndice() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(PROVEEDOR);
        keyStore.load(null);
        if (keyStore.containsAlias(ALIAS_INDICE)) {
            return ((KeyStore.SecretKeyEntry) keyStore.getEntry(ALIAS_INDICE, null)).getSecretKey();
        }

        KeyGenerator generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, PROVEEDOR);
        generador.init(new KeyGenParameterSpec.Builder(ALIAS_INDICE, KeyProperties.PURPOSE_SIGN)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build());
        return generador.generateKey();
    }

    private static EstadoIntentosPin decodificarEstado(String valor) {
        String[] partes = valor.split(":", -1);
        if (partes.length != 2) {
            throw new IllegalStateException("Estado de intentos malformado");
        }
        try {
            return new EstadoIntentosPin(Integer.parseInt(partes[0]), Long.parseLong(partes[1]));
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Estado de intentos malformado", exception);
        }
    }

    /** Obtiene o crea una clave AES que permanece fuera del almacenamiento de preferencias. */
    private static SecretKey obtenerClave() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(PROVEEDOR);
        keyStore.load(null);
        if (keyStore.containsAlias(ALIAS_CLAVE)) {
            return ((KeyStore.SecretKeyEntry) keyStore.getEntry(ALIAS_CLAVE, null)).getSecretKey();
        }

        KeyGenerator generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVEEDOR);
        generador.init(new KeyGenParameterSpec.Builder(
                ALIAS_CLAVE,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generador.generateKey();
    }
}
