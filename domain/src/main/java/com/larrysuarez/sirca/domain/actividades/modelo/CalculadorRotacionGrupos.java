package com.larrysuarez.sirca.domain.actividades.modelo;

import java.util.Calendar;
import java.util.List;

/** Regla pura para elegir el grupo responsable según el mes de una actividad. */
public final class CalculadorRotacionGrupos {
    private CalculadorRotacionGrupos() { }

    public static GrupoTurno sugerir(List<GrupoTurno> grupos, long mesInicioMillis,
            long fechaActividadMillis) {
        if (grupos == null || grupos.isEmpty() || mesInicioMillis <= 0L
                || fechaActividadMillis <= 0L) return null;
        int mesInicio = mesAbsoluto(mesInicioMillis);
        int mesObjetivo = mesAbsoluto(fechaActividadMillis);
        return grupos.get(Math.floorMod(mesObjetivo - mesInicio, grupos.size()));
    }

    private static int mesAbsoluto(long fechaMillis) {
        Calendar fecha = Calendar.getInstance();
        fecha.setTimeInMillis(fechaMillis);
        return fecha.get(Calendar.YEAR) * 12 + fecha.get(Calendar.MONTH);
    }
}
