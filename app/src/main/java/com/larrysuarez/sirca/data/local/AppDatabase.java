package com.larrysuarez.sirca.data.local;

import com.larrysuarez.sirca.actividades.datos.locales.ActividadCajaDao;
import com.larrysuarez.sirca.actividades.datos.locales.ActividadCajaEntity;
import com.larrysuarez.sirca.actividades.datos.locales.CargoActividadDao;
import com.larrysuarez.sirca.actividades.datos.locales.CargoActividadEntity;
import com.larrysuarez.sirca.actividades.datos.locales.GastoActividadDao;
import com.larrysuarez.sirca.actividades.datos.locales.GastoActividadEntity;
import com.larrysuarez.sirca.actividades.datos.locales.PagoActividadDao;
import com.larrysuarez.sirca.actividades.datos.locales.PagoActividadEntity;
import com.larrysuarez.sirca.actividades.datos.locales.RepartoActividadDao;
import com.larrysuarez.sirca.actividades.datos.locales.RepartoActividadEntity;
import com.larrysuarez.sirca.aportes.datos.locales.AporteDao;
import com.larrysuarez.sirca.aportes.datos.locales.AporteEntity;
import com.larrysuarez.sirca.data.local.arqueos.ArqueoCajaDao;
import com.larrysuarez.sirca.data.local.arqueos.ArqueoCajaEntity;
import com.larrysuarez.sirca.data.local.custodia.AperturaCustodiaDao;
import com.larrysuarez.sirca.data.local.custodia.AperturaCustodiaEntity;
import com.larrysuarez.sirca.data.local.custodia.TransferenciaEfectivoDao;
import com.larrysuarez.sirca.data.local.custodia.TransferenciaEfectivoEntity;
import com.larrysuarez.sirca.actividades.datos.locales.ConfiguracionRotacionDao;
import com.larrysuarez.sirca.actividades.datos.locales.ConfiguracionRotacionEntity;
import com.larrysuarez.sirca.actividades.datos.locales.GrupoTurnoDao;
import com.larrysuarez.sirca.actividades.datos.locales.GrupoTurnoEntity;
import com.larrysuarez.sirca.actividades.datos.locales.IntegranteGrupoDao;
import com.larrysuarez.sirca.actividades.datos.locales.IntegranteGrupoEntity;
import com.larrysuarez.sirca.data.local.movimientos.MovimientoCajaDao;
import com.larrysuarez.sirca.data.local.movimientos.MovimientoCajaEntity;
import com.larrysuarez.sirca.prestamos.datos.locales.PrestamoDao;
import com.larrysuarez.sirca.prestamos.datos.locales.PrestamoEntity;
import com.larrysuarez.sirca.prestamos.datos.locales.VotoAprobacionEntity;
import com.larrysuarez.sirca.socios.datos.locales.SocioDao;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import android.content.Context;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import net.zetetic.database.sqlcipher.SupportOpenHelperFactory;

import com.larrysuarez.sirca.sincronizacion.datos.locales.CambioPendienteDao;
import com.larrysuarez.sirca.sincronizacion.datos.locales.CambioPendienteEntity;
import com.larrysuarez.sirca.acceso.seguridad.ClaveSqlCipherCifrada;

import java.io.File;
import java.util.Arrays;

/** Base cifrada para socios, préstamos, aprobaciones y movimientos; los PINES van aparte. */
@Database(
        entities = {SocioEntity.class, PrestamoEntity.class, VotoAprobacionEntity.class,
                MovimientoCajaEntity.class, TransferenciaEfectivoEntity.class, AperturaCustodiaEntity.class,
                ArqueoCajaEntity.class, AporteEntity.class, ActividadCajaEntity.class,
                CargoActividadEntity.class, PagoActividadEntity.class, GastoActividadEntity.class,
                GrupoTurnoEntity.class, IntegranteGrupoEntity.class, ConfiguracionRotacionEntity.class,
                RepartoActividadEntity.class, CambioPendienteEntity.class},
        version = 15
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

    /** Da acceso tipado a la bandeja de salida de sincronización. */
    public abstract CambioPendienteDao cambioPendienteDao();

    /** Da acceso al historial de ingresos y egresos de caja. */
    public abstract MovimientoCajaDao movimientoCajaDao();

    public abstract TransferenciaEfectivoDao transferenciaEfectivoDao();

    public abstract AperturaCustodiaDao aperturaCustodiaDao();

    public abstract ArqueoCajaDao arqueoCajaDao();

    public abstract AporteDao aporteDao();

    public abstract ActividadCajaDao actividadCajaDao();
    public abstract CargoActividadDao cargoActividadDao();
    public abstract PagoActividadDao pagoActividadDao();
    public abstract GastoActividadDao gastoActividadDao();
    public abstract GrupoTurnoDao grupoTurnoDao();
    public abstract IntegranteGrupoDao integranteGrupoDao();
    public abstract ConfiguracionRotacionDao configuracionRotacionDao();
    public abstract RepartoActividadDao repartoActividadDao();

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
                    + "`prestamoId` TEXT, "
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
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_caja_prestamoId` "
                    + "ON `movimientos_caja` (`prestamoId`)");
        }
    };

    /** Asocia cada movimiento con su préstamo y conserva el ID de referencia propio. */
    private static final Migration MIGRACION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            String prestamoIdExistente = tieneColumna(db)
                    ? "COALESCE(`prestamoId`, CASE WHEN `tipo` = 'DESEMBOLSO' "
                    + "THEN `referenciaId` ELSE NULL END)"
                    : "CASE WHEN `tipo` = 'DESEMBOLSO' THEN `referenciaId` ELSE NULL END";
            db.execSQL("CREATE TABLE `movimientos_caja_nueva` ("
                    + "`id` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "`nombreCaja` TEXT NOT NULL COLLATE NOCASE, `monto` TEXT NOT NULL, "
                    + "`tipo` TEXT NOT NULL, `referenciaId` TEXT NOT NULL, `prestamoId` TEXT, "
                    + "`registradoPor` TEXT NOT NULL, `fecha` INTEGER NOT NULL, "
                    + "`actualizado_en` INTEGER NOT NULL, `eliminado` INTEGER NOT NULL, "
                    + "`estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`), "
                    + "FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`prestamoId`) REFERENCES `prestamos`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("INSERT INTO `movimientos_caja_nueva` (`id`, `socioId`, `nombreCaja`, "
                    + "`monto`, `tipo`, `referenciaId`, `prestamoId`, `registradoPor`, `fecha`, "
                    + "`actualizado_en`, `eliminado`, `estado_sync`) "
                    + "SELECT `id`, `socioId`, `nombreCaja`, `monto`, `tipo`, `referenciaId`, "
                    + prestamoIdExistente + ", "
                    + "`registradoPor`, `fecha`, `actualizado_en`, `eliminado`, `estado_sync` "
                    + "FROM `movimientos_caja`");
            db.execSQL("DROP TABLE `movimientos_caja`");
            db.execSQL("ALTER TABLE `movimientos_caja_nueva` RENAME TO `movimientos_caja`");
            db.execSQL("CREATE INDEX `index_movimientos_caja_socioId` "
                    + "ON `movimientos_caja` (`socioId`)");
            db.execSQL("CREATE INDEX `index_movimientos_caja_nombreCaja` "
                    + "ON `movimientos_caja` (`nombreCaja`)");
            db.execSQL("CREATE INDEX `index_movimientos_caja_prestamoId` "
                    + "ON `movimientos_caja` (`prestamoId`)");
            db.execSQL("CREATE UNIQUE INDEX `index_movimientos_caja_referenciaId` "
                    + "ON `movimientos_caja` (`referenciaId`)");
        }
    };

    private static final Migration MIGRACION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `transferencias_efectivo` ("
                    + "`id` TEXT NOT NULL, `nombreCaja` TEXT NOT NULL COLLATE NOCASE, "
                    + "`remitenteId` TEXT NOT NULL, `destinatarioId` TEXT NOT NULL, "
                    + "`monto` TEXT NOT NULL, `estado` TEXT NOT NULL, "
                    + "`creadaEnMillis` INTEGER NOT NULL, `resueltaEnMillis` INTEGER NOT NULL, "
                    + "`resueltaPor` TEXT, PRIMARY KEY(`id`), "
                    + "FOREIGN KEY(`remitenteId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`destinatarioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transferencias_efectivo_nombreCaja` "
                    + "ON `transferencias_efectivo` (`nombreCaja`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transferencias_efectivo_remitenteId` "
                    + "ON `transferencias_efectivo` (`remitenteId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transferencias_efectivo_destinatarioId` "
                    + "ON `transferencias_efectivo` (`destinatarioId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transferencias_efectivo_estado` "
                    + "ON `transferencias_efectivo` (`estado`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `aperturas_custodia` ("
                    + "`id` TEXT NOT NULL, `nombreCaja` TEXT NOT NULL COLLATE NOCASE, "
                    + "`socioId` TEXT NOT NULL, `monto` TEXT NOT NULL, `fechaMillis` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`id`), FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_aperturas_custodia_nombreCaja_socioId` "
                    + "ON `aperturas_custodia` (`nombreCaja`, `socioId`)");
        }
    };

    private static final Migration MIGRACION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `arqueos_caja` ("
                    + "`id` TEXT NOT NULL, `nombreCaja` TEXT NOT NULL COLLATE NOCASE, "
                    + "`realizadoPor` TEXT NOT NULL, `saldoEsperado` TEXT NOT NULL, "
                    + "`efectivoContado` TEXT NOT NULL, `diferencia` TEXT NOT NULL, "
                    + "`observaciones` TEXT NOT NULL, `fechaMillis` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`id`), FOREIGN KEY(`realizadoPor`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_arqueos_caja_nombreCaja` "
                    + "ON `arqueos_caja` (`nombreCaja`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_arqueos_caja_realizadoPor` "
                    + "ON `arqueos_caja` (`realizadoPor`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_arqueos_caja_fechaMillis` "
                    + "ON `arqueos_caja` (`fechaMillis`)");
        }
    };

    private static final Migration MIGRACION_6_7 = new Migration(6, 7) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `aportes` ("
                    + "`id` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "`nombreCaja` TEXT NOT NULL COLLATE NOCASE, `monto` TEXT NOT NULL, "
                    + "`tipo` TEXT NOT NULL, `observaciones` TEXT NOT NULL, "
                    + "`registradoPor` TEXT NOT NULL, `fecha` INTEGER NOT NULL, "
                    + "`actualizado_en` INTEGER NOT NULL, `eliminado` INTEGER NOT NULL, "
                    + "`estado_sync` TEXT NOT NULL, PRIMARY KEY(`id`), "
                    + "FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`registradoPor`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_aportes_socioId` ON `aportes` (`socioId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_aportes_nombreCaja` ON `aportes` (`nombreCaja`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_aportes_fecha` ON `aportes` (`fecha`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_aportes_registradoPor` ON `aportes` (`registradoPor`)");
        }
    };

    /** Añade el registro independiente de actividades de recaudación. */
    private static final Migration MIGRACION_7_8 = new Migration(7, 8) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `actividades_caja` ("
                    + "`id` TEXT NOT NULL, `nombreCaja` TEXT NOT NULL COLLATE NOCASE, "
                    + "`nombre` TEXT NOT NULL, `tipo` TEXT NOT NULL, "
                    + "`descripcion` TEXT NOT NULL, `fechaMillis` INTEGER NOT NULL, "
                    + "`grupoResponsable` TEXT NOT NULL, `asignacionGrupo` TEXT NOT NULL, "
                    + "`estado` TEXT NOT NULL, `creadoPor` TEXT NOT NULL, "
                    + "`creadoEnMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_actividades_caja_nombreCaja` "
                    + "ON `actividades_caja` (`nombreCaja`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_actividades_caja_fechaMillis` "
                    + "ON `actividades_caja` (`fechaMillis`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_actividades_caja_estado` "
                    + "ON `actividades_caja` (`estado`)");
        }
    };

    /** Añade cargos y pagos de actividades con socios vinculados y pagos parciales. */
    private static final Migration MIGRACION_8_9 = new Migration(8, 9) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `cargos_actividad` ("
                    + "`id` TEXT NOT NULL, `actividadId` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "`concepto` TEXT NOT NULL, `cantidad` INTEGER NOT NULL, "
                    + "`precioUnitario` TEXT NOT NULL, `monto` TEXT NOT NULL, "
                    + "`registradoPor` TEXT NOT NULL, `fechaMillis` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`id`), FOREIGN KEY(`actividadId`) REFERENCES `actividades_caja`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`registradoPor`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_cargos_actividad_actividadId` "
                    + "ON `cargos_actividad` (`actividadId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_cargos_actividad_socioId` "
                    + "ON `cargos_actividad` (`socioId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_cargos_actividad_registradoPor` "
                    + "ON `cargos_actividad` (`registradoPor`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `pagos_actividad` ("
                    + "`id` TEXT NOT NULL, `actividadId` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "`monto` TEXT NOT NULL, `observacion` TEXT NOT NULL, "
                    + "`registradoPor` TEXT NOT NULL, `fechaMillis` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`id`), FOREIGN KEY(`actividadId`) REFERENCES `actividades_caja`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`registradoPor`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pagos_actividad_actividadId` "
                    + "ON `pagos_actividad` (`actividadId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pagos_actividad_socioId` "
                    + "ON `pagos_actividad` (`socioId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pagos_actividad_registradoPor` "
                    + "ON `pagos_actividad` (`registradoPor`)");
        }
    };

    /** Añade los gastos pagados de las actividades para calcular su resultado neto. */
    private static final Migration MIGRACION_9_10 = new Migration(9, 10) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `gastos_actividad` ("
                    + "`id` TEXT NOT NULL, `actividadId` TEXT NOT NULL, `concepto` TEXT NOT NULL, "
                    + "`monto` TEXT NOT NULL, `pagadoPor` TEXT NOT NULL, `registradoPor` TEXT NOT NULL, "
                    + "`fechaMillis` INTEGER NOT NULL, PRIMARY KEY(`id`), "
                    + "FOREIGN KEY(`actividadId`) REFERENCES `actividades_caja`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT, "
                    + "FOREIGN KEY(`registradoPor`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_gastos_actividad_actividadId` "
                    + "ON `gastos_actividad` (`actividadId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_gastos_actividad_registradoPor` "
                    + "ON `gastos_actividad` (`registradoPor`)");
        }
    };

    /** Añade grupos de turno, integrantes y configuración de rotación mensual. */
    private static final Migration MIGRACION_10_11 = new Migration(10, 11) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `grupos_turno` ("
                    + "`id` TEXT NOT NULL, `nombreCaja` TEXT NOT NULL COLLATE NOCASE, "
                    + "`nombre` TEXT NOT NULL, `ordenRotacion` INTEGER NOT NULL, "
                    + "`activo` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_grupos_turno_nombreCaja` "
                    + "ON `grupos_turno` (`nombreCaja`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_grupos_turno_ordenRotacion` "
                    + "ON `grupos_turno` (`ordenRotacion`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_grupos_turno_nombreCaja_nombre` "
                    + "ON `grupos_turno` (`nombreCaja`, `nombre`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `integrantes_grupo` ("
                    + "`id` TEXT NOT NULL, `grupoId` TEXT NOT NULL, `socioId` TEXT NOT NULL, "
                    + "PRIMARY KEY(`id`), FOREIGN KEY(`grupoId`) REFERENCES `grupos_turno`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`socioId`) REFERENCES `socios`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_integrantes_grupo_grupoId` "
                    + "ON `integrantes_grupo` (`grupoId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_integrantes_grupo_socioId` "
                    + "ON `integrantes_grupo` (`socioId`)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_integrantes_grupo_grupoId_socioId` "
                    + "ON `integrantes_grupo` (`grupoId`, `socioId`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `configuracion_rotacion` ("
                    + "`nombreCaja` TEXT NOT NULL COLLATE NOCASE, `mesInicioMillis` INTEGER NOT NULL, "
                    + "`activa` INTEGER NOT NULL, PRIMARY KEY(`nombreCaja`))");
        }
    };

    private static final Migration MIGRACION_11_12 = new Migration(11, 12) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `repartos_actividad` ("
                    + "`actividadId` TEXT NOT NULL, `modoCentavos` TEXT NOT NULL, "
                    + "`residuo` TEXT NOT NULL, `desgloseJson` TEXT NOT NULL, "
                    + "`aplicadoPor` TEXT NOT NULL, `fechaMillis` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`actividadId`), FOREIGN KEY(`actividadId`) "
                    + "REFERENCES `actividades_caja`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)");
        }
    };

    private static final Migration MIGRACION_12_13 = new Migration(12, 13) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `actividades_caja` ADD COLUMN `precioPredeterminado` "
                    + "TEXT NOT NULL DEFAULT '0.00'");
        }
    };

    private static final Migration MIGRACION_13_14 = new Migration(13, 14) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `repartos_actividad` ADD COLUMN `residuoConsumido` "
                    + "INTEGER NOT NULL DEFAULT 0");
        }
    };

    private static final Migration MIGRACION_14_15 = new Migration(14, 15) {
        @Override public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `cambios_pendientes_sync` ("
                    + "`cambio_id` TEXT NOT NULL, "
                    + "`entidad` TEXT NOT NULL, "
                    + "`entidad_id` TEXT NOT NULL, "
                    + "`version_local` INTEGER NOT NULL, "
                    + "`registrado_en` INTEGER NOT NULL, "
                    + "`eliminado` INTEGER NOT NULL, "
                    + "`datos_json` TEXT NOT NULL, "
                    + "`estado` TEXT NOT NULL, "
                    + "`codigo_conflicto` TEXT, "
                    + "PRIMARY KEY(`cambio_id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_cambios_pendientes_sync_estado_registrado_en` "
                    + "ON `cambios_pendientes_sync` (`estado`, `registrado_en`)");
        }
    };

    private static boolean tieneColumna(
            SupportSQLiteDatabase db
    ) {
        try (Cursor cursor = db.query("PRAGMA table_info(`" + "movimientos_caja" + "`)") ) {
            int indiceNombre = cursor.getColumnIndex("name");
            while (cursor.moveToNext()) {
                if (indiceNombre >= 0 && "prestamoId".equals(cursor.getString(indiceNombre))) {
                    return true;
                }
            }
        }
        return false;
    }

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
                recuperarRestauracionPendiente(contextoAplicacion);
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
                        .addMigrations(MIGRACION_4_5)
                        .addMigrations(MIGRACION_5_6)
                        .addMigrations(MIGRACION_6_7)
                        .addMigrations(MIGRACION_7_8)
                        .addMigrations(MIGRACION_8_9)
                        .addMigrations(MIGRACION_9_10)
                        .addMigrations(MIGRACION_10_11)
                        .addMigrations(MIGRACION_11_12)
                        .addMigrations(MIGRACION_12_13)
                        .addMigrations(MIGRACION_13_14)
                        .addMigrations(MIGRACION_14_15)
                        .build();
            }
            return instancia;
        }
    }

    /** Abre una base temporal cifrada y aplica las mismas migraciones de la app. */
    public static AppDatabase abrirTemporal(Context context, String nombre, byte[] clave) {
        cargarBibliotecaCifrada();
        return Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, nombre)
                .openHelperFactory(new SupportOpenHelperFactory(clave))
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4,
                        MIGRACION_4_5, MIGRACION_5_6, MIGRACION_6_7, MIGRACION_7_8,
                        MIGRACION_8_9, MIGRACION_9_10, MIGRACION_10_11, MIGRACION_11_12,
                        MIGRACION_12_13, MIGRACION_13_14, MIGRACION_14_15)
                .build();
    }

    /** Recupera la base anterior si el proceso se interrumpió durante el intercambio. */
    public static void recuperarRestauracionPendiente(Context context) {
        File base = context.getDatabasePath(NOMBRE_BASE_DATOS);
        File anterior = new File(base.getPath() + ".restauracion-anterior");
        if (anterior.exists()) {
            if (!base.exists() && !anterior.renameTo(base)) {
                throw new IllegalStateException("No se pudo recuperar la base anterior");
            }
            if (base.exists()) anterior.delete();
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
