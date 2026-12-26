package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Mes de inicio y estado de la rotación automática para una caja. */
@Entity(tableName = "configuracion_rotacion")
public final class ConfiguracionRotacionEntity {
    @PrimaryKey @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    public long mesInicioMillis;
    public boolean activa;
    public ConfiguracionRotacionEntity() {
        nombreCaja = "";
    }
}
