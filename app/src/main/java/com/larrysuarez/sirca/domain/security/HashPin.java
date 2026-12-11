package com.larrysuarez.sirca.domain.security;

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

    /** Coste recomendado por OWASP para PBKDF2-HMAC-SHA256. */
    public static final int ITERACIONES_POR_DEFECTO = 600_000;

    /** Evita aceptar registros manipulados con un coste demasiado bajo o alto. */
    private static final int ITERACIONES_MINIMAS_ACEPTADAS = 100_000;
    private static final int ITERACIONES_MAXIMAS_ACEPTADAS = 1_000_000;

    private static final int LONGITUD_SAL_BYTES = 16;
    private static final int LONGITUD_HASH_BYTES = 32;
    private static final String ALGORITMO = "pbkdf2-sha256";
    private static final String VERSION = "v1";
    private static final String ALGORITMO_HMAC = "HmacSHA256";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Cantidad de iteraciones usada al crear hashes nuevos. */
    private final int iteraciones;

    /** Generador criptográfico usado para crear una sal nueva por cada PIN. */
    private final SecureRandom random;

    /** Fuerza la ruta HMAC manual para poder probarla en la JVM. */
    private final boolean forzarHmacManual;

    /** Crea el hasher con el coste recomendado y el generador seguro del sistema. */
    public HashPin() {
        this(ITERACIONES_POR_DEFECTO, RANDOM, false);
    }

    /** Constructor de prueba para verificar ambas implementaciones del algoritmo. */
    HashPin(int iteraciones, SecureRandom random, boolean forzarHmacManual) {
        if (iteraciones < ITERACIONES_MINIMAS_ACEPTADAS
                || iteraciones > ITERACIONES_MAXIMAS_ACEPTADAS) {
            throw new IllegalArgumentException("El número de iteraciones está fuera del rango permitido");
        }

        this.iteraciones = iteraciones;
        this.random = Objects.requireNonNull(random, "random no puede ser null");
        this.forzarHmacManual = forzarHmacManual;
    }

    /**
     * Genera un registro seguro para almacenar en lugar del PIN original.
     * El PIN debe contener entre cuatro y seis dígitos ASCII.
     *
     * @param pin PIN en un arreglo que el llamador puede limpiar después
     * @return registro versionado con el formato algoritmo$versión$iteraciones$sal$hash
     */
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

    /**
     * Comprueba solo la estructura y los límites de coste de un registro guardado.
     * No confirma que el registro pertenezca a un PIN específico.
     *
     * @param registro texto almacenado
     * @return true si el registro tiene algoritmo, versión, coste, sal y hash válidos
     */
    public static boolean tieneFormatoValido(String registro) {
        if (registro == null) {
            return false;
        }

        String[] partes = registro.split("\\$", -1);
        if (partes.length != 5
                || !ALGORITMO.equals(partes[0])
                || !VERSION.equals(partes[1])) {
            return false;
        }

        int iteracionesGuardadas;
        try {
            iteracionesGuardadas = Integer.parseInt(partes[2]);
        } catch (NumberFormatException exception) {
            return false;
        }
        if (iteracionesGuardadas < ITERACIONES_MINIMAS_ACEPTADAS
                || iteracionesGuardadas > ITERACIONES_MAXIMAS_ACEPTADAS) {
            return false;
        }

        byte[] sal = desdeHexadecimal(partes[3]);
        byte[] hash = desdeHexadecimal(partes[4]);
        boolean valido = sal != null
                && sal.length == LONGITUD_SAL_BYTES
                && hash != null
                && hash.length == LONGITUD_HASH_BYTES;
        if (sal != null) Arrays.fill(sal, (byte) 0);
        if (hash != null) Arrays.fill(hash, (byte) 0);
        return valido;
    }

    /**
     * Comprueba un PIN contra un registro previamente generado.
     * Los PIN inválidos y los registros malformados producen false.
     *
     * @param pin PIN ingresado por el usuario
     * @param registro hash almacenado
     * @return true si el PIN coincide
     */
    public boolean verificar(char[] pin, String registro) {
        if (!esPinValido(pin) || !tieneFormatoValido(registro)) {
            return false;
        }

        String[] partes = registro.split("\\$", -1);
        if (partes.length != 5
                || !ALGORITMO.equals(partes[0])
                || !VERSION.equals(partes[1])) {
            return false;
        }

        int iteracionesGuardadas;
        try {
            iteracionesGuardadas = Integer.parseInt(partes[2]);
        } catch (NumberFormatException exception) {
            return false;
        }

        if (iteracionesGuardadas < ITERACIONES_MINIMAS_ACEPTADAS
                || iteracionesGuardadas > ITERACIONES_MAXIMAS_ACEPTADAS) {
            return false;
        }

        byte[] sal = desdeHexadecimal(partes[3]);
        byte[] hashGuardado = desdeHexadecimal(partes[4]);
        if (sal == null || sal.length != LONGITUD_SAL_BYTES
                || hashGuardado == null || hashGuardado.length != LONGITUD_HASH_BYTES) {
            if (sal != null) {
                Arrays.fill(sal, (byte) 0);
            }
            if (hashGuardado != null) {
                Arrays.fill(hashGuardado, (byte) 0);
            }
            return false;
        }

        byte[] hashCalculado = null;
        try {
            hashCalculado = derivar(
                    pin,
                    sal,
                    iteracionesGuardadas,
                    forzarHmacManual
            );
            // isEqual compara los bytes sin detenerse en la primera diferencia.
            return MessageDigest.isEqual(hashGuardado, hashCalculado);
        } finally {
            Arrays.fill(sal, (byte) 0);
            Arrays.fill(hashGuardado, (byte) 0);
            if (hashCalculado != null) {
                Arrays.fill(hashCalculado, (byte) 0);
            }
        }
    }

    /**
     * Valida el formato del PIN y lanza un error claro si se crea un hash inválido.
     */
    private static void validarPin(char[] pin) {
        if (!esPinValido(pin)) {
            throw new IllegalArgumentException("El PIN debe tener entre 4 y 6 dígitos");
        }
    }

    /** Comprueba longitud y dígitos sin crear una copia String del secreto. */
    private static boolean esPinValido(char[] pin) {
        if (pin == null || pin.length < 4 || pin.length > 6) {
            return false;
        }

        for (char digito : pin) {
            if (digito < '0' || digito > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * Deriva el hash con el proveedor estándar y usa HMAC directo si Android
     * no ofrece PBKDF2-HMAC-SHA256, como ocurre en API 24 y 25.
     */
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

    /** Implementación PBKDF2 de un bloque usando el HMAC-SHA256 del sistema. */
    private static byte[] derivarConHmac(char[] pin, byte[] sal, int iteraciones) {
        byte[] clave = new byte[pin.length];
        for (int indice = 0; indice < pin.length; indice++) {
            // El PIN validado solo contiene dígitos ASCII, por lo que cada uno cabe en un byte.
            clave[indice] = (byte) pin[indice];
        }

        byte[] bloque = Arrays.copyOf(sal, sal.length + 4);
        bloque[bloque.length - 1] = 1;
        byte[] acumulado = null;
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
            if (acumulado != null) {
                Arrays.fill(acumulado, (byte) 0);
            }
            throw new IllegalStateException("HMAC-SHA256 no está disponible", exception);
        } finally {
            Arrays.fill(clave, (byte) 0);
            Arrays.fill(bloque, (byte) 0);
            if (actual != null) {
                Arrays.fill(actual, (byte) 0);
            }
        }
    }

    /** Convierte bytes en hexadecimal para guardar el registro sin depender de Android. */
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

    /** Decodifica hexadecimal y devuelve null cuando el texto no es válido. */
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
