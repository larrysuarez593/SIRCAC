package com.larrysuarez.sirca.actividades.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Dinero recibido para saldar cargos de una actividad. */
@Entity(tableName = "pagos_actividad",
        foreignKeys = {
                @ForeignKey(entity = ActividadCajaEntity.class, parentColumns = "id",
                        childColumns = "actividadId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "socioId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "registradoPor", onDelete = ForeignKey.RESTRICT)
        }, indices = {@Index("actividadId"), @Index("socioId"), @Index("registradoPor")})
public final class PagoActividadEntity {
    @PrimaryKey @NonNull public String id;
    @NonNull public String actividadId;
    @NonNull public String socioId;
    @NonNull public String monto;
    @NonNull public String observacion;
    @NonNull public String registradoPor;
    public long fechaMillis;
    public PagoActividadEntity() {
        id = "";
        actividadId = "";
        socioId = "";
        monto = "";
        observacion = "";
        registradoPor = "";
    }
}
