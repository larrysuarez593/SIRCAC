package com.larrysuarez.sirca.data.local.backup;

import com.larrysuarez.sirca.data.local.AppDatabase;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.larrysuarez.sirca.acceso.seguridad.ClaveSqlCipherCifrada;
import com.larrysuarez.sirca.caja.datos.locales.DatosCajaManager;
import com.larrysuarez.sirca.acceso.seguridad.RepositorioCredencialesPinCifrado;
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Gestiona la exportación e importación cifrada de copias de seguridad de la caja rural. */
public final class RespaldoDatosManager {

    private static final byte[] FIRMA = "SIRCA_BACKUP".getBytes(StandardCharsets.UTF_8);
    private static final int VERSION = 2;
    private static final int LONGITUD_SALT = 32;
    private static final int ITERACIONES_PBKDF2 = 600_000;
    private static final int LONGITUD_CLAVE_SQLCIPHER = 32;
    private static final int LONGITUD_CLAVE_HMAC = 32;
    private static final int LONGITUD_MINIMA_CONTRASENA = 12;
    private static final long TAMANO_MAXIMO_PAQUETE_BYTES = 100L * 1024L * 1024L;
    private static final long TAMANO_MINIMO_PAQUETE_BYTES = FIRMA.length + 8L + LONGITUD_SALT + LONGITUD_CLAVE_HMAC;

    private RespaldoDatosManager() {
    }

    private static int longitudSqlCipherYHmac() {
        return LONGITUD_CLAVE_SQLCIPHER + LONGITUD_CLAVE_HMAC;
    }

    public static void exportar(
            Context context,
            AppDatabase db,
            Uri destino,
            char[] contrasena,
            String jsonMetadatos
    ) throws IOException {
        validarParametrosExportar(context, db, destino, contrasena, jsonMetadatos);
        Context app = context.getApplicationContext();
        File paqueteTemporal = null;
        byte[] material = null;
        byte[] claveSqlCipher = null;
        byte[] claveHmac = null;
        byte[] salt = new byte[LONGITUD_SALT];
        try {
            new SecureRandom().nextBytes(salt);
            material = derivarClaves(contrasena, salt);
            claveSqlCipher = Arrays.copyOfRange(material, 0, LONGITUD_CLAVE_SQLCIPHER);
            claveHmac = Arrays.copyOfRange(material, LONGITUD_CLAVE_SQLCIPHER, longitudSqlCipherYHmac());

            paqueteTemporal = File.createTempFile("sirca-backup-", ".tmp", app.getCacheDir());
            generarPaqueteCifrado(app, db, paqueteTemporal, salt, claveSqlCipher, claveHmac, jsonMetadatos);
            transferirPaquete(app.getContentResolver(), paqueteTemporal, destino);
        } catch (GeneralSecurityException exception) {
            throw new IOException("No se pudo cifrar la copia de seguridad", exception);
        } finally {
            limpiar(contrasena);
            limpiar(material);
            limpiar(claveSqlCipher);
            limpiar(claveHmac);
            limpiar(salt);
            if (paqueteTemporal != null) paqueteTemporal.delete();
        }
    }

    private static void validarParametrosExportar(
            Context context,
            AppDatabase db,
            Uri destino,
            char[] contrasena,
            String jsonMetadatos
    ) {
        if (context == null || db == null || destino == null || contrasena == null || jsonMetadatos == null) {
            limpiar(contrasena);
            throw new IllegalArgumentException("Faltan datos para crear la copia de seguridad");
        }
        if (contrasena.length < LONGITUD_MINIMA_CONTRASENA) {
            limpiar(contrasena);
            throw new IllegalArgumentException("La contraseña debe tener al menos " + LONGITUD_MINIMA_CONTRASENA + " caracteres");
        }
    }

    private static byte[] derivarClaves(char[] contrasena, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec espec = new PBEKeySpec(contrasena, salt, ITERACIONES_PBKDF2, longitudSqlCipherYHmac() * 8);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(espec).getEncoded();
        } finally {
            espec.clearPassword();
        }
    }

    private static void generarPaqueteCifrado(
            Context context,
            AppDatabase db,
            File paqueteTemporal,
            byte[] salt,
            byte[] claveSqlCipher,
            byte[] claveHmac,
            String jsonMetadatos
    ) throws IOException, GeneralSecurityException {
        File baseTemp = File.createTempFile("sirca-db-", ".tmp", context.getCacheDir());
        try {
            copiarBaseCifradaConClave(db, baseTemp, claveSqlCipher, jsonMetadatos);
            escribirPaquete(paqueteTemporal, baseTemp, salt, claveHmac);
        } finally {
            eliminarArchivoYDiarios(baseTemp);
        }
    }

    private static void copiarBaseCifradaConClave(
            AppDatabase db, File destino, byte[] clave, String jsonMetadatos
    ) throws IOException {
        String alias = "backup_" + UUID.randomUUID().toString().replace("-", "");
        SupportSQLiteDatabase origen = db.getOpenHelper().getWritableDatabase();
        boolean adjunta = false;
        try {
            String hexClave = bytesAHex(clave);
            String rutaSegura = destino.getAbsolutePath().replace("'", "''");
            validarAliasYHexClave(alias, hexClave);
            origen.execSQL("ATTACH DATABASE '" + rutaSegura + "' AS " + alias + " KEY X'" + hexClave + "'");
            adjunta = true;
            try (android.database.Cursor cursor = origen.query("SELECT sqlcipher_export('" + alias + "')")) {
                if (!cursor.moveToFirst()) throw new IOException("No se pudo preparar la base exportada");
            }
            origen.execSQL("PRAGMA " + alias + ".user_version = " + origen.getVersion());
            origen.execSQL("CREATE TABLE " + alias + ".sirca_backup_metadata "
                    + "(id INTEGER PRIMARY KEY NOT NULL, json TEXT NOT NULL)");
            origen.execSQL("INSERT INTO " + alias + ".sirca_backup_metadata (id, json) VALUES (1, ?)",
                    new Object[] {jsonMetadatos});
            origen.execSQL("DETACH DATABASE " + alias);
            adjunta = false;
            if (!destino.isFile() || destino.length() == 0) {
                throw new IOException("La copia temporal de la base de datos quedó vacía");
            }
        } catch (RuntimeException exception) {
            throw new IOException("SQLCipher no pudo crear la copia de la base de datos", exception);
        } finally {
            if (adjunta) {
                try {
                    origen.execSQL("DETACH DATABASE " + alias);
                } catch (RuntimeException ignored) {
                    // La base principal seguirá activa; la conexión se cerrará con Room si hace falta.
                }
            }
        }
    }

    private static void escribirPaquete(
            File destino,
            File archivoBaseDatos,
            byte[] salt,
            byte[] claveHmac
    ) throws IOException, GeneralSecurityException {
        try (OutputStream raw = new FileOutputStream(destino);
             BufferedOutputStream salida = new BufferedOutputStream(raw)) {
            salida.write(FIRMA);
            escribirEntero(salida, VERSION);
            escribirEntero(salida, salt.length);
            salida.write(salt);

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(claveHmac, "HmacSHA256"));
            mac.update(FIRMA);
            byte[] versionBytes = enteroABytes(VERSION);
            mac.update(versionBytes);
            byte[] saltLenBytes = enteroABytes(salt.length);
            mac.update(saltLenBytes);
            mac.update(salt);

            escribirFlujoConMac(archivoBaseDatos, salida, mac);
            salida.write(mac.doFinal());
            salida.flush();
        }
    }

    private static void escribirFlujoConMac(File origen, OutputStream salida, Mac mac) throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(origen))) {
            byte[] bloque = new byte[32 * 1024];
            int leidos;
            while ((leidos = in.read(bloque)) != -1) {
                salida.write(bloque, 0, leidos);
                mac.update(bloque, 0, leidos);
            }
            limpiar(bloque);
        }
    }

    public static void importar(Context context, Uri origen, char[] contrasena) throws IOException {
        validarParametrosImportar(context, origen, contrasena);
        Context app = context.getApplicationContext();
        ContextoImportacion ctx = new ContextoImportacion(app, origen, contrasena);
        try {
            ctx.ejecutar();
        } catch (GeneralSecurityException exception) {
            throw new IOException("No se pudo validar la contraseña de la copia", exception);
        } catch (JSONException exception) {
            throw new IOException("La copia no contiene datos institucionales válidos", exception);
        } catch (RuntimeException exception) {
            throw new IOException("La copia está dañada o no corresponde a esta versión", exception);
        } finally {
            ctx.limpiarRecursos();
        }
    }

    private static void validarParametrosImportar(Context context, Uri origen, char[] contrasena) {
        if (context == null || origen == null || contrasena == null) {
            limpiar(contrasena);
            throw new IllegalArgumentException("Faltan datos para restaurar la copia");
        }
        if (contrasena.length < LONGITUD_MINIMA_CONTRASENA) {
            limpiar(contrasena);
            throw new IllegalArgumentException("La contraseña de la copia no es válida");
        }
    }

    private static final class ContextoImportacion {
        private final Context app;
        private final Uri origen;
        private final char[] contrasena;
        private File paquete;
        private File archivoImportado;
        private File archivoPreparado;
        private AppDatabase temporal;
        private byte[] material;
        private byte[] claveSqlCipher;
        private byte[] claveHmac;

        ContextoImportacion(Context app, Uri origen, char[] contrasena) {
            this.app = app;
            this.origen = origen;
            this.contrasena = contrasena;
        }

        void ejecutar() throws IOException, GeneralSecurityException, JSONException {
            String nombreTemporal = "sirca-import-" + UUID.randomUUID() + ".db";
            paquete = File.createTempFile("sirca-paquete-", ".tmp", app.getCacheDir());
            copiarPaquete(app.getContentResolver(), origen, paquete);
            byte[] salt = validarPaquete(paquete);
            material = derivarClaves(contrasena, salt);
            limpiar(salt);
            claveSqlCipher = Arrays.copyOfRange(material, 0, LONGITUD_CLAVE_SQLCIPHER);
            claveHmac = Arrays.copyOfRange(material, LONGITUD_CLAVE_SQLCIPHER, longitudSqlCipherYHmac());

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
            byte[] claveLocal = ClaveSqlCipherCifrada.obtener(app);
            archivoPreparado = app.getDatabasePath("sirca-restaurada-" + UUID.randomUUID() + ".db");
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
        }

        void limpiarRecursos() {
            if (temporal != null) temporal.close();
            limpiar(contrasena);
            limpiar(material);
            limpiar(claveSqlCipher);
            limpiar(claveHmac);
            if (paquete != null) paquete.delete();
            eliminarArchivoYDiarios(archivoImportado);
            eliminarArchivoYDiarios(archivoPreparado);
        }
    }

    private static void copiarPaquete(ContentResolver resolver, Uri origen, File destino)
            throws IOException {
        try (InputStream in = resolver.openInputStream(origen);
             OutputStream out = new FileOutputStream(destino)) {
            if (in == null) throw new IOException("No se pudo abrir el archivo de origen");
            byte[] buffer = new byte[32 * 1024];
            long total = 0L;
            int leidos;
            try {
                while ((leidos = in.read(buffer)) != -1) {
                    total += leidos;
                    if (total > TAMANO_MAXIMO_PAQUETE_BYTES) {
                        throw new IOException("El archivo de respaldo excede el tamaño máximo permitido (100 MB)");
                    }
                    out.write(buffer, 0, leidos);
                }
            } finally {
                limpiar(buffer);
            }
        }
    }

    private static byte[] validarPaquete(File paquete) throws IOException {
        if (paquete.length() < TAMANO_MINIMO_PAQUETE_BYTES) {
            throw new IOException("El archivo de respaldo está incompleto o corrupto");
        }
        try (DataInputStream entrada = new DataInputStream(
                new BufferedInputStream(new FileInputStream(paquete)))) {
            byte[] firmaLeida = new byte[FIRMA.length];
            entrada.readFully(firmaLeida);
            if (!MessageDigest.isEqual(firmaLeida, FIRMA)) {
                throw new IOException("El archivo no es una copia de seguridad válida de SIRCAC");
            }
            int versionLeida = entrada.readInt();
            if (versionLeida != VERSION) {
                throw new IOException("La versión de la copia no es compatible");
            }
            int saltLen = entrada.readInt();
            if (saltLen != LONGITUD_SALT) {
                throw new IOException("La copia está dañada");
            }
            byte[] salt = new byte[LONGITUD_SALT];
            entrada.readFully(salt);
            return salt;
        }
    }

    private static void extraerBase(File paquete, File destino, byte[] claveHmac)
            throws IOException {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(claveHmac, "HmacSHA256"));
            try (RandomAccessFile entrada = new RandomAccessFile(paquete, "r")) {
                long contenido = calcularContenido(entrada);
                validarMacPaquete(entrada, mac, contenido);
                escribirBaseExtraida(entrada, destino, contenido);
            }
        } catch (GeneralSecurityException exception) {
            throw new IOException("No se pudo verificar el HMAC de la copia", exception);
        }
    }

    private static long calcularContenido(RandomAccessFile entrada) throws IOException {
        return entrada.length() - LONGITUD_CLAVE_HMAC;
    }

    private static void validarMacPaquete(RandomAccessFile entrada, Mac mac, long contenido)
            throws IOException, GeneralSecurityException {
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
        limpiar(bloque);
        limpiar(etiquetaGuardada);
    }

    private static void escribirBaseExtraida(RandomAccessFile entrada, File destino, long contenido)
            throws IOException {
        entrada.seek(FIRMA.length + 8L + LONGITUD_SALT);
        long restante = contenido - entrada.getFilePointer();
        try (OutputStream salida = new BufferedOutputStream(new FileOutputStream(destino))) {
            byte[] bloque = new byte[32 * 1024];
            while (restante > 0) {
                int leidos = entrada.read(bloque, 0, (int) Math.min(bloque.length, restante));
                if (leidos < 0) throw new IOException("La base de la copia está truncada");
                salida.write(bloque, 0, leidos);
                restante -= leidos;
            }
            limpiar(bloque);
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
            if (!cursor.moveToFirst()) {
                throw new IOException("La copia no contiene metadatos institucionales");
            }
            return cursor.getString(0);
        }
    }

    private static DatosCaja leerDatosCaja(JSONObject metadatos) throws JSONException {
        JSONObject datos = metadatos.getJSONObject("datosCaja");
        return new DatosCaja(
                datos.getString("nombre"),
                datos.getString("rtn"),
                datos.getString("ubicacion"),
                datos.getString("telefono")
        );
    }

    private static Map<String, String> leerHashesPin(JSONObject metadatos) throws JSONException {
        JSONObject hashes = metadatos.getJSONObject("hashesPin");
        Map<String, String> mapa = new HashMap<>();
        Iterator<String> claves = hashes.keys();
        while (claves.hasNext()) {
            String socioId = claves.next();
            mapa.put(socioId, hashes.getString(socioId));
        }
        return mapa;
    }

    private static void copiarCifrada(SupportSQLiteDatabase origen, File destino, byte[] clave)
            throws IOException {
        String alias = "restaurar_" + UUID.randomUUID().toString().replace("-", "");
        boolean adjunta = false;
        try {
            String hexClave = bytesAHex(clave);
            String rutaSegura = destino.getAbsolutePath().replace("'", "''");
            validarAliasYHexClave(alias, hexClave);
            origen.execSQL("ATTACH DATABASE '" + rutaSegura + "' AS " + alias + " KEY X'" + hexClave + "'");
            adjunta = true;
            try (android.database.Cursor cursor = origen.query(
                    "SELECT sqlcipher_export('" + alias + "')"
            )) {
                if (!cursor.moveToFirst()) throw new IOException("No se pudo preparar la base restaurada");
            }
            origen.execSQL("PRAGMA " + alias + ".user_version = " + origen.getVersion());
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
            throw new IOException("No se pudo respaldar la base actual antes de restaurar");
        }
        if (!preparada.renameTo(actual)) {
            if (habiaAnterior) actual.renameTo(anterior);
            throw new IOException("No se pudo activar la base restaurada");
        }
        eliminarDiarios(actual);
        return habiaAnterior ? anterior : null;
    }

    private static void restaurarBaseAnterior(Context context, File anterior) {
        if (anterior == null || !anterior.exists()) return;
        File actual = context.getDatabasePath("sirca.db");
        eliminarArchivoYDiarios(actual);
        anterior.renameTo(actual);
    }

    private static void eliminarDiarios(File baseDatos) {
        new File(baseDatos.getPath() + "-shm").delete();
        new File(baseDatos.getPath() + "-wal").delete();
        new File(baseDatos.getPath() + "-journal").delete();
    }

    static void eliminarArchivoYDiarios(File archivo) {
        if (archivo == null) return;
        archivo.delete();
        eliminarDiarios(archivo);
    }

    private static void transferirPaquete(ContentResolver resolver, File origen, Uri destino)
            throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(origen));
             OutputStream out = resolver.openOutputStream(destino, "w")) {
            if (out == null) throw new IOException("No se pudo abrir el destino de la copia");
            byte[] buffer = new byte[32 * 1024];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) {
                out.write(buffer, 0, leidos);
            }
            limpiar(buffer);
        }
    }

    private static void escribirEntero(OutputStream salida, int valor) throws IOException {
        salida.write(valor >>> 24);
        salida.write(valor >>> 16);
        salida.write(valor >>> 8);
        salida.write(valor);
    }

    private static byte[] enteroABytes(int valor) {
        return new byte[] {
                (byte) (valor >>> 24),
                (byte) (valor >>> 16),
                (byte) (valor >>> 8),
                (byte) valor
        };
    }

    private static String bytesAHex(byte[] bytes) {
        char[] hex = "0123456789abcdef".toCharArray();
        char[] salida = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            salida[i * 2] = hex[v >>> 4];
            salida[i * 2 + 1] = hex[v & 0x0F];
        }
        return new String(salida);
    }

    private static void validarAliasYHexClave(String alias, String hexClave) {
        if (alias == null || !alias.matches("^[a-zA-Z_][a-zA-Z0-9_]{0,63}$")) {
            throw new IllegalArgumentException("Alias de base de datos inválido");
        }
        if (hexClave == null || !hexClave.matches("^[0-9a-f]{64}$")) {
            throw new IllegalArgumentException("Clave de cifrado inválida");
        }
    }

    private static void limpiar(char[] datos) {
        if (datos != null) Arrays.fill(datos, '\0');
    }

    private static void limpiar(byte[] datos) {
        if (datos != null) Arrays.fill(datos, (byte) 0);
    }
}
