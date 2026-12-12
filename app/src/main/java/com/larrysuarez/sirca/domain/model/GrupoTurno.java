package com.larrysuarez.sirca.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Grupo y socios que comparten un turno de actividades. */
public final class GrupoTurno {
    private final String id;
    private final String nombre;
    private final int ordenRotacion;
    private final List<String> sociosIds;

    public GrupoTurno(String id, String nombre, int ordenRotacion, List<String> sociosIds) {
        this.id = Objects.requireNonNull(id, "id");
        this.nombre = Objects.requireNonNull(nombre, "nombre");
        this.ordenRotacion = ordenRotacion;
        this.sociosIds = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNull(sociosIds, "sociosIds")));
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public int getOrdenRotacion() { return ordenRotacion; }
    public List<String> getSociosIds() { return sociosIds; }
}
