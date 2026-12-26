package com.larrysuarez.sirca.prestamos.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/** Voto de comité persistido junto con el miembro y el monto que propuso. */
@Entity(
        tableName = "aprobaciones_prestamo",
        primaryKeys = {"prestamoId", "miembroId"},
        foreignKeys = {
                @ForeignKey(
                        entity = PrestamoEntity.class,
                        parentColumns = "id",
                        childColumns = "prestamoId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = SocioEntity.class,
                        parentColumns = "id",
                        childColumns = "miembroId",
                        onDelete = ForeignKey.RESTRICT
                )
        },
        indices = {@Index("miembroId")}
)
public final class VotoAprobacionEntity {

    @NonNull
    public String prestamoId;

    @NonNull
    public String miembroId;

    @NonNull
    public String cargo;

    @NonNull
    public String montoPropuesto;

    /** Room instancia la fila y rellena sus columnas. */
    public VotoAprobacionEntity() {
        prestamoId = "";
        miembroId = "";
        cargo = "";
        montoPropuesto = "";
    }
}
