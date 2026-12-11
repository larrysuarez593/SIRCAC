package com.larrysuarez.sirca.data.local;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteStatement;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Exporta la base local a un archivo cifrado protegido con una contraseña. */
public final class RespaldoDatosManager {

    private static final byte[] FIRMA = "SIRCABKP".getBytes(StandardCharsets.US_ASCII);
    private static final int VERSION_FORMATO = 1;
    private static final int ITERACIONES_KDF = 210_000;
    private static final int LONGITUD_SALT = 16;
    private static final int LONGITUD_CLAVE_SQLCIPHER = 32;
    private static final int LONGITUD_CLAVE_HMAC = 32;
    private static final int LONGITUD_MINIMA_CONTRASENA = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    private RespaldoDatosManager() {
    }

    /**
     * Genera una copia SQLCipher consistente y la escribe como paquete autenticado.
     * La contraseña no se conserva; el llamador debe entregarla como arreglo temporal.
     */
    public static void exportar(
            Context context,
            AppDatabase baseDatos,
            Uri destino,
            char[] contrasena,
            String metadatos
    ) throws IOException {
        if (context == null || baseDatos == null || destino == null
                || contrasena == null || metadatos == null || metadatos.trim().isEmpty()) {
            limpiar(contrasena);
            throw new IllegalArgumentException("Faltan datos para crear la copia de seguridad");
        }
        if (contrasena.length < LONGITUD_MINIMA_CONTRASENA) {
            limpiar(contrasena);
            throw new IllegalArgumentException(
                    "La contraseña de la copia debe tener al menos 12 caracteres"
            );
        }

        Context app = context.getApplicationContext();
        File archivoTemporal = null;
        byte[] salt = new byte[LONGITUD_SALT];
        RANDOM.nextBytes(salt);
        byte[] materialClaves = null;
        byte[] claveSqlCipher = null;
        byte[] claveHmac = null;

        try {
            archivoTemporal = File.createTempFile("sirca-respaldo-", ".db", app.getCacheDir());
            materialClaves = derivarClaves(contrasena, salt);
            claveSqlCipher = Arrays.copyOfRange(materialClaves, 0, LONGITUD_CLAVE_SQLCIPHER);
            claveHmac = Arrays.copyOfRange(
                    materialClaves,
                    LONGITUD_CLAVE_SQLCIPHER,
                    LONGITUD_SQLCIPHER_Y_HMAC()
            );

            crearCopiaSqlCipher(baseDatos, archivoTemporal, claveSqlCipher, metadatos);
            escribirPaquete(app.getContentResolver(), destino, archivoTemporal, salt, claveHmac);
        } catch (GeneralSecurityException exception) {
            throw new IOException("No se pudo proteger la copia de seguridad", exception);
        } catch (RuntimeException exception) {
            throw new IOException("No se pudo leer la base de datos para crear la copia", exception);
        } finally {
            limpiar(contrasena);
            limpiar(materialClaves);
            limpiar(claveSqlCipher);
            limpiar(claveHmac);
            limpiar(salt);
        eliminarArchivoYDiarios(archivoTemporal);
        }
    }

    private static void crearCopiaSqlCipher(
            AppDatabase baseDatos,
            File archivoTemporal,
            byte[] claveSqlCipher,
            String metadatos
    ) throws IOException {
        SupportSQLiteDatabase db = baseDatos.getOpenHelper().getWritableDatabase();
        String alias = "sirca_respaldo";
        boolean adjunta = false;
        String rutaSql = archivoTemporal.getAbsolutePath().replace("'", "''");
        String claveSql = "x'" + hexadecimal(claveSqlCipher) + "'";

        try {
            try (android.database.Cursor cursor = db.query("PRAGMA wal_checkpoint(TRUNCATE)")) {
                if (cursor.moveToFirst() && cursor.getInt(0) != 0) {
                    throw new IOException("La base de datos está ocupada; vuelve a intentarlo");
                }
            }
            db.execSQL("ATTACH DATABASE '" + rutaSql + "' AS " + alias + " KEY \"" + claveSql + "\"");
            adjunta = true;
            try (android.database.Cursor cursor = db.query(
                    "SELECT sqlcipher_export('" + alias + "')"
            )) {
                if (!cursor.moveToFirst()) {
                    throw new IOException("SQLCipher no pudo crear la copia de la base de datos");
                }
            }
            db.execSQL("CREATE TABLE " + alias + ".sirca_backup_metadata ("
                    + "id INTEGER NOT NULL PRIMARY KEY CHECK (id = 1), json TEXT NOT NULL)");
            SupportSQLiteStatement insertar = db.compileStatement(
                    "INSERT INTO " + alias + ".sirca_backup_metadata (id, json) VALUES (1, ?)"
            );
            try {
                insertar.bindString(1, metadatos);
                insertar.executeInsert();
            } finally {
                insertar.close();
            }
            db.execSQL("DETACH DATABASE " + alias);
            adjunta = false;
            if (!archivoTemporal.isFile() || archivoTemporal.length() == 0) {
                throw new IOException("La copia temporal de la base de datos quedó vacía");
            }
        } catch (IOException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new IOException("SQLCipher no pudo crear la copia de la base de datos", exception);
        } finally {
            if (adjunta) {
                try {
                    db.execSQL("DETACH DATABASE " + alias);
                } catch (RuntimeException ignored) {
                    // La base principal seguirá activa; la conexión se cerrará con Room si hace falta.
                }
            }
        }
    }

    private static void escribirPaquete(
            ContentResolver resolver,
            Uri destino,
            File archivoBaseDatos,
            byte[] salt,
            byte[] claveHmac
    ) throws IOException, GeneralSecurityException {
        OutputStream salidaCruda = resolver.openOutputStream(destino, "w");
        if (salidaCruda == null) {
            throw new IOException("No se pudo abrir el archivo de destino");
        }

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(claveHmac, "HmacSHA256"));
        try (DataOutputStream salida = new DataOutputStream(new BufferedOutputStream(salidaCruda));
             InputStream entrada = new BufferedInputStream(new FileInputStream(archivoBaseDatos))) {
            byte[] encabezado = crearEncabezado(salt);
            salida.write(encabezado);
            mac.update(encabezado);

            byte[] bloque = new byte[32 * 1024];
            int leidos;
            while ((leidos = entrada.read(bloque)) != -1) {
                salida.write(bloque, 0, leidos);
                mac.update(bloque, 0, leidos);
            }
            limpiar(bloque);
            salida.write(mac.doFinal());
            salida.flush();
        }
    }

    private static byte[] crearEncabezado(byte[] salt) throws IOException {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        try (DataOutputStream salida = new DataOutputStream(bytes)) {
            salida.write(FIRMA);
            salida.writeInt(VERSION_FORMATO);
            salida.writeInt(ITERACIONES_KDF);
            salida.write(salt);
        }
        return bytes.toByteArray();
    }

    private static byte[] derivarClaves(char[] contrasena, byte[] salt)
            throws GeneralSecurityException {
        byte[] claveContrasena = codificarContrasena(contrasena);
        byte[] mensaje = Arrays.copyOf(salt, salt.length + 4);
        byte[] salida = new byte[LONGITUD_SQLCIPHER_Y_HMAC()];
        byte[] u = null;
        byte[] acumulado = null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(claveContrasena, "HmacSHA256"));
            int bloques = (salida.length + 31) / 32;
            for (int numeroBloque = 1; numeroBloque <= bloques; numeroBloque++) {
                mensaje[mensaje.length - 4] = (byte) (numeroBloque >>> 24);
                mensaje[mensaje.length - 3] = (byte) (numeroBloque >>> 16);
                mensaje[mensaje.length - 2] = (byte) (numeroBloque >>> 8);
                mensaje[mensaje.length - 1] = (byte) numeroBloque;
                u = mac.doFinal(mensaje);
                acumulado = u.clone();
                for (int iteracion = 1; iteracion < ITERACIONES_KDF; iteracion++) {
                    byte[] siguiente = mac.doFinal(u);
                    limpiar(u);
                    u = siguiente;
                    for (int indice = 0; indice < acumulado.length; indice++) {
                        acumulado[indice] ^= u[indice];
                    }
                }
                int desplazamiento = (numeroBloque - 1) * acumulado.length;
                int longitud = Math.min(acumulado.length, salida.length - desplazamiento);
                System.arraycopy(acumulado, 0, salida, desplazamiento, longitud);
                limpiar(u);
                limpiar(acumulado);
                u = null;
                acumulado = null;
            }
            return salida;
        } catch (GeneralSecurityException | RuntimeException exception) {
            limpiar(salida);
            throw exception;
        } finally {
            limpiar(claveContrasena);
            limpiar(mensaje);
            limpiar(u);
            limpiar(acumulado);
        }
    }

    private static byte[] codificarContrasena(char[] contrasena)
            throws GeneralSecurityException {
        ByteBuffer codificado = null;
        try {
            codificado = StandardCharsets.UTF_8.newEncoder()
                    .encode(CharBuffer.wrap(contrasena));
            byte[] salida = new byte[codificado.remaining()];
            codificado.get(salida);
            return salida;
        } catch (CharacterCodingException exception) {
            throw new GeneralSecurityException("La contraseña contiene caracteres no válidos", exception);
        } finally {
            if (codificado != null && codificado.hasArray()) {
                Arrays.fill(codificado.array(), (byte) 0);
            }
        }
    }

    private static int LONGITUD_SQLCIPHER_Y_HMAC() {
        return LONGITUD_CLAVE_SQLCIPHER + LONGITUD_CLAVE_HMAC;
    }

    private static String hexadecimal(byte[] bytes) {
        StringBuilder salida = new StringBuilder(bytes.length * 2);
        for (byte valor : bytes) {
            salida.append(String.format(java.util.Locale.ROOT, "%02x", valor & 0xff));
        }
        return salida.toString();
    }

    private static void eliminarArchivoYDiarios(File archivo) {
        if (archivo == null) return;
        archivo.delete();
        new File(archivo.getPath() + "-wal").delete();
        new File(archivo.getPath() + "-shm").delete();
        new File(archivo.getPath() + "-journal").delete();
    }

    private static void limpiar(char[] datos) {
        if (datos != null) Arrays.fill(datos, '\u0000');
    }

    private static void limpiar(byte[] datos) {
        if (datos != null) Arrays.fill(datos, (byte) 0);
    }
}
