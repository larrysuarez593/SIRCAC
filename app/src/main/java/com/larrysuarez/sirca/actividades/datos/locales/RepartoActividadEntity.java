package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

/** Snapshot inmutable del reparto aplicado a una actividad. */
@Entity(tableName = "repartos_actividad", foreignKeys = {
        @ForeignKey(entity = ActividadCajaEntity.class, parentColumns = "id",
                childColumns = "actividadId", onDelete = ForeignKey.RESTRICT)
})
public final class RepartoActividadEntity {
    @PrimaryKey @NonNull public String actividadId;
    @NonNull public String modoCentavos;
    @NonNull public String residuo;
    @NonNull public String desgloseJson;
    @NonNull public String aplicadoPor;
    public long fechaMillis;
    public boolean residuoConsumido;

    public RepartoActividadEntity() {
        actividadId = "";
        modoCentavos = "";
        residuo = "0.00";
        desgloseJson = "[]";
        aplicadoPor = "";
        residuoConsumido = false;
    }
}
