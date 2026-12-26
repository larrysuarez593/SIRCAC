package com.larrysuarez.sirca.domain.actividades.modelo;

import java.util.Objects;

/** Resumen financiero propio de una actividad. */
public final class ResumenActividad {
    private final ActividadCaja actividad;
    private final String totalCargos;
    private final String totalRecibido;
    private final String pendiente;
    private final String totalGastos;
    private final String resultadoNeto;
    private final String totalCompensado;

    public ResumenActividad(ActividadCaja actividad, String totalCargos, String totalRecibido,
            String pendiente, String totalGastos, String resultadoNeto) {
        this(actividad, totalCargos, totalRecibido, pendiente, totalGastos, resultadoNeto, "0.00");
    }

    public ResumenActividad(ActividadCaja actividad, String totalCargos, String totalRecibido,
            String pendiente, String totalGastos, String resultadoNeto, String totalCompensado) {
        this.actividad = Objects.requireNonNull(actividad, "actividad");
        this.totalCargos = Objects.requireNonNull(totalCargos, "totalCargos");
        this.totalRecibido = Objects.requireNonNull(totalRecibido, "totalRecibido");
        this.pendiente = Objects.requireNonNull(pendiente, "pendiente");
        this.totalGastos = Objects.requireNonNull(totalGastos, "totalGastos");
        this.resultadoNeto = Objects.requireNonNull(resultadoNeto, "resultadoNeto");
        this.totalCompensado = Objects.requireNonNull(totalCompensado, "totalCompensado");
    }

    public ActividadCaja getActividad() { return actividad; }
    public String getTotalCargos() { return totalCargos; }
    public String getTotalRecibido() { return totalRecibido; }
    public String getPendiente() { return pendiente; }
    public String getTotalGastos() { return totalGastos; }
    public String getResultadoNeto() { return resultadoNeto; }
    public String getTotalCompensado() { return totalCompensado; }
}
