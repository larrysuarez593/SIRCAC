package com.larrysuarez.sirca.actividades.datos.locales;

import com.larrysuarez.sirca.data.local.AppDatabase;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja;
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.DistribucionActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno;
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoSocioActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad;
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioActividades;

import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Persistencia Room para actividades de caja separadas de aportes y préstamos. */
public final class RepositorioActividadesRoom implements RepositorioActividades {
    private final ActividadCajaDao dao;
    private final CargoActividadDao cargos;
    private final PagoActividadDao pagos;
    private final GastoActividadDao gastos;
    private final RepartoActividadDao repartos;
    private final RepositorioGruposRoom grupos;
    private final AppDatabase db;

    public RepositorioActividadesRoom(AppDatabase db) {
        if (db == null) throw new IllegalArgumentException("db es obligatorio");
        this.db = db;
        dao = db.actividadCajaDao();
        cargos = db.cargoActividadDao();
        pagos = db.pagoActividadDao();
        gastos = db.gastoActividadDao();
        repartos = db.repartoActividadDao();
        grupos = new RepositorioGruposRoom(db);
    }

    @Override
    public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                               String descripcion, long fechaMillis, String grupo,
                               String creadoPor, long ahoraMillis) {
        return crear(caja, nombre, tipo, descripcion, fechaMillis, grupo,
                ActividadCaja.AsignacionGrupo.MANUAL, creadoPor, ahoraMillis);
    }

    @Override
    public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                               String descripcion, long fechaMillis, String grupo,
                               ActividadCaja.AsignacionGrupo asignacionGrupo,
                               String creadoPor, long ahoraMillis) {
        return crear(caja, nombre, tipo, descripcion, fechaMillis, grupo, asignacionGrupo,
                "0.00", creadoPor, ahoraMillis);
    }

    @Override
    public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                               String descripcion, long fechaMillis, String grupo,
                               ActividadCaja.AsignacionGrupo asignacionGrupo,
                               String precioPredeterminado, String creadoPor, long ahoraMillis) {
        if (fechaMillis <= 0L || ahoraMillis <= 0L) {
            throw new IllegalArgumentException("Las fechas de la actividad no son válidas");
        }
        Dinero precio = Dinero.de(requerido(precioPredeterminado, "precioPredeterminado"));
        if (precio.esNegativo()) {
            throw new IllegalArgumentException("El precio predeterminado no puede ser negativo");
        }
        ActividadCaja.AsignacionGrupo modo = requerido(asignacionGrupo);
        String nombreGrupo = resolverGrupo(caja, grupo, modo, fechaMillis);
        ActividadCaja actividad = new ActividadCaja(
                UUID.randomUUID().toString(), requerido(caja, "caja"),
                requerido(nombre, "nombre"), requerido(tipo),
                descripcion == null ? "" : descripcion.trim(), fechaMillis,
                nombreGrupo, modo, ActividadCaja.Estado.ABIERTA,
                requerido(creadoPor, "creadoPor"), ahoraMillis, precio.toString());
        dao.insertar(aEntidad(actividad));
        return actividad;
    }

    private String resolverGrupo(String caja, String grupo,
            ActividadCaja.AsignacionGrupo modo, long fechaMillis) {
        if (modo != ActividadCaja.AsignacionGrupo.ROTACION) {
            return grupo == null ? "" : grupo.trim();
        }
        GrupoTurno sugerido = grupos.sugerir(caja, fechaMillis);
        if (sugerido == null) {
            throw new IllegalArgumentException("No hay un grupo configurado para ese turno");
        }
        return sugerido.getNombre();
    }

    private static ActividadCajaEntity aEntidad(ActividadCaja actividad) {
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
        fila.precioPredeterminado = actividad.getPrecioPredeterminado();
        return fila;
    }

    @Override
    public List<ActividadCaja> listarPorCaja(String caja) {
        List<ActividadCaja> resultado = new ArrayList<>();
        for (ActividadCajaEntity fila : dao.listarPorCaja(requerido(caja, "caja"))) {
            resultado.add(new ActividadCaja(
                    fila.id, fila.nombreCaja, fila.nombre,
                    ActividadCaja.Tipo.valueOf(fila.tipo), fila.descripcion, fila.fechaMillis,
                    fila.grupoResponsable, ActividadCaja.AsignacionGrupo.valueOf(fila.asignacionGrupo),
                    ActividadCaja.Estado.valueOf(fila.estado), fila.creadoPor, fila.creadoEnMillis,
                    fila.precioPredeterminado));
        }
        return resultado;
    }

    @Override
    public List<CargoActividad> listarCargos(String actividadId) {
        List<CargoActividad> resultado = new ArrayList<>();
        for (CargoActividadEntity fila : cargos.listarPorActividad(requerido(actividadId, "actividadId"))) {
            resultado.add(new CargoActividad(fila.id, fila.actividadId, fila.socioId,
                    fila.concepto, fila.cantidad, fila.precioUnitario, fila.monto,
                    fila.registradoPor, fila.fechaMillis));
        }
        return resultado;
    }

    @Override
    public List<PagoActividad> listarPagos(String actividadId) {
        List<PagoActividad> resultado = new ArrayList<>();
        for (PagoActividadEntity fila : pagos.listarPorActividad(requerido(actividadId, "actividadId"))) {
            resultado.add(new PagoActividad(fila.id, fila.actividadId, fila.socioId,
                    fila.monto, fila.observacion, fila.registradoPor, fila.fechaMillis));
        }
        return resultado;
    }

    @Override
    public List<GastoActividad> listarGastos(String actividadId) {
        List<GastoActividad> resultado = new ArrayList<>();
        for (GastoActividadEntity fila : gastos.listarPorActividad(requerido(actividadId, "actividadId"))) {
            resultado.add(new GastoActividad(fila.id, fila.actividadId, fila.concepto,
                    fila.monto, fila.pagadoPor, fila.registradoPor, fila.fechaMillis));
        }
        return resultado;
    }

    @Override
    public List<ResumenActividad> listarResumenPorCaja(String caja) {
        List<ResumenActividad> resultado = new ArrayList<>();
        for (ActividadCaja actividad : listarPorCaja(caja)) {
            resultado.add(construirResumen(actividad));
        }
        return resultado;
    }

    private ResumenActividad construirResumen(ActividadCaja actividad) {
        List<CargoActividadEntity> filasCargo = cargos.listarPorActividad(actividad.getId());
        List<PagoActividadEntity> filasPago = pagos.listarPorActividad(actividad.getId());
        Dinero totalCargos = sumarCargos(filasCargo);
        Dinero totalPagos = sumarPagos(filasPago);
        Dinero totalGastos = total(gastos.montosPorActividad(actividad.getId()));
        RepartoActividad reparto = obtenerReparto(actividad.getId()).orElse(null);
        Dinero totalCompensado = reparto == null ? Dinero.de("0.00") : reparto.totalCompensado();
        Dinero pendiente = calcularPendienteActividad(filasCargo, filasPago, reparto);
        return new ResumenActividad(actividad, totalCargos.toString(),
                totalPagos.toString(), pendiente.toString(),
                totalGastos.toString(), totalCargos.restar(totalGastos).toString(),
                totalCompensado.toString());
    }

    private Dinero calcularPendienteActividad(List<CargoActividadEntity> filasCargo,
            List<PagoActividadEntity> filasPago, RepartoActividad reparto) {
        if (reparto == null) {
            return sumarCargos(filasCargo).restar(sumarPagos(filasPago));
        }
        Set<String> socios = new LinkedHashSet<>();
        for (CargoActividadEntity c : filasCargo) socios.add(c.socioId);
        for (PagoActividadEntity p : filasPago) socios.add(p.socioId);
        for (RepartoSocioActividad r : reparto.getDesglose()) socios.add(r.getSocioId());
        Dinero totalPendiente = Dinero.de("0.00");
        for (String socioId : socios) {
            totalPendiente = totalPendiente.sumar(pendienteDeSocio(
                    filasCargo, filasPago, reparto.porSocio(socioId).orElse(null), socioId));
        }
        return totalPendiente;
    }

    private static Dinero pendienteDeSocio(List<CargoActividadEntity> filasCargo,
            List<PagoActividadEntity> filasPago, RepartoSocioActividad repartoSocio, String socioId) {
        Dinero cargosSocio = Dinero.de("0.00");
        for (CargoActividadEntity c : filasCargo) {
            if (c.socioId.equals(socioId)) cargosSocio = cargosSocio.sumar(Dinero.de(c.monto));
        }
        Dinero pagosSocio = Dinero.de("0.00");
        for (PagoActividadEntity p : filasPago) {
            if (p.socioId.equals(socioId)) pagosSocio = pagosSocio.sumar(Dinero.de(p.monto));
        }
        Dinero deuda = cargosSocio.restar(pagosSocio);
        if (repartoSocio != null) {
            deuda = deuda.sumar(repartoSocio.perdidaAsumida()).restar(repartoSocio.getCompensado());
        }
        return deuda.esNegativo() ? Dinero.de("0.00") : deuda;
    }

    /** Aplica una sola vez el reparto, compensando deudas y guardando el desglose inmutable. */
    @Override
    public RepartoActividad aplicarReparto(String actividadId, boolean acumularCentavos,
            String presidenteId, long fechaMillis) {
        String actividad = requerido(actividadId, "actividadId");
        String presidente = requerido(presidenteId, "presidenteId");
        return db.runInTransaction(() -> ejecutarReparto(actividad, acumularCentavos, presidente, fechaMillis));
    }

    private RepartoActividad ejecutarReparto(String actividad, boolean acumularCentavos,
            String presidente, long fechaMillis) {
        ActividadCajaEntity cabecera = dao.obtenerPorId(actividad);
        validarPresidente(cabecera, presidente);
        if (!ActividadCaja.Estado.CERRADA.name().equals(cabecera.estado)) {
            throw new IllegalStateException("Cierra la actividad antes de aplicar el reparto");
        }
        if (repartos.obtener(actividad) != null) {
            throw new IllegalStateException("Esta actividad ya tiene un reparto aplicado");
        }
        List<CargoActividadEntity> filas = cargos.listarPorActividad(actividad);
        int unidadesTotales = filas.stream().mapToInt(fila -> fila.cantidad).sum();
        if (unidadesTotales <= 0) throw new IllegalStateException("No hay unidades para repartir");
        Dinero resultadoRepartible = calcularResultadoRepartible(actividad, filas, acumularCentavos);
        List<RepartoSocioActividad> desglose = new ArrayList<>();
        JSONObject porSocio = new JSONObject();
        Dinero sumaParticipaciones = calcularDesglosePorSocio(
                cabecera.nombreCaja, actividad, filas, unidadesTotales,
                resultadoRepartible, desglose, porSocio);
        Dinero residuo = resultadoRepartible.restar(sumaParticipaciones);
        RepartoActividadEntity entidad = crearEntidadReparto(
                actividad, acumularCentavos, residuo, porSocio, presidente, fechaMillis);
        repartos.insertar(entidad);
        return new RepartoActividad(actividad, acumularCentavos, residuo, presidente, fechaMillis, desglose);
    }

    private void validarPresidente(ActividadCajaEntity cabecera, String presidente) {
        SocioEntity actor = db.socioDao().obtenerPorId(presidente);
        if (cabecera == null) throw new IllegalStateException("La actividad no existe");
        if (actor == null || !actor.activo || actor.eliminado
                || !"PRESIDENTE".equals(actor.cargo)
                || !actor.nombreCaja.equalsIgnoreCase(cabecera.nombreCaja)) {
            throw new SecurityException("Solo el presidente activo puede aplicar el reparto");
        }
    }

    private Dinero calcularResultadoRepartible(String actividad,
            List<CargoActividadEntity> filas, boolean acumularCentavos) {
        Dinero resultado = sumarCargos(filas).restar(total(gastos.montosPorActividad(actividad)));
        if (acumularCentavos) {
            resultado = resultado.sumar(total(repartos.residuosAcumulados()));
            repartos.marcarResiduosAcumuladosComoConsumidos();
        }
        return resultado;
    }

    private Dinero calcularDesglosePorSocio(String caja, String actividad,
            List<CargoActividadEntity> filas, int unidadesTotales, Dinero resultadoRepartible,
            List<RepartoSocioActividad> desglose, JSONObject porSocio) {
        Dinero sumaParticipaciones = Dinero.de("0.00");
        for (SocioEntity socio : db.socioDao().listarPorCaja(caja)) {
            int unidades = filas.stream().filter(fila -> fila.socioId.equals(socio.id))
                    .mapToInt(fila -> fila.cantidad).sum();
            if (unidades == 0) continue;
            Dinero deuda = total(cargos.montosPorSocio(actividad, socio.id))
                    .restar(total(pagos.montosPorSocio(actividad, socio.id)));
            DistribucionActividad parte = DistribucionActividad.calcular(
                    resultadoRepartible, unidadesTotales, unidades, deuda);
            desglose.add(new RepartoSocioActividad(socio.id, unidades, parte.getParticipacion(),
                    parte.getDeuda(), parte.getCompensado(), parte.getPorRecibir(), parte.getSaldoPendiente()));
            guardarSocioJson(porSocio, socio.id, parte);
            sumaParticipaciones = sumaParticipaciones.sumar(parte.getParticipacion());
        }
        return sumaParticipaciones;
    }

    private static void guardarSocioJson(JSONObject porSocio, String socioId, DistribucionActividad parte) {
        try {
            porSocio.put(socioId, new JSONObject()
                    .put("unidades", parte.getUnidades())
                    .put("participacion", parte.getParticipacion().toString())
                    .put("deuda", parte.getDeuda().toString())
                    .put("compensado", parte.getCompensado().toString())
                    .put("porRecibir", parte.getPorRecibir().toString())
                    .put("saldoPendiente", parte.getSaldoPendiente().toString()));
        } catch (JSONException exception) {
            throw new IllegalStateException("No se pudo serializar el reparto", exception);
        }
    }

    private static RepartoActividadEntity crearEntidadReparto(String actividad,
            boolean acumularCentavos, Dinero residuo, JSONObject porSocio,
            String presidente, long fechaMillis) {
        RepartoActividadEntity reparto = new RepartoActividadEntity();
        reparto.actividadId = actividad;
        reparto.modoCentavos = acumularCentavos ? "ACUMULAR" : "SOBRANTE_ACTIVIDAD";
        reparto.residuo = residuo.toString();
        reparto.desgloseJson = porSocio.toString();
        reparto.aplicadoPor = presidente;
        reparto.fechaMillis = fechaMillis;
        reparto.residuoConsumido = false;
        return reparto;
    }

    @Override
    public Optional<RepartoActividad> obtenerReparto(String actividadId) {
        RepartoActividadEntity entidad = repartos.obtener(requerido(actividadId, "actividadId"));
        if (entidad == null) return Optional.empty();
        return Optional.of(parsearReparto(entidad));
    }

    private static RepartoActividad parsearReparto(RepartoActividadEntity entidad) {
        List<RepartoSocioActividad> desglose = new ArrayList<>();
        try {
            JSONObject raiz = new JSONObject(entidad.desgloseJson);
            Iterator<String> keys = raiz.keys();
            while (keys.hasNext()) {
                String socioId = keys.next();
                JSONObject item = raiz.getJSONObject(socioId);
                Dinero compensado = Dinero.de(item.getString("compensado"));
                Dinero saldoPendiente = Dinero.de(item.getString("saldoPendiente"));
                Dinero deuda = item.has("deuda")
                        ? Dinero.de(item.getString("deuda"))
                        : compensado.sumar(saldoPendiente);
                desglose.add(new RepartoSocioActividad(
                        socioId,
                        item.getInt("unidades"),
                        Dinero.de(item.getString("participacion")),
                        deuda,
                        compensado,
                        Dinero.de(item.getString("porRecibir")),
                        saldoPendiente));
            }
        } catch (JSONException exception) {
            throw new IllegalStateException("No se pudo leer el reparto guardado", exception);
        }
        return new RepartoActividad(
                entidad.actividadId,
                "ACUMULAR".equals(entidad.modoCentavos),
                Dinero.de(entidad.residuo),
                entidad.aplicadoPor,
                entidad.fechaMillis,
                desglose);
    }

    @Override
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
        GastoActividadEntity fila = crearEntidadGasto(actividad, textoConcepto, monto, persona, actor, fechaMillis);
        db.runInTransaction(() -> {
            ActividadCajaEntity cabecera = dao.obtenerPorId(actividad);
            if (cabecera == null || cabecera.estado.equals(ActividadCaja.Estado.CERRADA.name())) {
                throw new IllegalStateException("La actividad está cerrada o no existe");
            }
            validarSinReparto(actividad);
            validarSocio(actor, cabecera.nombreCaja);
            gastos.insertar(fila);
        });
    }

    private static GastoActividadEntity crearEntidadGasto(String actividad, String concepto,
            Dinero monto, String persona, String actor, long fechaMillis) {
        GastoActividadEntity fila = new GastoActividadEntity();
        fila.id = UUID.randomUUID().toString();
        fila.actividadId = actividad;
        fila.concepto = concepto;
        fila.monto = monto.toString();
        fila.pagadoPor = persona;
        fila.registradoPor = actor;
        fila.fechaMillis = fechaMillis;
        return fila;
    }

    @Override
    public void registrarCargo(String actividadId, String socioId, String concepto,
                               int cantidad, String precioUnitario, String registradoPor,
                               long fechaMillis) {
        registrarCargoConPago(actividadId, socioId, concepto, cantidad, precioUnitario,
                null, "", registradoPor, fechaMillis);
    }

    @Override
    public void registrarCargoConPago(String actividadId, String socioId, String concepto,
                                      int cantidad, String precioUnitario, String pagoInicial,
                                      String observacionPago, String registradoPor, long fechaMillis) {
        String actividad = requerido(actividadId, "actividadId");
        String socio = requerido(socioId, "socioId");
        String actor = requerido(registradoPor, "registradoPor");
        String textoConcepto = requerido(concepto, "concepto");
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        Dinero precio = Dinero.de(requerido(precioUnitario, "precioUnitario"));
        if (!precio.esPositivo()) throw new IllegalArgumentException("El precio debe ser mayor que cero");
        Dinero montoCargo = precio.multiplicar(BigDecimal.valueOf(cantidad));
        Dinero abonoInicial = parsearPagoInicialOpcional(pagoInicial, montoCargo);
        CargoActividadEntity filaCargo = crearEntidadCargo(
                actividad, socio, textoConcepto, cantidad, precio, montoCargo, actor, fechaMillis);
        db.runInTransaction(() -> {
            validarActividadAbierta(actividad, socio, actor);
            cargos.insertar(filaCargo);
            if (abonoInicial != null && abonoInicial.esPositivo()) {
                pagos.insertar(crearEntidadPago(actividad, socio, abonoInicial,
                        observacionPago, actor, fechaMillis));
            }
        });
    }

    private static Dinero parsearPagoInicialOpcional(String pagoInicial, Dinero montoCargo) {
        if (pagoInicial == null || pagoInicial.trim().isEmpty()) return null;
        Dinero abono = Dinero.de(pagoInicial.trim());
        if (abono.esNegativo()) throw new IllegalArgumentException("El pago inicial no puede ser negativo");
        if (abono.restar(montoCargo).esPositivo()) {
            throw new IllegalArgumentException("El pago inicial supera el total del cargo");
        }
        return abono;
    }

    private static CargoActividadEntity crearEntidadCargo(String actividad, String socio,
            String concepto, int cantidad, Dinero precio, Dinero monto,
            String actor, long fechaMillis) {
        CargoActividadEntity fila = new CargoActividadEntity();
        fila.id = UUID.randomUUID().toString();
        fila.actividadId = actividad;
        fila.socioId = socio;
        fila.concepto = concepto;
        fila.cantidad = cantidad;
        fila.precioUnitario = precio.toString();
        fila.monto = monto.toString();
        fila.registradoPor = actor;
        fila.fechaMillis = fechaMillis;
        return fila;
    }

    @Override
    public void registrarPago(String actividadId, String socioId, String montoTexto,
                              String observacion, String registradoPor, long fechaMillis) {
        String actividad = requerido(actividadId, "actividadId");
        String socio = requerido(socioId, "socioId");
        String actor = requerido(registradoPor, "registradoPor");
        Dinero monto = Dinero.de(requerido(montoTexto, "monto"));
        if (!monto.esPositivo()) throw new IllegalArgumentException("El monto debe ser mayor que cero");
        PagoActividadEntity fila = crearEntidadPago(actividad, socio, monto, observacion, actor, fechaMillis);
        db.runInTransaction(() -> {
            validarActividadParaPago(actividad, socio, actor);
            Dinero pendiente = pendienteActualSocio(actividad, socio);
            if (monto.restar(pendiente).esPositivo()) {
                throw new IllegalArgumentException("El pago supera el saldo pendiente del socio en esta actividad");
            }
            pagos.insertar(fila);
        });
    }

    private Dinero pendienteActualSocio(String actividad, String socio) {
        Dinero deudaBase = total(cargos.montosPorSocio(actividad, socio))
                .restar(total(pagos.montosPorSocio(actividad, socio)));
        RepartoActividad reparto = obtenerReparto(actividad).orElse(null);
        if (reparto == null) return deudaBase;
        RepartoSocioActividad r = reparto.porSocio(socio).orElse(null);
        if (r == null) return deudaBase;
        Dinero ajustada = deudaBase.sumar(r.perdidaAsumida()).restar(r.getCompensado());
        return ajustada.esNegativo() ? Dinero.de("0.00") : ajustada;
    }

    private static PagoActividadEntity crearEntidadPago(String actividad, String socio,
            Dinero monto, String observacion, String actor, long fechaMillis) {
        PagoActividadEntity fila = new PagoActividadEntity();
        fila.id = UUID.randomUUID().toString();
        fila.actividadId = actividad;
        fila.socioId = socio;
        fila.monto = monto.toString();
        fila.observacion = observacion == null ? "" : observacion.trim();
        fila.registradoPor = actor;
        fila.fechaMillis = fechaMillis;
        return fila;
    }

    @Override
    public void cerrar(String actividadId, String actorId) {
        String actividad = requerido(actividadId, "actividadId");
        String actor = requerido(actorId, "actorId");
        db.runInTransaction(() -> {
            ActividadCajaEntity cabecera = dao.obtenerPorId(actividad);
            if (cabecera == null) throw new IllegalStateException("La actividad no existe");
            if (ActividadCaja.Estado.CERRADA.name().equals(cabecera.estado)) {
                throw new IllegalStateException("La actividad ya está cerrada");
            }
            validarSocio(actor, cabecera.nombreCaja);
            dao.actualizarEstado(actividad, ActividadCaja.Estado.CERRADA.name());
        });
    }

    private void validarActividadAbierta(String actividadId, String socioId, String actorId) {
        ActividadCajaEntity actividad = dao.obtenerPorId(actividadId);
        if (actividad == null || actividad.estado.equals(ActividadCaja.Estado.CERRADA.name())) {
            throw new IllegalStateException("La actividad está cerrada o no existe");
        }
        validarSinReparto(actividadId);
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

    private void validarSinReparto(String actividadId) {
        if (repartos.obtener(actividadId) != null) {
            throw new IllegalStateException("El reparto ya fue aplicado; no se permiten más cambios");
        }
    }

    private void validarSocio(String socioId, String caja) {
        SocioEntity socio = db.socioDao().obtenerPorId(socioId);
        if (socio == null || !socio.activo || socio.eliminado
                || !socio.nombreCaja.equalsIgnoreCase(caja)) {
            throw new IllegalStateException("El socio no está activo en esta caja");
        }
    }

    private static Dinero sumarCargos(List<CargoActividadEntity> filas) {
        Dinero suma = Dinero.de("0.00");
        for (CargoActividadEntity fila : filas) suma = suma.sumar(Dinero.de(fila.monto));
        return suma;
    }

    private static Dinero sumarPagos(List<PagoActividadEntity> filas) {
        Dinero suma = Dinero.de("0.00");
        for (PagoActividadEntity fila : filas) suma = suma.sumar(Dinero.de(fila.monto));
        return suma;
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

    private static ActividadCaja.Tipo requerido(ActividadCaja.Tipo valor) {
        if (valor == null) throw new IllegalArgumentException("tipo es obligatorio");
        return valor;
    }

    private static ActividadCaja.AsignacionGrupo requerido(ActividadCaja.AsignacionGrupo valor) {
        if (valor == null) throw new IllegalArgumentException("asignacionGrupo es obligatorio");
        return valor;
    }
}
