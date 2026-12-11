package com.larrysuarez.sirca.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import net.zetetic.database.sqlcipher.SupportOpenHelperFactory;

import com.larrysuarez.sirca.data.security.ClaveSqlCipherCifrada;

import java.util.Arrays;

/** Base de datos local cifrada que aloja perfiles sin credenciales PIN. */
@Database(entities = {SocioEntity.class}, version = 1, exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NOMBRE_BASE_DATOS = "sirca.db";

    private static volatile AppDatabase instancia;
    private static byte[] claveEnMemoria;
    private static boolean bibliotecaCargada;

    /** Da acceso tipado a las consultas de socios. */
    public abstract SocioDao socioDao();

    /** Devuelve la instancia cifrada compartida por el proceso. */
    public static AppDatabase obtener(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("El contexto no puede ser null");
        }

        AppDatabase actual = instancia;
        if (actual != null) {
            return actual;
        }

        synchronized (AppDatabase.class) {
            if (instancia == null) {
                cargarBibliotecaCifrada();
                Context contextoAplicacion = context.getApplicationContext();
                claveEnMemoria = ClaveSqlCipherCifrada.obtener(contextoAplicacion);
                SupportOpenHelperFactory factory = new SupportOpenHelperFactory(claveEnMemoria);
                instancia = Room.databaseBuilder(
                        contextoAplicacion,
                        AppDatabase.class,
                        NOMBRE_BASE_DATOS
                ).openHelperFactory(factory).build();
            }
            return instancia;
        }
    }

    /** Cierra la base y limpia la clave de la fábrica antes de descartar la instancia. */
    public static void cerrar() {
        synchronized (AppDatabase.class) {
            if (instancia != null) {
                instancia.close();
                instancia = null;
            }
            if (claveEnMemoria != null) {
                Arrays.fill(claveEnMemoria, (byte) 0);
                claveEnMemoria = null;
            }
        }
    }

    /** SQLCipher no se omite nunca: si no carga, la base cifrada no se abre. */
    private static void cargarBibliotecaCifrada() {
        if (!bibliotecaCargada) {
            System.loadLibrary("sqlcipher");
            bibliotecaCargada = true;
        }
    }
}
