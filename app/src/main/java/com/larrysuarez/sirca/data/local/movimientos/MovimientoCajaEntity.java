package com.larrysuarez.sirca.data.local.movimientos;

import com.larrysuarez.sirca.prestamos.datos.locales.PrestamoEntity;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Ingreso o egreso persistido y vinculado a un préstamo. */
@Entity(tableName = "movimientos_caja",
        foreignKeys = {
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "socioId", onDelete = ForeignKey.RESTRICT),
                @ForeignKey(entity = PrestamoEntity.class, parentColumns = "id",
                        childColumns = "prestamoId", onDelete = ForeignKey.RESTRICT)
        },
        indices = {@Index("socioId"), @Index("nombreCaja"),
                @Index("prestamoId"), @Index(value = "referenciaId", unique = true)})
public final class MovimientoCajaEntity {
    @PrimaryKey @NonNull public String id;
    @NonNull public String socioId;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String monto;
    @NonNull public String tipo;
    @NonNull public String referenciaId;
    @Nullable public String prestamoId;
    @NonNull public String registradoPor;
    public long fecha;
    @ColumnInfo(name = "actualizado_en") public long actualizadoEn;
    public boolean eliminado;
    @ColumnInfo(name = "estado_sync") @NonNull public String estadoSync;

    public MovimientoCajaEntity() {
        id = "";
        socioId = "";
        nombreCaja = "";
        monto = "";
        tipo = "";
        referenciaId = "";
        registradoPor = "";
        estadoSync = "";
    }
}
