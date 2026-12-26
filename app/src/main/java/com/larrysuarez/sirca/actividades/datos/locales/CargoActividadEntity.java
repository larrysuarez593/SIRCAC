package com.larrysuarez.sirca.actividades.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Cargo de participación asociado únicamente a una actividad. */
@Entity(tableName = "cargos_actividad",
        foreignKeys = {
                @ForeignKey(entity = ActividadCajaEntity.class, parentColumns = "id",
                        childColumns = "actividadId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "socioId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "registradoPor", onDelete = ForeignKey.RESTRICT)
        }, indices = {@Index("actividadId"), @Index("socioId"), @Index("registradoPor")})
public final class CargoActividadEntity {
    @PrimaryKey @NonNull public String id;
    @NonNull public String actividadId;
    @NonNull public String socioId;
    @NonNull public String concepto;
    public int cantidad;
    @NonNull public String precioUnitario;
    @NonNull public String monto;
    @NonNull public String registradoPor;
    public long fechaMillis;
    public CargoActividadEntity() {
        id = "";
        actividadId = "";
        socioId = "";
        concepto = "";
        precioUnitario = "";
        monto = "";
        registradoPor = "";
    }
}
