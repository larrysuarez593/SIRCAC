package com.larrysuarez.sirca.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import net.zetetic.database.sqlcipher.SupportOpenHelperFactory;

import com.larrysuarez.sirca.data.security.ClaveSqlCipherCifrada;

import java.util.Arrays;

/** Base cifrada para socios, préstamos, aprobaciones y movimientos; los PIN van aparte. */
@Database(
        entities = {SocioEntity.class, PrestamoEntity.class, VotoAprobacionEntity.class,
                MovimientoCajaEntity.class},
        version = 4,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NOMBRE_BASE_DATOS = "sirca.db";

    private static volatile AppDatabase instancia;
    private static byte[] claveEnMemoria;
    private static boolean bibliotecaCargada;

    /** Da acceso tipado a las consultas de socios. */
    public abstract SocioDao socioDao();

    /** Da acceso tipado a las consultas de préstamos y votos. */
    public abstract PrestamoDao prestamoDao();

    /** Añade préstamos sin alterar los perfiles existentes en la base de versión 1. */
    private static final Migration MIGRACION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `prestamos` ("
                    + "`id` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "`nombreCaja` TEXT NOT NULL COLLATE NOCASE, "
                    + "`montoSolicitado` TEXT NOT NULL, `montoBase` TEXT NOT NULL, "
                    + "`plazoMeses` INTEGER NOT NULL, `fechaSolicitud` INTEGER NOT NULL, "
                    + "`estado` TEXT NOT NULL, `saldoPendiente` TEXT NOT NULL, "
                    + "`proximoVencimiento` INTEGER NOT NULL, `moraPendiente` TEXT NOT NULL, "
                    + "`interesPendiente` TEXT NOT NULL, `actualizado_en` INTEGER NOT NULL, "
                    + "`eliminado` INTEGER NOT NULL, `estado_sync` TEXT NOT NULL, "
                    + "PRIMARY KEY(`id`), FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_prestamos_socioId` ON `prestamos` (`socioId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_prestamos_nombreCaja` ON `prestamos` (`nombreCaja`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_prestamos_estado` ON `prestamos` (`estado`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `aprobaciones_prestamo` ("
                    + "`prestamoId` TEXT NOT NULL, `miembroId` TEXT NOT NULL, "
                    + "`cargo` TEXT NOT NULL, `montoPropuesto` TEXT NOT NULL, "
                    + "PRIMARY KEY(`prestamoId`, `miembroId`), "
                    + "FOREIGN KEY(`prestamoId`) REFERENCES `prestamos`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE, "
                    + "FOREIGN KEY(`miembroId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_aprobaciones_prestamo_miembroId` "
                    + "ON `aprobaciones_prestamo` (`miembroId`)");
        }
    };

    /** Añade el libro de egresos para desembolsos conservando las filas existentes. */
    private static final Migration MIGRACION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `movimientos_caja` ("
                    + "`id` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "`nombreCaja` TEXT NOT NULL COLLATE NOCASE, `monto` TEXT NOT NULL, "
                    + "`tipo` TEXT NOT NULL, `referenciaId` TEXT NOT NULL, "
                    + "`registradoPor` TEXT NOT NULL, `fecha` INTEGER NOT NULL, "
                    + "`actualizado_en` INTEGER NOT NULL, `eliminado` INTEGER NOT NULL, "
                    + "`estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`), "
                    + "FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`referenciaId`) REFERENCES `prestamos`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_caja_socioId` "
                    + "ON `movimientos_caja` (`socioId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_caja_nombreCaja` "
                    + "ON `movimientos_caja` (`nombreCaja`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_movimientos_caja_referenciaId` "
                    + "ON `movimientos_caja` (`referenciaId`)");
        }
    };

    /** Asocia cada movimiento con su préstamo y conserva el ID de referencia propio. */
    private static final Migration MIGRACION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `movimientos_caja` ADD COLUMN `prestamoId` TEXT "
                    + "REFERENCES `prestamos`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT");
            db.execSQL("UPDATE `movimientos_caja` SET `prestamoId` = `referenciaId` "
                    + "WHERE `tipo` = 'DESEMBOLSO'");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_caja_prestamoId` "
                    + "ON `movimientos_caja` (`prestamoId`)");
        }
    };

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
                ).openHelperFactory(factory)
                        .addMigrations(MIGRACION_1_2)
                        .addMigrations(MIGRACION_2_3)
                        .addMigrations(MIGRACION_3_4)
                        .build();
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
