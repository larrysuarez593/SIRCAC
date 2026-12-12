package com.larrysuarez.sirca.data.local;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.ActividadCaja;
import com.larrysuarez.sirca.domain.model.CargoActividad;
import com.larrysuarez.sirca.domain.model.PagoActividad;
import com.larrysuarez.sirca.domain.model.GastoActividad;
import com.larrysuarez.sirca.domain.model.ResumenActividad;
import com.larrysuarez.sirca.domain.model.GrupoTurno;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Guarda cabeceras de actividades sin registrarlas como aportes o movimientos de préstamo. */
public final class RepositorioActividadesRoom {
    private final ActividadCajaDao dao;
    private final CargoActividadDao cargos;
    private final PagoActividadDao pagos;
    private final GastoActividadDao gastos;
    private final RepositorioGruposRoom grupos;
    private final AppDatabase db;

    public RepositorioActividadesRoom(AppDatabase db) {
        if (db == null) throw new IllegalArgumentException("db es obligatorio");
        this.db = db;
        dao = db.actividadCajaDao();
        cargos = db.cargoActividadDao();
        pagos = db.pagoActividadDao();
        gastos = db.gastoActividadDao();
        grupos = new RepositorioGruposRoom(db);
    }

    public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                               String descripcion, long fechaMillis, String grupo,
                               String creadoPor, long ahoraMillis) {
        return crear(caja, nombre, tipo, descripcion, fechaMillis, grupo,
                ActividadCaja.AsignacionGrupo.MANUAL, creadoPor, ahoraMillis);
    }

    public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                               String descripcion, long fechaMillis, String grupo,
                               ActividadCaja.AsignacionGrupo asignacionGrupo,
                               String creadoPor, long ahoraMillis) {
        if (fechaMillis <= 0L || ahoraMillis <= 0L) {
            throw new IllegalArgumentException("Las fechas de la actividad no son válidas");
        }
        ActividadCaja.AsignacionGrupo modo = requerido(asignacionGrupo, "asignacionGrupo");
        String nombreGrupo = grupo == null ? "" : grupo.trim();
        if (modo == ActividadCaja.AsignacionGrupo.ROTACION) {
            GrupoTurno sugerido = grupos.sugerir(caja, fechaMillis);
            if (sugerido == null) {
                throw new IllegalArgumentException("No hay un grupo configurado para ese turno");
            }
            nombreGrupo = sugerido.getNombre();
        }
        ActividadCaja actividad = new ActividadCaja(
                UUID.randomUUID().toString(), requerido(caja, "caja"),
                requerido(nombre, "nombre"), requerido(tipo, "tipo"),
                descripcion == null ? "" : descripcion.trim(), fechaMillis,
                nombreGrupo, modo,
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

    public List<CargoActividad> listarCargos(String actividadId) {
        List<CargoActividad> resultado = new ArrayList<>();
        for (CargoActividadEntity fila : cargos.listarPorActividad(requerido(actividadId, "actividadId"))) {
            resultado.add(new CargoActividad(fila.id, fila.actividadId, fila.socioId,
                    fila.concepto, fila.cantidad, fila.precioUnitario, fila.monto,
                    fila.registradoPor, fila.fechaMillis));
        }
        return resultado;
    }

    public List<PagoActividad> listarPagos(String actividadId) {
        List<PagoActividad> resultado = new ArrayList<>();
        for (PagoActividadEntity fila : pagos.listarPorActividad(requerido(actividadId, "actividadId"))) {
            resultado.add(new PagoActividad(fila.id, fila.actividadId, fila.socioId,
                    fila.monto, fila.observacion, fila.registradoPor, fila.fechaMillis));
        }
        return resultado;
    }

    public List<GastoActividad> listarGastos(String actividadId) {
        List<GastoActividad> resultado = new ArrayList<>();
        for (GastoActividadEntity fila : gastos.listarPorActividad(requerido(actividadId, "actividadId"))) {
            resultado.add(new GastoActividad(fila.id, fila.actividadId, fila.concepto,
                    fila.monto, fila.pagadoPor, fila.registradoPor, fila.fechaMillis));
        }
        return resultado;
    }

    public List<ResumenActividad> listarResumenPorCaja(String caja) {
        List<ResumenActividad> resultado = new ArrayList<>();
        for (ActividadCaja actividad : listarPorCaja(caja)) {
            List<String> montosCargados = new ArrayList<>();
            for (CargoActividadEntity fila : cargos.listarPorActividad(actividad.getId())) {
                montosCargados.add(fila.monto);
            }
            List<String> montosPagados = new ArrayList<>();
            for (PagoActividadEntity fila : pagos.listarPorActividad(actividad.getId())) {
                montosPagados.add(fila.monto);
            }
            Dinero totalCargos = total(montosCargados);
            Dinero totalPagos = total(montosPagados);
            Dinero totalGastos = total(gastos.montosPorActividad(actividad.getId()));
            resultado.add(new ResumenActividad(actividad, totalCargos.toString(),
                    totalPagos.toString(), totalCargos.restar(totalPagos).toString(),
                    totalGastos.toString(), totalPagos.restar(totalGastos).toString()));
        }
        return resultado;
    }

    public void registrarGasto(String actividadId, String concepto, String montoTexto,
                               String pagadoPor, String registradoPor, long fechaMillis) {
        String actividad = requerido(actividadId, "actividadId");
        String textoConcepto = requerido(concepto, "concepto");
        String persona = requerido(pagadoPor, "pagadoPor");
        String actor = requerido(registradoPor, "registradoPor");
        Dinero monto = Dinero.de(requerido(montoTexto, "monto"));
        if (!monto.esPositivo()) throw new IllegalArgumentException("El monto del gasto debe ser mayor que cero");
        if (fechaMillis <= 0L || fechaMillis > System.currentTimeMillis()) {
            throw new IllegalArgumentException("La fecha del gasto no puede ser futura");
        }
        GastoActividadEntity fila = new GastoActividadEntity();
        fila.id = UUID.randomUUID().toString();
        fila.actividadId = actividad;
        fila.concepto = textoConcepto;
        fila.monto = monto.toString();
        fila.pagadoPor = persona;
        fila.registradoPor = actor;
        fila.fechaMillis = fechaMillis;
        db.runInTransaction(() -> {
            ActividadCajaEntity cabecera = dao.obtenerPorId(actividad);
            if (cabecera == null || cabecera.estado.equals(ActividadCaja.Estado.CERRADA.name())) {
                throw new IllegalStateException("La actividad está cerrada o no existe");
            }
            validarSocio(actor, cabecera.nombreCaja);
            gastos.insertar(fila);
        });
    }

    public void registrarCargo(String actividadId, String socioId, String concepto,
                               int cantidad, String precioUnitario, String registradoPor,
                               long fechaMillis) {
        String actividad = requerido(actividadId, "actividadId");
        String socio = requerido(socioId, "socioId");
        String actor = requerido(registradoPor, "registradoPor");
        String textoConcepto = requerido(concepto, "concepto");
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        Dinero precio = Dinero.de(requerido(precioUnitario, "precioUnitario"));
        if (!precio.esPositivo()) throw new IllegalArgumentException("El precio debe ser mayor que cero");
        Dinero monto = precio.multiplicar(BigDecimal.valueOf(cantidad));
        CargoActividadEntity fila = new CargoActividadEntity();
        fila.id = UUID.randomUUID().toString();
        fila.actividadId = actividad;
        fila.socioId = socio;
        fila.concepto = textoConcepto;
        fila.cantidad = cantidad;
        fila.precioUnitario = precio.toString();
        fila.monto = monto.toString();
        fila.registradoPor = actor;
        fila.fechaMillis = fechaMillis;
        db.runInTransaction(() -> {
            validarActividadAbierta(actividad, socio, actor);
            cargos.insertar(fila);
        });
    }

    public void registrarPago(String actividadId, String socioId, String montoTexto,
                              String observacion, String registradoPor, long fechaMillis) {
        String actividad = requerido(actividadId, "actividadId");
        String socio = requerido(socioId, "socioId");
        String actor = requerido(registradoPor, "registradoPor");
        Dinero monto = Dinero.de(requerido(montoTexto, "monto"));
        if (!monto.esPositivo()) throw new IllegalArgumentException("El monto debe ser mayor que cero");
        PagoActividadEntity fila = new PagoActividadEntity();
        fila.id = UUID.randomUUID().toString();
        fila.actividadId = actividad;
        fila.socioId = socio;
        fila.monto = monto.toString();
        fila.observacion = observacion == null ? "" : observacion.trim();
        fila.registradoPor = actor;
        fila.fechaMillis = fechaMillis;
        db.runInTransaction(() -> {
            validarActividadParaPago(actividad, socio, actor);
            Dinero pendiente = total(cargos.montosPorSocio(actividad, socio))
                    .restar(total(pagos.montosPorSocio(actividad, socio)));
            if (new BigDecimal(monto.toString()).compareTo(new BigDecimal(pendiente.toString())) > 0) {
                throw new IllegalArgumentException("El pago supera el saldo pendiente del socio en esta actividad");
            }
            fila.actividadId = actividad;
            pagos.insertar(fila);
        });
    }

    private void validarActividadAbierta(String actividadId, String socioId, String actorId) {
        ActividadCajaEntity actividad = dao.obtenerPorId(actividadId);
        if (actividad == null || actividad.estado.equals(ActividadCaja.Estado.CERRADA.name())) {
            throw new IllegalStateException("La actividad está cerrada o no existe");
        }
        validarSocio(socioId, actividad.nombreCaja);
        validarSocio(actorId, actividad.nombreCaja);
    }

    private void validarActividadParaPago(String actividadId, String socioId, String actorId) {
        ActividadCajaEntity actividad = dao.obtenerPorId(actividadId);
        if (actividad == null) throw new IllegalStateException("La actividad no existe");
        SocioEntity participante = db.socioDao().obtenerPorId(socioId);
        if (participante == null || participante.eliminado
                || !participante.nombreCaja.equalsIgnoreCase(actividad.nombreCaja)) {
            throw new IllegalStateException("El socio no pertenece a esta caja");
        }
        validarSocio(actorId, actividad.nombreCaja);
    }

    private void validarSocio(String socioId, String caja) {
        SocioEntity socio = db.socioDao().obtenerPorId(socioId);
        if (socio == null || !socio.activo || socio.eliminado
                || !socio.nombreCaja.equalsIgnoreCase(caja)) {
            throw new IllegalStateException("El socio no está activo en esta caja");
        }
    }

    private static Dinero total(List<String> montos) {
        Dinero suma = Dinero.de("0.00");
        for (String monto : montos) suma = suma.sumar(Dinero.de(monto));
        return suma;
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

    private static ActividadCaja.AsignacionGrupo requerido(
            ActividadCaja.AsignacionGrupo valor, String campo
    ) {
        if (valor == null) throw new IllegalArgumentException(campo + " es obligatorio");
        return valor;
    }
}
