package com.larrysuarez.sirca.domain.actividades.contratos;

import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja;
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad;

import java.util.List;
import java.util.Optional;

/** Puerto de dominio para actividades de caja separadas de aportes y préstamos. */
public interface RepositorioActividades {

    ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                        String descripcion, long fechaMillis, String grupo,
                        String creadoPor, long ahoraMillis);

    ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                        String descripcion, long fechaMillis, String grupo,
                        ActividadCaja.AsignacionGrupo asignacionGrupo,
                        String creadoPor, long ahoraMillis);

    ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                        String descripcion, long fechaMillis, String grupo,
                        ActividadCaja.AsignacionGrupo asignacionGrupo,
                        String precioPredeterminado, String creadoPor, long ahoraMillis);

    List<ActividadCaja> listarPorCaja(String caja);

    List<CargoActividad> listarCargos(String actividadId);

    List<PagoActividad> listarPagos(String actividadId);

    List<GastoActividad> listarGastos(String actividadId);

    List<ResumenActividad> listarResumenPorCaja(String caja);

    void registrarGasto(String actividadId, String concepto, String montoTexto,
                        String pagadoPor, String registradoPor, long fechaMillis);

    void registrarCargo(String actividadId, String socioId, String concepto,
                        int cantidad, String precioUnitario, String registradoPor,
                        long fechaMillis);

    void registrarCargoConPago(String actividadId, String socioId, String concepto,
                               int cantidad, String precioUnitario, String pagoInicial,
                               String observacionPago, String registradoPor, long fechaMillis);

    void registrarPago(String actividadId, String socioId, String montoTexto,
                       String observacion, String registradoPor, long fechaMillis);

    RepartoActividad aplicarReparto(String actividadId, boolean acumularCentavos,
                                    String presidenteId, long fechaMillis);

    Optional<RepartoActividad> obtenerReparto(String actividadId);

    void cerrar(String actividadId, String actorId);
}
