package com.larrysuarez.sirca.socios.datos.locales;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Fila local de socio; las credenciales PIN se guardan en otro almacén cifrado. */
@Entity(
        tableName = "socios",
        indices = {@Index(value = {"dni", "nombreCaja"}, unique = true)}
)
public final class SocioEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String dni;

    @NonNull
    public String nombre;

    @NonNull
    public String telefono;

    @NonNull
    public String cargo;

    @ColumnInfo(collate = ColumnInfo.NOCASE)
    @NonNull
    public String nombreCaja;

    public boolean activo;

    @ColumnInfo(name = "creado_en")
    public long creadoEnMillis;

    @ColumnInfo(name = "actualizado_en")
    public long actualizadoEnMillis;

    public boolean eliminado;

    @ColumnInfo(name = "estado_sync")
    @NonNull
    public String estadoSync;

    /** Room instancia la fila y rellena sus columnas. */
    public SocioEntity() {
        id = "";
        dni = "";
        nombre = "";
        telefono = "";
        cargo = "";
        nombreCaja = "";
        estadoSync = "";
    }
}
