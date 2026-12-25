package com.larrysuarez.sirca.domain.acceso.seguridad;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Crea y verifica hashes de PIN usando PBKDF2-HMAC-SHA256 y una sal aleatoria.
 * El formato guardado incluye algoritmo, versión, iteraciones, sal y resultado.
 */
public final class HashPin {

    public static final int ITERACIONES_POR_DEFECTO = 100_000;
    private static final int ITERACIONES_MINIMAS_ACEPTADAS = 100_000;
    private static final int ITERACIONES_MAXIMAS_ACEPTADAS = 1_000_000;
    private static final int LONGITUD_SAL_BYTES = 16;
    private static final int LONGITUD_HASH_BYTES = 32;
    private static final String ALGORITMO = "pbkdf2-sha256";
    private static final String VERSION = "v1";
    private static final String ALGORITMO_HMAC = "HmacSHA256";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int iteraciones;
    private final SecureRandom random;
    private final boolean forzarHmacManual;

    public HashPin() {
        this(ITERACIONES_POR_DEFECTO, RANDOM, false);
    }

    HashPin(int iteraciones, SecureRandom random, boolean forzarHmacManual) {
        if (iteraciones < ITERACIONES_MINIMAS_ACEPTADAS
                || iteraciones > ITERACIONES_MAXIMAS_ACEPTADAS) {
            throw new IllegalArgumentException("El número de iteraciones está fuera del rango permitido");
        }
        this.iteraciones = iteraciones;
        this.random = Objects.requireNonNull(random, "random no puede ser null");
        this.forzarHmacManual = forzarHmacManual;
    }

    public String hash(char[] pin) {
        validarPin(pin);
        byte[] sal = new byte[LONGITUD_SAL_BYTES];
        random.nextBytes(sal);
        byte[] resultado = null;
        try {
            resultado = derivar(pin, sal, iteraciones, forzarHmacManual);
            return ALGORITMO + "$" + VERSION + "$" + iteraciones
                    + "$" + aHexadecimal(sal)
                    + "$" + aHexadecimal(resultado);
        } finally {
            Arrays.fill(sal, (byte) 0);
            if (resultado != null) {
                Arrays.fill(resultado, (byte) 0);
            }
        }
    }

    public static boolean tieneFormatoValido(String registro) {
        String[] partes = extraerPartesRegistro(registro);
        if (partes == null) {
            return false;
        }

        int iteracionesGuardadas = parsearIteraciones(partes[2]);
        if (iteracionesGuardadas < ITERACIONES_MINIMAS_ACEPTADAS
                || iteracionesGuardadas > ITERACIONES_MAXIMAS_ACEPTADAS) {
            return false;
        }

        byte[] sal = desdeHexadecimal(partes[3]);
        byte[] hash = desdeHexadecimal(partes[4]);
        boolean valido = sal != null && sal.length == LONGITUD_SAL_BYTES
                && hash != null && hash.length == LONGITUD_HASH_BYTES;
        if (sal != null) Arrays.fill(sal, (byte) 0);
        if (hash != null) Arrays.fill(hash, (byte) 0);
        return valido;
    }

    /** Indica si el hash guardado usa un número de iteraciones distinto al configurado actualmente. */
    public boolean requiereRehash(String registro) {
        if (!tieneFormatoValido(registro)) {
            return false;
        }
        String[] partes = registro.split("\\$");
        return Integer.parseInt(partes[2]) != iteraciones;
    }

    public boolean verificar(char[] pin, String registro) {
        if (esPinValido(pin) || !tieneFormatoValido(registro)) {
            return false;
        }
        String[] partes = extraerPartesRegistro(registro);
        int iteracionesGuardadas = parsearIteraciones(partes[2]);
        byte[] sal = desdeHexadecimal(partes[3]);
        byte[] hashGuardado = desdeHexadecimal(partes[4]);
        if (sal == null || hashGuardado == null) {
            limpiarArreglosSeguros(sal, hashGuardado, null);
            return false;
        }

        byte[] hashCalculado = null;
        try {
            hashCalculado = derivar(pin, sal, iteracionesGuardadas, forzarHmacManual);
            return MessageDigest.isEqual(hashGuardado, hashCalculado);
        } finally {
            limpiarArreglosSeguros(sal, hashGuardado, hashCalculado);
        }
    }

    private static String[] extraerPartesRegistro(String registro) {
        if (registro == null) return null;
        String[] partes = registro.split("\\$", -1);
        if (partes.length != 5 || !ALGORITMO.equals(partes[0]) || !VERSION.equals(partes[1])) {
            return null;
        }
        return partes;
    }

    private static int parsearIteraciones(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private static void limpiarArreglosSeguros(byte[] sal, byte[] hash1, byte[] hash2) {
        if (sal != null) Arrays.fill(sal, (byte) 0);
        if (hash1 != null) Arrays.fill(hash1, (byte) 0);
        if (hash2 != null) Arrays.fill(hash2, (byte) 0);
    }

    private static void validarPin(char[] pin) {
        if (esPinValido(pin)) {
            throw new IllegalArgumentException("El PIN debe tener entre 4 y 6 dígitos");
        }
    }

    private static boolean esPinValido(char[] pin) {
        if (pin == null || pin.length < 4 || pin.length > 6) {
            return true;
        }
        for (char digito : pin) {
            if (digito < '0' || digito > '9') {
                return true;
            }
        }
        return false;
    }

    private static byte[] derivar(
            char[] pin,
            byte[] sal,
            int iteraciones,
            boolean forzarHmacManual
    ) {
        if (!forzarHmacManual) {
            PBEKeySpec especificacion = new PBEKeySpec(
                    pin,
                    sal,
                    iteraciones,
                    LONGITUD_HASH_BYTES * 8
            );
            try {
                SecretKeyFactory fabrica = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                byte[] resultado = fabrica.generateSecret(especificacion).getEncoded();
                if (resultado == null || resultado.length != LONGITUD_HASH_BYTES) {
                    throw new IllegalStateException("El proveedor generó un hash con longitud inválida");
                }
                return resultado;
            } catch (NoSuchAlgorithmException algoritmoNoDisponible) {
                // Compatibilidad para Android API 24 y 25.
            } catch (GeneralSecurityException exception) {
                throw new IllegalStateException("No se pudo calcular el hash del PIN", exception);
            } finally {
                especificacion.clearPassword();
            }
        }
        return derivarConHmac(pin, sal, iteraciones);
    }

    private static byte[] derivarConHmac(char[] pin, byte[] sal, int iteraciones) {
        byte[] clave = new byte[pin.length];
        for (int indice = 0; indice < pin.length; indice++) {
            clave[indice] = (byte) pin[indice];
        }
        byte[] bloque = Arrays.copyOf(sal, sal.length + 4);
        bloque[bloque.length - 1] = 1;
        byte[] acumulado;
        byte[] actual = null;

        try {
            Mac mac = Mac.getInstance(ALGORITMO_HMAC);
            mac.init(new SecretKeySpec(clave, ALGORITMO_HMAC));
            actual = mac.doFinal(bloque);
            acumulado = actual.clone();

            for (int iteracion = 1; iteracion < iteraciones; iteracion++) {
                byte[] siguiente = mac.doFinal(actual);
                Arrays.fill(actual, (byte) 0);
                actual = siguiente;
                for (int indice = 0; indice < acumulado.length; indice++) {
                    acumulado[indice] ^= actual[indice];
                }
            }
            return acumulado;
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 no está disponible", exception);
        } finally {
            Arrays.fill(clave, (byte) 0);
            Arrays.fill(bloque, (byte) 0);
            if (actual != null) {
                Arrays.fill(actual, (byte) 0);
            }
        }
    }

    private static String aHexadecimal(byte[] bytes) {
        char[] digitos = "0123456789abcdef".toCharArray();
        char[] salida = new char[bytes.length * 2];
        for (int indice = 0; indice < bytes.length; indice++) {
            int valor = bytes[indice] & 0xff;
            salida[indice * 2] = digitos[valor >>> 4];
            salida[indice * 2 + 1] = digitos[valor & 0x0f];
        }
        return new String(salida);
    }

    private static byte[] desdeHexadecimal(String texto) {
        if (texto == null || texto.isEmpty() || texto.length() % 2 != 0) {
            return null;
        }
        byte[] salida = new byte[texto.length() / 2];
        for (int indice = 0; indice < salida.length; indice++) {
            int alto = Character.digit(texto.charAt(indice * 2), 16);
            int bajo = Character.digit(texto.charAt(indice * 2 + 1), 16);
            if (alto < 0 || bajo < 0) {
                Arrays.fill(salida, (byte) 0);
                return null;
            }
            salida[indice] = (byte) ((alto << 4) | bajo);
        }
        return salida;
    }
}
