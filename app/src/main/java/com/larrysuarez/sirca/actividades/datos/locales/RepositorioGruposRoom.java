package com.larrysuarez.sirca.actividades.datos.locales;

import com.larrysuarez.sirca.data.local.AppDatabase;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion;
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno;
import com.larrysuarez.sirca.domain.actividades.modelo.CalculadorRotacionGrupos;
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioGrupos;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/** Administra grupos, su orden y la asignación mensual automática. */
public final class RepositorioGruposRoom implements RepositorioGrupos {
    private final AppDatabase db;
    private final GrupoTurnoDao grupos;
    private final IntegranteGrupoDao integrantes;
    private final ConfiguracionRotacionDao configuracion;

    public RepositorioGruposRoom(AppDatabase db) {
        if (db == null) throw new IllegalArgumentException("db es obligatorio");
        this.db = db;
        grupos = db.grupoTurnoDao();
        integrantes = db.integranteGrupoDao();
        configuracion = db.configuracionRotacionDao();
    }

    public GrupoTurno crear(String caja, String nombre, List<String> socioIds) {
        String nombreCaja = requerido(caja, "caja");
        String nombreGrupo = requerido(nombre, "nombre");
        if (socioIds == null || socioIds.isEmpty()) {
            throw new IllegalArgumentException("Selecciona al menos un integrante");
        }
        List<String> idsUnicos = new ArrayList<>(new LinkedHashSet<>(socioIds));
        String id = UUID.randomUUID().toString();
        int orden = grupos.contarActivos(nombreCaja) + 1;
        db.runInTransaction(() -> {
            for (String socioId : idsUnicos) validarSocio(socioId, nombreCaja);
            GrupoTurnoEntity fila = new GrupoTurnoEntity();
            fila.id = id;
            fila.nombreCaja = nombreCaja;
            fila.nombre = nombreGrupo;
            fila.ordenRotacion = orden;
            fila.activo = true;
            grupos.insertar(fila);
            for (String socioId : idsUnicos) {
                IntegranteGrupoEntity integrante = new IntegranteGrupoEntity();
                integrante.id = UUID.randomUUID().toString();
                integrante.grupoId = id;
                integrante.socioId = socioId;
                integrantes.insertar(integrante);
            }
        });
        return new GrupoTurno(id, nombreGrupo, orden, idsUnicos);
    }

    public List<GrupoTurno> listar(String caja) {
        List<GrupoTurno> salida = new ArrayList<>();
        for (GrupoTurnoEntity grupo : grupos.listarActivos(requerido(caja, "caja"))) {
            salida.add(new GrupoTurno(grupo.id, grupo.nombre, grupo.ordenRotacion,
                    integrantes.listarSocios(grupo.id)));
        }
        return salida;
    }

    public void actualizarIntegrantes(String caja, String grupoId, List<String> socioIds) {
        String nombreCaja = requerido(caja, "caja");
        String idGrupo = requerido(grupoId, "grupoId");
        if (socioIds == null || socioIds.isEmpty()) {
            throw new IllegalArgumentException("El grupo debe tener al menos un integrante");
        }
        List<String> idsUnicos = new ArrayList<>(new LinkedHashSet<>(socioIds));
        db.runInTransaction(() -> {
            GrupoTurnoEntity grupo = grupos.obtener(idGrupo);
            if (grupo == null || !grupo.activo || !grupo.nombreCaja.equalsIgnoreCase(nombreCaja)) {
                throw new IllegalArgumentException("El grupo no pertenece a esta caja");
            }
            for (String socioId : idsUnicos) validarSocio(socioId, nombreCaja);
            integrantes.eliminarDelGrupo(idGrupo);
            for (String socioId : idsUnicos) {
                IntegranteGrupoEntity integrante = new IntegranteGrupoEntity();
                integrante.id = UUID.randomUUID().toString();
                integrante.grupoId = idGrupo;
                integrante.socioId = socioId;
                integrantes.insertar(integrante);
            }
        });
    }

    public void mover(String caja, String grupoId, int desplazamiento) {
        if (desplazamiento != -1 && desplazamiento != 1) {
            throw new IllegalArgumentException("El movimiento debe ser una posición");
        }
        db.runInTransaction(() -> {
            List<GrupoTurno> lista = listar(caja);
            int indice = -1;
            for (int i = 0; i < lista.size(); i++) if (lista.get(i).getId().equals(grupoId)) indice = i;
            int nuevo = indice + desplazamiento;
            if (indice < 0 || nuevo < 0 || nuevo >= lista.size()) return;
            GrupoTurno actual = lista.get(indice);
            GrupoTurno vecino = lista.get(nuevo);
            grupos.actualizarOrden(actual.getId(), vecino.getOrdenRotacion());
            grupos.actualizarOrden(vecino.getId(), actual.getOrdenRotacion());
        });
    }

    public void configurarRotacion(String caja, long mesInicioMillis, boolean activa) {
        String nombreCaja = requerido(caja, "caja");
        if (mesInicioMillis <= 0L) throw new IllegalArgumentException("El mes de inicio no es válido");
        if (activa && grupos.contarActivos(nombreCaja) == 0) {
            throw new IllegalStateException("Crea al menos un grupo antes de activar la rotación");
        }
        Calendar fecha = Calendar.getInstance();
        fecha.setTimeInMillis(mesInicioMillis);
        fecha.set(Calendar.DAY_OF_MONTH, 1);
        fecha.set(Calendar.HOUR_OF_DAY, 0);
        fecha.set(Calendar.MINUTE, 0);
        fecha.set(Calendar.SECOND, 0);
        fecha.set(Calendar.MILLISECOND, 0);
        ConfiguracionRotacionEntity fila = new ConfiguracionRotacionEntity();
        fila.nombreCaja = nombreCaja;
        fila.mesInicioMillis = fecha.getTimeInMillis();
        fila.activa = activa;
        configuracion.guardar(fila);
    }

    public ConfiguracionRotacion obtenerConfiguracion(String caja) {
        ConfiguracionRotacionEntity fila = configuracion.obtener(requerido(caja, "caja"));
        return fila == null ? new ConfiguracionRotacion(0L, false)
                : new ConfiguracionRotacion(fila.mesInicioMillis, fila.activa);
    }

    public GrupoTurno sugerir(String caja, long fechaMillis) {
        List<GrupoTurno> lista = listar(caja);
        ConfiguracionRotacionEntity regla = configuracion.obtener(requerido(caja, "caja"));
        if (lista.isEmpty() || regla == null || !regla.activa) return null;
        return CalculadorRotacionGrupos.sugerir(lista, regla.mesInicioMillis, fechaMillis);
    }

    private void validarSocio(String socioId, String caja) {
        SocioEntity socio = db.socioDao().obtenerPorId(requerido(socioId, "socioId"));
        if (socio == null || !socio.activo || socio.eliminado
                || !socio.nombreCaja.equalsIgnoreCase(caja)) {
            throw new IllegalArgumentException("Un integrante no está activo en esta caja");
        }
    }

    private static String requerido(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException(campo + " es obligatorio");
        return valor.trim();
    }
}
