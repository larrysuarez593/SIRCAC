package com.larrysuarez.sirca.acceso.seguridad;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import com.larrysuarez.sirca.domain.acceso.seguridad.AlmacenTokenDispositivo;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Almacena el token de dispositivo cifrado con Android Keystore y el UUID de instalación.
 */
public final class AlmacenTokenDispositivoCifrado implements AlmacenTokenDispositivo {

    private static final String PREFS = "sirca_sync_dispositivo";
    private static final String KEY_ID_INSTALACION = "id_instalacion";
    private static final String KEY_TOKEN_CIFRADO = "token_cifrado";
    private static final String ALIAS_KEYSTORE = "sirca_sync_token_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    private final SharedPreferences prefs;

    public AlmacenTokenDispositivoCifrado(Context context) {
        Objects.requireNonNull(context, "context es obligatorio");
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Override
    public synchronized String obtenerOGenerarIdInstalacion() {
        String actual = prefs.getString(KEY_ID_INSTALACION, null);
        if (actual != null && !actual.trim().isEmpty()) {
            return actual;
        }
        String nuevo = UUID.randomUUID().toString();
        if (!prefs.edit().putString(KEY_ID_INSTALACION, nuevo).commit()) {
            throw new IllegalStateException("No se pudo persistir el ID de instalación");
        }
        return nuevo;
    }

    @Override
    public synchronized void guardarToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("token es obligatorio");
        }
        byte[] plano = token.trim().getBytes(StandardCharsets.UTF_8);
        byte[] iv = null;
        byte[] cifrado = null;
        byte[] combinado = null;
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, obtenerOCrearClave());
            iv = cipher.getIV();
            if (iv == null || iv.length != IV_BYTES) {
                throw new IllegalStateException("El proveedor generó una IV AES-GCM inválida");
            }
            cifrado = cipher.doFinal(plano);
            combinado = new byte[iv.length + cifrado.length];
            System.arraycopy(iv, 0, combinado, 0, iv.length);
            System.arraycopy(cifrado, 0, combinado, iv.length, cifrado.length);
            boolean guardado = prefs.edit()
                    .putString(KEY_TOKEN_CIFRADO, Base64.encodeToString(combinado, Base64.NO_WRAP))
                    .commit();
            if (!guardado) {
                throw new IllegalStateException("No se pudo guardar el token de dispositivo");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cifrar el token de dispositivo", e);
        } finally {
            Arrays.fill(plano, (byte) 0);
            if (iv != null) Arrays.fill(iv, (byte) 0);
            if (cifrado != null) Arrays.fill(cifrado, (byte) 0);
            if (combinado != null) Arrays.fill(combinado, (byte) 0);
        }
    }

    @Override
    public synchronized Optional<String> obtenerToken() {
        String codificado = prefs.getString(KEY_TOKEN_CIFRADO, null);
        if (codificado == null || codificado.isEmpty()) {
            return Optional.empty();
        }
        byte[] combinado = null;
        byte[] iv = null;
        byte[] cifrado = null;
        byte[] plano = null;
        try {
            combinado = Base64.decode(codificado, Base64.NO_WRAP);
            if (combinado.length <= IV_BYTES) {
                return Optional.empty();
            }
            iv = new byte[IV_BYTES];
            cifrado = new byte[combinado.length - IV_BYTES];
            System.arraycopy(combinado, 0, iv, 0, IV_BYTES);
            System.arraycopy(combinado, IV_BYTES, cifrado, 0, cifrado.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, obtenerOCrearClave(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            plano = cipher.doFinal(cifrado);
            return Optional.of(new String(plano, StandardCharsets.UTF_8));
        } catch (Exception e) {
            return Optional.empty();
        } finally {
            if (combinado != null) Arrays.fill(combinado, (byte) 0);
            if (iv != null) Arrays.fill(iv, (byte) 0);
            if (cifrado != null) Arrays.fill(cifrado, (byte) 0);
            if (plano != null) Arrays.fill(plano, (byte) 0);
        }
    }

    @Override
    public synchronized void limpiarToken() {
        prefs.edit().remove(KEY_TOKEN_CIFRADO).commit();
    }

    private static SecretKey obtenerOCrearClave() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS_KEYSTORE)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS_KEYSTORE, null)).getSecretKey();
        }
        KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(
                ALIAS_KEYSTORE,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }
}
