package com.larrysuarez.sirca.actividades.datos.locales;

import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Relación entre socios y grupos de turno. */
@Entity(tableName = "integrantes_grupo",
        foreignKeys = {
                @ForeignKey(entity = GrupoTurnoEntity.class, parentColumns = "id",
                        childColumns = "grupoId", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = SocioEntity.class, parentColumns = "id",
                        childColumns = "socioId", onDelete = ForeignKey.RESTRICT)
        }, indices = {@Index("grupoId"), @Index("socioId"), @Index(value = {"grupoId", "socioId"}, unique = true)})
public final class IntegranteGrupoEntity {
    @PrimaryKey @NonNull public String id;
    @NonNull public String grupoId;
    @NonNull public String socioId;
    public IntegranteGrupoEntity() {
        id = "";
        grupoId = "";
        socioId = "";
    }
}
