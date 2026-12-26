package com.larrysuarez.sirca.domain.actividades.modelo;

import java.util.Objects;

/** Actividad de recaudación, independiente de préstamos y ahorros formales. */
public final class ActividadCaja {
    public enum Tipo { COMIDA, RIFA, OTRA }
    public enum AsignacionGrupo { MANUAL, ROTACION }
    public enum Estado { ABIERTA, CERRADA }

    private final String id;
    private final String nombreCaja;
    private final String nombre;
    private final Tipo tipo;
    private final String descripcion;
    private final long fechaMillis;
    private final String grupoResponsable;
    private final AsignacionGrupo asignacionGrupo;
    private final Estado estado;
    private final String creadoPor;
    private final long creadoEnMillis;
    private final String precioPredeterminado;

    public ActividadCaja(String id, String nombreCaja, String nombre, Tipo tipo,
            String descripcion, long fechaMillis, String grupoResponsable,
            AsignacionGrupo asignacionGrupo, Estado estado, String creadoPor,
            long creadoEnMillis) {
        this(id, nombreCaja, nombre, tipo, descripcion, fechaMillis, grupoResponsable,
                asignacionGrupo, estado, creadoPor, creadoEnMillis, "0.00");
    }

    public ActividadCaja(String id, String nombreCaja, String nombre, Tipo tipo,
            String descripcion, long fechaMillis, String grupoResponsable,
            AsignacionGrupo asignacionGrupo, Estado estado, String creadoPor,
            long creadoEnMillis, String precioPredeterminado) {
        this.id = Objects.requireNonNull(id, "id");
        this.nombreCaja = Objects.requireNonNull(nombreCaja, "nombreCaja");
        this.nombre = Objects.requireNonNull(nombre, "nombre");
        this.tipo = Objects.requireNonNull(tipo, "tipo");
        this.descripcion = Objects.requireNonNull(descripcion, "descripcion");
        this.fechaMillis = fechaMillis;
        this.grupoResponsable = Objects.requireNonNull(grupoResponsable, "grupoResponsable");
        this.asignacionGrupo = Objects.requireNonNull(asignacionGrupo, "asignacionGrupo");
        this.estado = Objects.requireNonNull(estado, "estado");
        this.creadoPor = Objects.requireNonNull(creadoPor, "creadoPor");
        this.creadoEnMillis = creadoEnMillis;
        this.precioPredeterminado = Objects.requireNonNull(precioPredeterminado, "precioPredeterminado");
    }

    public String getId() { return id; }
    public String getNombreCaja() { return nombreCaja; }
    public String getNombre() { return nombre; }
    public Tipo getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public long getFechaMillis() { return fechaMillis; }
    public String getGrupoResponsable() { return grupoResponsable; }
    public AsignacionGrupo getAsignacionGrupo() { return asignacionGrupo; }
    public Estado getEstado() { return estado; }
    public String getCreadoPor() { return creadoPor; }
    public long getCreadoEnMillis() { return creadoEnMillis; }
    public String getPrecioPredeterminado() { return precioPredeterminado; }
}
