package com.larrysuarez.sirca.aportes.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Depósito de ahorro o aportación ordinaria guardado localmente. */
@Entity(tableName = "aportes",
        foreignKeys = {
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "socioId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "registradoPor", onDelete = ForeignKey.RESTRICT)
        },
        indices = {@Index("socioId"), @Index("nombreCaja"), @Index("fecha"),
                @Index("registradoPor")})
public final class AporteEntity {
    @PrimaryKey @NonNull public String id;
    @NonNull public String socioId;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String monto;
    @NonNull public String tipo;
    @NonNull public String observaciones;
    @NonNull public String registradoPor;
    public long fecha;
    @ColumnInfo(name = "actualizado_en") public long actualizadoEn;
    public boolean eliminado;
    @ColumnInfo(name = "estado_sync") @NonNull public String estadoSync;
    public AporteEntity() {
        id = "";
        socioId = "";
        nombreCaja = "";
        monto = "";
        tipo = "";
        observaciones = "";
        registradoPor = "";
        estadoSync = "";
    }
}
