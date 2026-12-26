package com.larrysuarez.sirca.domain.actividades.casosdeuso;

import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja;
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioActividades;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;

import java.util.List;
import java.util.Objects;

/** Coordina creación, cargos, pagos, gastos, cierre y reparto de actividades con validación de sesión y permiso. */
public final class GestionarActividadesUseCase {

    public static final class DetalleActividad {
        private final List<CargoActividad> cargos;
        private final List<PagoActividad> pagos;
        private final List<GastoActividad> gastos;
        private final RepartoActividad reparto;

        public DetalleActividad(
                List<CargoActividad> cargos,
                List<PagoActividad> pagos,
                List<GastoActividad> gastos
        ) {
            this(cargos, pagos, gastos, null);
        }

        public DetalleActividad(
                List<CargoActividad> cargos,
                List<PagoActividad> pagos,
                List<GastoActividad> gastos,
                RepartoActividad reparto
        ) {
            this.cargos = cargos;
            this.pagos = pagos;
            this.gastos = gastos;
            this.reparto = reparto;
        }

        public List<CargoActividad> getCargos() { return cargos; }
        public List<PagoActividad> getPagos() { return pagos; }
        public List<GastoActividad> getGastos() { return gastos; }
        public RepartoActividad getReparto() { return reparto; }
    }

    private final RepositorioActividades actividades;
    private final RepositorioSocios socios;
    private final GestorSesion sesion;

    public GestionarActividadesUseCase(
            RepositorioActividades actividades,
            RepositorioSocios socios,
            GestorSesion sesion
    ) {
        this.actividades = Objects.requireNonNull(actividades, "actividades no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.sesion = Objects.requireNonNull(sesion, "sesion no puede ser null");
    }

    public List<ResumenActividad> crear(
            String nombre,
            ActividadCaja.Tipo tipo,
            String descripcion,
            long fechaMillis,
            String grupo,
            ActividadCaja.AsignacionGrupo asignacionGrupo,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        return crear(nombre, tipo, descripcion, fechaMillis, grupo, asignacionGrupo,
                "0.00", ahoraEpochMillis, ahoraMonotonoMillis);
    }

    public List<ResumenActividad> crear(
            String nombre,
            ActividadCaja.Tipo tipo,
            String descripcion,
            long fechaMillis,
            String grupo,
            ActividadCaja.AsignacionGrupo asignacionGrupo,
            String precioPredeterminado,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        actividades.crear(
                actor.getNombreCaja(), nombre, tipo, descripcion, fechaMillis,
                grupo, asignacionGrupo, precioPredeterminado, actor.getId(), ahoraEpochMillis
        );
        return actividades.listarResumenPorCaja(actor.getNombreCaja());
    }

    public List<ResumenActividad> listarResumen(long ahoraMonotonoMillis) {
        Socio actor = actor(ahoraMonotonoMillis);
        return actividades.listarResumenPorCaja(actor.getNombreCaja());
    }

    public DetalleActividad obtenerDetalle(String actividadId, long ahoraMonotonoMillis) {
        actor(ahoraMonotonoMillis);
        return new DetalleActividad(
                actividades.listarCargos(actividadId),
                actividades.listarPagos(actividadId),
                actividades.listarGastos(actividadId),
                actividades.obtenerReparto(actividadId).orElse(null)
        );
    }

    public DetalleActividad registrarCargo(
            String actividadId,
            String socioId,
            String concepto,
            int cantidad,
            String precioUnitario,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        actividades.registrarCargo(
                actividadId, socioId, concepto, cantidad, precioUnitario,
                actor.getId(), ahoraEpochMillis
        );
        return obtenerDetalle(actividadId, ahoraMonotonoMillis);
    }

    public DetalleActividad registrarCargoConPago(
            String actividadId,
            String socioId,
            String concepto,
            int cantidad,
            String precioUnitario,
            String pagoInicial,
            String observacionPago,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        actividades.registrarCargoConPago(
                actividadId, socioId, concepto, cantidad, precioUnitario,
                pagoInicial, observacionPago, actor.getId(), ahoraEpochMillis
        );
        return obtenerDetalle(actividadId, ahoraMonotonoMillis);
    }

    public DetalleActividad registrarPago(
            String actividadId,
            String socioId,
            String monto,
            String observacion,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        actividades.registrarPago(
                actividadId, socioId, monto, observacion, actor.getId(), ahoraEpochMillis
        );
        return obtenerDetalle(actividadId, ahoraMonotonoMillis);
    }

    public DetalleActividad registrarGasto(
            String actividadId,
            String concepto,
            String monto,
            String pagadoPor,
            long fechaGastoMillis,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        actividades.registrarGasto(
                actividadId, concepto, monto, pagadoPor, actor.getId(), fechaGastoMillis
        );
        return obtenerDetalle(actividadId, ahoraMonotonoMillis);
    }

    public RepartoActividad aplicarReparto(
            String actividadId,
            boolean acumularCentavos,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        Socio actor = actor(ahoraMonotonoMillis);
        if (actor.getCargo() != Cargo.PRESIDENTE) {
            throw new SecurityException("Solo el presidente activo puede aplicar el reparto");
        }
        return actividades.aplicarReparto(actividadId, acumularCentavos, actor.getId(), ahoraEpochMillis);
    }

    public List<ResumenActividad> cerrar(String actividadId, long ahoraMonotonoMillis) {
        Socio actor = actor(ahoraMonotonoMillis);
        actividades.cerrar(actividadId, actor.getId());
        return actividades.listarResumenPorCaja(actor.getNombreCaja());
    }

    private Socio actor(long ahoraMonotonoMillis) {
        String socioId = sesion.obtenerSesionActiva(ahoraMonotonoMillis)
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada"))
                .getSocioId();
        Socio actor = socios.obtenerPorId(socioId)
                .orElseThrow(() -> new SecurityException("El usuario no existe o está inactivo"));
        if (!actor.esActivo() || !actor.puede(Permiso.GESTIONAR_ACTIVIDADES)) {
            throw new SecurityException("El cargo actual no puede gestionar actividades");
        }
        return actor;
    }
}
