package com.larrysuarez.sirca.data.local.custodia;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "transferencias_efectivo",
        foreignKeys = {
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id", childColumns = "remitenteId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id", childColumns = "destinatarioId", onDelete = ForeignKey.RESTRICT)
        }, indices = {@Index("nombreCaja"), @Index("remitenteId"), @Index("destinatarioId"), @Index("estado")})
public class TransferenciaEfectivoEntity {
    @PrimaryKey @NonNull public String id;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String remitenteId;
    @NonNull public String destinatarioId;
    @NonNull public String monto;
    @NonNull public String estado;
    public long creadaEnMillis;
    public long resueltaEnMillis;
    @Nullable public String resueltaPor;

    public TransferenciaEfectivoEntity() {
        id = "";
        nombreCaja = "";
        remitenteId = "";
        destinatarioId = "";
        monto = "";
        estado = "";
    }
}
