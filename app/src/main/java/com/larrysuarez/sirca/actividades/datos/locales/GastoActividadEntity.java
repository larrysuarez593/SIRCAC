package com.larrysuarez.sirca.actividades.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Gasto pagado de una actividad, conservado en su libro independiente. */
@Entity(tableName = "gastos_actividad",
        foreignKeys = {
                @ForeignKey(entity = ActividadCajaEntity.class, parentColumns = "id",
                        childColumns = "actividadId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "registradoPor", onDelete = ForeignKey.RESTRICT)
        }, indices = {@Index("actividadId"), @Index("registradoPor")})
public final class GastoActividadEntity {
    @PrimaryKey @NonNull public String id;
    @NonNull public String actividadId;
    @NonNull public String concepto;
    @NonNull public String monto;
    @NonNull public String pagadoPor;
    @NonNull public String registradoPor;
    public long fechaMillis;
    public GastoActividadEntity() {
        id = "";
        actividadId = "";
        concepto = "";
        monto = "";
        pagadoPor = "";
        registradoPor = "";
    }
}
