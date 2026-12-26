package com.larrysuarez.sirca.data.local.custodia;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "aperturas_custodia",
        foreignKeys = @ForeignKey(entity = SocioEntity.class, parentColumns = "id", childColumns = "socioId", onDelete = ForeignKey.RESTRICT),
        indices = {@Index(value = {"nombreCaja", "socioId"}, unique = true)})
public class AperturaCustodiaEntity {
    @PrimaryKey @NonNull public String id;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String socioId;
    @NonNull public String monto;
    public long fechaMillis;

    public AperturaCustodiaEntity() {
        id = "";
        nombreCaja = "";
        socioId = "";
        monto = "";
    }
}
