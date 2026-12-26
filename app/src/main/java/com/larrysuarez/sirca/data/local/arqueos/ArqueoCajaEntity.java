package com.larrysuarez.sirca.data.local.arqueos;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "arqueos_caja",
        foreignKeys = @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                childColumns = "realizadoPor", onDelete = ForeignKey.RESTRICT),
        indices = {@Index("nombreCaja"), @Index("realizadoPor"), @Index("fechaMillis")})
public class ArqueoCajaEntity {
    @PrimaryKey @NonNull public String id;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String realizadoPor;
    @NonNull public String saldoEsperado;
    @NonNull public String efectivoContado;
    @NonNull public String diferencia;
    @NonNull public String observaciones;
    public long fechaMillis;

    public ArqueoCajaEntity() {
        id = "";
        nombreCaja = "";
        realizadoPor = "";
        saldoEsperado = "";
        efectivoContado = "";
        diferencia = "";
        observaciones = "";
    }
}
