package com.larrysuarez.sirca.data.local;

import com.larrysuarez.sirca.domain.model.ActividadCaja;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Guarda cabeceras de actividades sin registrarlas como aportes o movimientos de préstamo. */
public final class RepositorioActividadesRoom {
    private final ActividadCajaDao dao;

    public RepositorioActividadesRoom(AppDatabase db) {
        if (db == null) throw new IllegalArgumentException("db es obligatorio");
        dao = db.actividadCajaDao();
    }

    public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                               String descripcion, long fechaMillis, String grupo,
                               String creadoPor, long ahoraMillis) {
        ActividadCaja actividad = new ActividadCaja(
                UUID.randomUUID().toString(), requerido(caja, "caja"),
                requerido(nombre, "nombre"), requerido(tipo, "tipo"),
                descripcion == null ? "" : descripcion.trim(), fechaMillis,
                grupo == null ? "" : grupo.trim(), ActividadCaja.AsignacionGrupo.MANUAL,
                ActividadCaja.Estado.ABIERTA, requerido(creadoPor, "creadoPor"), ahoraMillis);
        ActividadCajaEntity fila = new ActividadCajaEntity();
        fila.id = actividad.getId();
        fila.nombreCaja = actividad.getNombreCaja();
        fila.nombre = actividad.getNombre();
        fila.tipo = actividad.getTipo().name();
        fila.descripcion = actividad.getDescripcion();
        fila.fechaMillis = actividad.getFechaMillis();
        fila.grupoResponsable = actividad.getGrupoResponsable();
        fila.asignacionGrupo = actividad.getAsignacionGrupo().name();
        fila.estado = actividad.getEstado().name();
        fila.creadoPor = actividad.getCreadoPor();
        fila.creadoEnMillis = actividad.getCreadoEnMillis();
        dao.insertar(fila);
        return actividad;
    }

    public List<ActividadCaja> listarPorCaja(String caja) {
        List<ActividadCaja> resultado = new ArrayList<>();
        for (ActividadCajaEntity fila : dao.listarPorCaja(requerido(caja, "caja"))) {
            resultado.add(new ActividadCaja(
                    fila.id, fila.nombreCaja, fila.nombre,
                    ActividadCaja.Tipo.valueOf(fila.tipo), fila.descripcion, fila.fechaMillis,
                    fila.grupoResponsable, ActividadCaja.AsignacionGrupo.valueOf(fila.asignacionGrupo),
                    ActividadCaja.Estado.valueOf(fila.estado), fila.creadoPor, fila.creadoEnMillis));
        }
        return resultado;
    }

    private static String requerido(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " es obligatorio");
        }
        return valor.trim();
    }

    private static ActividadCaja.Tipo requerido(ActividadCaja.Tipo valor, String campo) {
        if (valor == null) throw new IllegalArgumentException(campo + " es obligatorio");
        return valor;
    }
}
