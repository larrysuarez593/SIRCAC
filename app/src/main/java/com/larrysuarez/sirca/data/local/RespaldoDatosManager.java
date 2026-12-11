package com.larrysuarez.sirca.data.local;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.larrysuarez.sirca.data.security.ClaveSqlCipherCifrada;
import com.larrysuarez.sirca.data.security.DatosCajaManager;
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado;
import com.larrysuarez.sirca.domain.model.DatosCaja;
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
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.json.JSONException;
import org.json.JSONObject;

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

    /** Valida un paquete y restaura la base y credenciales en el almacenamiento de este equipo. */
    public static void importar(Context context, Uri origen, char[] contrasena) throws IOException {
        if (context == null || origen == null || contrasena == null) {
            limpiar(contrasena);
            throw new IllegalArgumentException("Faltan datos para restaurar la copia");
        }
        if (contrasena.length < LONGITUD_MINIMA_CONTRASENA) {
            limpiar(contrasena);
            throw new IllegalArgumentException("La contraseña de la copia no es válida");
        }

        Context app = context.getApplicationContext();
        File paquete = null;
        File archivoImportado = null;
        File archivoPreparado = null;
        String nombreTemporal = "sirca-import-" + UUID.randomUUID() + ".db";
        byte[] material = null;
        byte[] claveSqlCipher = null;
        byte[] claveHmac = null;
        byte[] claveLocal = null;
        AppDatabase temporal = null;
        try {
            paquete = File.createTempFile("sirca-paquete-", ".tmp", app.getCacheDir());
            copiarPaquete(app.getContentResolver(), origen, paquete);
            byte[] salt = validarPaquete(paquete);
            material = derivarClaves(contrasena, salt);
            limpiar(salt);
            claveSqlCipher = Arrays.copyOfRange(material, 0, LONGITUD_CLAVE_SQLCIPHER);
            claveHmac = Arrays.copyOfRange(material, LONGITUD_CLAVE_SQLCIPHER,
                    LONGITUD_SQLCIPHER_Y_HMAC());

            archivoImportado = app.getDatabasePath(nombreTemporal);
            eliminarArchivoYDiarios(archivoImportado);
            extraerBase(paquete, archivoImportado, claveHmac);
            temporal = AppDatabase.abrirTemporal(app, nombreTemporal, claveSqlCipher);
            SupportSQLiteDatabase dbTemporal = temporal.getOpenHelper().getWritableDatabase();
            verificarIntegridad(dbTemporal);
            String jsonMetadatos = leerMetadatos(dbTemporal);
            JSONObject metadatos = new JSONObject(jsonMetadatos);
            DatosCaja datosCaja = leerDatosCaja(metadatos);
            Map<String, String> hashesPin = leerHashesPin(metadatos);

            dbTemporal.execSQL("DROP TABLE sirca_backup_metadata");
            claveLocal = ClaveSqlCipherCifrada.obtener(app);
            archivoPreparado = app.getDatabasePath("sirca-restaurada-"
                    + UUID.randomUUID() + ".db");
            copiarCifrada(dbTemporal, archivoPreparado, claveLocal);
            temporal.close();
            temporal = null;
            eliminarArchivoYDiarios(archivoImportado);

            AppDatabase.cerrar();
            File anterior = reemplazarBaseAtomico(app, archivoPreparado);
            archivoPreparado = null;
            try {
                new DatosCajaManager(app).restaurar(datosCaja);
                new RepositorioCredencialesPinCifrado(app).restaurarHashes(hashesPin);
            } catch (RuntimeException exception) {
                restaurarBaseAnterior(app, anterior);
                throw exception;
            }
            if (anterior != null) eliminarArchivoYDiarios(anterior);
        } catch (GeneralSecurityException exception) {
            throw new IOException("No se pudo validar la contraseña de la copia", exception);
        } catch (JSONException exception) {
            throw new IOException("La copia no contiene datos institucionales válidos", exception);
        } catch (RuntimeException exception) {
            throw new IOException("La copia está dañada o no corresponde a esta versión", exception);
        } finally {
            if (temporal != null) temporal.close();
            limpiar(contrasena);
            limpiar(material);
            limpiar(claveSqlCipher);
            limpiar(claveHmac);
            limpiar(claveLocal);
            if (paquete != null) paquete.delete();
            eliminarArchivoYDiarios(archivoImportado);
            eliminarArchivoYDiarios(archivoPreparado);
        }
    }

    private static void copiarPaquete(ContentResolver resolver, Uri origen, File destino)
            throws IOException {
        InputStream crudo = resolver.openInputStream(origen);
        if (crudo == null) throw new IOException("No se pudo leer el archivo seleccionado");
        try (InputStream entrada = new BufferedInputStream(crudo);
             OutputStream salida = new BufferedOutputStream(new java.io.FileOutputStream(destino))) {
            byte[] bloque = new byte[32 * 1024];
            long total = 0;
            int leidos;
            while ((leidos = entrada.read(bloque)) != -1) {
                total += leidos;
                if (total > 512L * 1024L * 1024L) {
                    throw new IOException("La copia supera el tamaño permitido de 512 MB");
                }
                salida.write(bloque, 0, leidos);
            }
        }
    }

    private static byte[] validarPaquete(File archivo) throws IOException {
        final int longitudEncabezado = FIRMA.length + 4 + 4 + LONGITUD_SALT;
        try (RandomAccessFile entrada = new RandomAccessFile(archivo, "r")) {
            if (entrada.length() < longitudEncabezado + 4096 + LONGITUD_CLAVE_HMAC) {
                throw new IOException("El archivo no contiene una copia completa");
            }
            byte[] firma = new byte[FIRMA.length];
            entrada.readFully(firma);
            if (!Arrays.equals(firma, FIRMA) || entrada.readInt() != VERSION_FORMATO
                    || entrada.readInt() != ITERACIONES_KDF) {
                throw new IOException("El formato de la copia no es compatible");
            }
            byte[] salt = new byte[LONGITUD_SALT];
            entrada.readFully(salt);
            return salt;
        }
    }

    private static void extraerBase(File paquete, File destino, byte[] claveHmac)
            throws IOException, GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(claveHmac, "HmacSHA256"));
        try (RandomAccessFile entrada = new RandomAccessFile(paquete, "r")) {
            long contenido = entrada.length() - LONGITUD_CLAVE_HMAC;
            entrada.seek(0);
            byte[] bloque = new byte[32 * 1024];
            long pendiente = contenido;
            while (pendiente > 0) {
                int leidos = entrada.read(bloque, 0, (int) Math.min(bloque.length, pendiente));
                if (leidos < 0) throw new IOException("La copia está truncada");
                mac.update(bloque, 0, leidos);
                pendiente -= leidos;
            }
            byte[] etiquetaGuardada = new byte[LONGITUD_CLAVE_HMAC];
            entrada.readFully(etiquetaGuardada);
            if (!MessageDigest.isEqual(mac.doFinal(), etiquetaGuardada)) {
                throw new IOException("La contraseña es incorrecta o la copia fue alterada");
            }

            entrada.seek(FIRMA.length + 8L + LONGITUD_SALT);
            long restante = contenido - entrada.getFilePointer();
            try (OutputStream salida = new BufferedOutputStream(new java.io.FileOutputStream(destino))) {
                while (restante > 0) {
                    int leidos = entrada.read(bloque, 0, (int) Math.min(bloque.length, restante));
                    if (leidos < 0) throw new IOException("La base de la copia está truncada");
                    salida.write(bloque, 0, leidos);
                    restante -= leidos;
                }
            }
            limpiar(bloque);
            limpiar(etiquetaGuardada);
        }
    }

    private static void verificarIntegridad(SupportSQLiteDatabase db) throws IOException {
        try (android.database.Cursor cursor = db.query("PRAGMA integrity_check")) {
            if (!cursor.moveToFirst() || !"ok".equalsIgnoreCase(cursor.getString(0))) {
                throw new IOException("La base de datos de la copia no pasó la revisión de integridad");
            }
        }
    }

    private static String leerMetadatos(SupportSQLiteDatabase db) throws IOException {
        try (android.database.Cursor cursor = db.query(
                "SELECT json FROM sirca_backup_metadata WHERE id = 1"
        )) {
            if (!cursor.moveToFirst()) throw new IOException("La copia no contiene sus datos auxiliares");
            return cursor.getString(0);
        }
    }

    private static DatosCaja leerDatosCaja(JSONObject metadatos) throws JSONException {
        if (metadatos.getInt("version") != 1) {
            throw new JSONException("La versión de datos auxiliares no es compatible");
        }
        JSONObject json = metadatos.getJSONObject("datosCaja");
        return new DatosCaja(json.getString("nombre"), json.getString("rtn"),
                json.getString("ubicacion"), json.getString("telefono"));
    }

    private static Map<String, String> leerHashesPin(JSONObject metadatos) throws JSONException {
        JSONObject json = metadatos.getJSONObject("hashesPin");
        Map<String, String> hashes = new HashMap<>();
        java.util.Iterator<String> claves = json.keys();
        while (claves.hasNext()) {
            String id = claves.next();
            hashes.put(id, json.getString(id));
        }
        if (hashes.isEmpty()) throw new JSONException("La copia no contiene credenciales de acceso");
        return hashes;
    }

    private static void copiarCifrada(
            SupportSQLiteDatabase origen, File destino, byte[] claveLocal
    ) throws IOException {
        String alias = "sirca_restaurada";
        String rutaSql = destino.getAbsolutePath().replace("'", "''");
        String claveSql = "x'" + hexadecimal(claveLocal) + "'";
        boolean adjunta = false;
        try {
            origen.execSQL("ATTACH DATABASE '" + rutaSql + "' AS " + alias
                    + " KEY \"" + claveSql + "\"");
            adjunta = true;
            try (android.database.Cursor cursor = origen.query(
                    "SELECT sqlcipher_export('" + alias + "')"
            )) {
                if (!cursor.moveToFirst()) throw new IOException("No se pudo preparar la base restaurada");
            }
            origen.execSQL("DETACH DATABASE " + alias);
            adjunta = false;
        } catch (RuntimeException exception) {
            throw new IOException("No se pudo cifrar la base para este dispositivo", exception);
        } finally {
            if (adjunta) {
                try { origen.execSQL("DETACH DATABASE " + alias); }
                catch (RuntimeException ignored) { }
            }
        }
    }

    private static File reemplazarBaseAtomico(Context context, File preparada) throws IOException {
        AppDatabase.recuperarRestauracionPendiente(context);
        File actual = context.getDatabasePath("sirca.db");
        File anterior = new File(actual.getPath() + ".restauracion-anterior");
        eliminarArchivoYDiarios(anterior);
        eliminarDiarios(actual);
        boolean habiaAnterior = actual.exists();
        if (habiaAnterior && !actual.renameTo(anterior)) {
            throw new IOException("No se pudo guardar la base actual antes de restaurar");
        }
        if (!preparada.renameTo(actual)) {
            if (habiaAnterior) anterior.renameTo(actual);
            throw new IOException("No se pudo instalar la base restaurada");
        }
        return habiaAnterior ? anterior : null;
    }

    private static void restaurarBaseAnterior(Context context, File anterior) throws IOException {
        if (anterior == null) return;
        File actual = context.getDatabasePath("sirca.db");
        eliminarArchivoYDiarios(actual);
        if (!anterior.renameTo(actual)) {
            throw new IOException("No se pudo volver a la base anterior tras el error");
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
        eliminarDiarios(archivo);
    }

    private static void eliminarDiarios(File archivo) {
        if (archivo == null) return;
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
