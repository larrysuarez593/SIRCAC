package com.larrysuarez.sirca.prestamos.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Fila local del préstamo. Los importes se guardan como texto decimal exacto. */
@Entity(
        tableName = "prestamos",
        foreignKeys = @ForeignKey(
                entity = SocioEntity.class,
                parentColumns = "id",
                childColumns = "socioId",
                onDelete = ForeignKey.RESTRICT
        ),
        indices = {
                @Index("socioId"),
                @Index("nombreCaja"),
                @Index("estado")
        }
)
public final class PrestamoEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String socioId;

    @ColumnInfo(collate = ColumnInfo.NOCASE)
    @NonNull
    public String nombreCaja;

    @NonNull
    public String montoSolicitado;

    @NonNull
    public String montoBase;

    public int plazoMeses;

    public long fechaSolicitud;

    @NonNull
    public String estado;

    @NonNull
    public String saldoPendiente;

    public long proximoVencimiento;

    @NonNull
    public String moraPendiente;

    @NonNull
    public String interesPendiente;

    @ColumnInfo(name = "actualizado_en")
    public long actualizadoEn;

    public boolean eliminado;

    @ColumnInfo(name = "estado_sync")
    @NonNull
    public String estadoSync;

    /** Room instancia la fila y rellena sus columnas. */
    public PrestamoEntity() {
        id = "";
        socioId = "";
        nombreCaja = "";
        montoSolicitado = "";
        montoBase = "";
        estado = "";
        saldoPendiente = "";
        moraPendiente = "";
        interesPendiente = "";
        estadoSync = "";
    }
}
