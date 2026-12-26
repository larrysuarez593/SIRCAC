package com.larrysuarez.sirca.domain.actividades.casosdeuso;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja;
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.DistribucionActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoSocioActividad;
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioActividades;
import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.EstadoIntentosPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.HashPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.LimitadorIntentos;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pruebas de integración en memoria para el caso de uso de actividades de caja. */
public class GestionarActividadesUseCaseTest {

    @Test
    public void flujoCompletoConPrecioPredeterminadoPagoParcialYReparto() {
        FakeSociosRepo sociosRepo = new FakeSociosRepo();
        Socio presidente = crearSocio("pres-1", "0801-1990-00001", "Ana", Cargo.PRESIDENTE);
        Socio socio1 = crearSocio("soc-1", "0801-1991-00002", "Luis", Cargo.SOCIO_COMUN);
        Socio socio2 = crearSocio("soc-2", "0801-1992-00003", "María", Cargo.SOCIO_COMUN);
        sociosRepo.agregar(presidente, socio1, socio2);

        FakeActividadesRepo actRepo = new FakeActividadesRepo(sociosRepo);
        GestorSesion sesion = autenticar("pres-1", 100L);
        GestionarActividadesUseCase useCase = new GestionarActividadesUseCase(actRepo, sociosRepo, sesion);

        List<ResumenActividad> resumenes = useCase.crear(
                "Almuerzo comunitario", ActividadCaja.Tipo.COMIDA, "Venta de platos",
                1_700_000_000_000L, "Grupo A", ActividadCaja.AsignacionGrupo.MANUAL,
                "100.00", 1_700_000_000_000L, 100L);
        assertEquals(1, resumenes.size());
        String actividadId = resumenes.get(0).getActividad().getId();
        assertEquals("100.00", resumenes.get(0).getActividad().getPrecioPredeterminado());

        useCase.registrarCargoConPago(actividadId, "soc-1", "Plato", 15, "100.00",
                "200.00", "Abono inicial", 1_700_000_001_000L, 101L);
        useCase.registrarCargoConPago(actividadId, "soc-2", "Plato", 15, "100.00",
                "500.00", "Abono inicial", 1_700_000_002_000L, 102L);
        useCase.registrarGasto(actividadId, "Insumos", "1000.00", "Ana",
                1_700_000_003_000L, 103L);

        assertThrows(IllegalStateException.class,
                () -> useCase.aplicarReparto(actividadId, false, 1_700_000_004_000L, 104L));

        useCase.cerrar(actividadId, 104L);
        RepartoActividad reparto = useCase.aplicarReparto(actividadId, false, 1_700_000_004_000L, 105L);
        assertNotNull(reparto);
        assertEquals(Dinero.de("2000.00"), reparto.totalCompensado());
        assertEquals(Dinero.de("300.00"), reparto.porSocio("soc-1").get().getSaldoPendiente());
        assertEquals(Dinero.de("0.00"), reparto.porSocio("soc-2").get().getSaldoPendiente());

        ResumenActividad resumenTrasReparto = useCase.listarResumen(105L).get(0);
        assertEquals("3000.00", resumenTrasReparto.getTotalCargos());
        assertEquals("700.00", resumenTrasReparto.getTotalRecibido());
        assertEquals("2000.00", resumenTrasReparto.getTotalCompensado());
        assertEquals("300.00", resumenTrasReparto.getPendiente());
        assertEquals("2000.00", resumenTrasReparto.getResultadoNeto());

        useCase.registrarPago(actividadId, "soc-1", "300.00", "Liquidación", 1_700_000_005_000L, 106L);
        ResumenActividad resumenFinal = useCase.listarResumen(107L).get(0);
        assertEquals("1000.00", resumenFinal.getTotalRecibido());
        assertEquals("0.00", resumenFinal.getPendiente());
    }

    @Test
    public void soloPresidentePuedeAplicarRepartoYControlaPermisos() {
        FakeSociosRepo sociosRepo = new FakeSociosRepo();
        Socio tesorero = crearSocio("tes-1", "0801-1990-00010", "Carlos", Cargo.TESORERO);
        Socio comun = crearSocio("com-1", "0801-1990-00011", "Pedro", Cargo.SOCIO_COMUN);
        sociosRepo.agregar(tesorero, comun);

        FakeActividadesRepo actRepo = new FakeActividadesRepo(sociosRepo);
        GestionarActividadesUseCase comoComun = new GestionarActividadesUseCase(
                actRepo, sociosRepo, autenticar("com-1", 100L));
        assertThrows(SecurityException.class, () -> comoComun.listarResumen(101L));

        GestionarActividadesUseCase comoTesorero = new GestionarActividadesUseCase(
                actRepo, sociosRepo, autenticar("tes-1", 100L));
        String actividadId = comoTesorero.crear("Rifa", ActividadCaja.Tipo.RIFA, "",
                1_700_000_000_000L, "Grupo 1", ActividadCaja.AsignacionGrupo.MANUAL,
                "50.00", 1_700_000_000_000L, 100L).get(0).getActividad().getId();
        assertThrows(SecurityException.class,
                () -> comoTesorero.aplicarReparto(actividadId, false, 1_700_000_001_000L, 101L));

        comoTesorero.cerrar(actividadId, 102L);
        assertEquals(ActividadCaja.Estado.CERRADA,
                comoTesorero.listarResumen(103L).get(0).getActividad().getEstado());
    }

    private static GestorSesion autenticar(String socioId, long ahora) {
        Map<String, String> hashes = new HashMap<>();
        RepositorioCredencialesPin creds = new RepositorioCredencialesPin() {
            @Override public String obtenerHash(String id) { return hashes.get(id); }
            @Override public boolean guardarHashSiNoExiste(String id, String hash) {
                return hashes.putIfAbsent(id, hash) == null;
            }
        };
        Map<String, EstadoIntentosPin> intentos = new HashMap<>();
        AlmacenIntentosPin almacen = new AlmacenIntentosPin() {
            @Override public EstadoIntentosPin cargar(String id) { return intentos.get(id); }
            @Override public void guardar(String id, EstadoIntentosPin estado) { intentos.put(id, estado); }
        };
        HashPin hasher = new HashPin();
        new ConfigurarPinUseCase(creds, hasher).ejecutar(socioId, "4829".toCharArray());
        AutenticarPinUseCase auth = new AutenticarPinUseCase(creds, hasher, new LimitadorIntentos(almacen));
        GestorSesion sesion = new GestorSesion();
        sesion.iniciar(auth.ejecutar(socioId, "4829".toCharArray(), ahora), ahora);
        return sesion;
    }

    private static Socio crearSocio(String id, String dni, String nombre, Cargo cargo) {
        return new Socio(id, dni, nombre, "", cargo, "Caja Norte", true, 1L, 1L, false);
    }

    private static final class FakeSociosRepo implements RepositorioSocios {
        private final Map<String, Socio> porId = new HashMap<>();

        void agregar(Socio... lista) {
            for (Socio s : lista) porId.put(s.getId(), s);
        }

        @Override public Optional<Socio> obtenerPorId(String socioId) {
            return Optional.ofNullable(porId.get(socioId));
        }
        @Override public Optional<Socio> obtenerActivoPorDniYCaja(String dni, String caja) {
            return Optional.empty();
        }
        @Override public boolean haySociosRegistrados() { return !porId.isEmpty(); }
        @Override public Optional<Cargo> obtenerCargoActivo(String socioId) {
            return obtenerPorId(socioId).map(Socio::getCargo);
        }
        @Override public void guardar(Socio socio) { porId.put(socio.getId(), socio); }
        @Override public List<Socio> listarPorCaja(String nombreCaja) {
            return new ArrayList<>(porId.values());
        }
    }

    private static final class FakeActividadesRepo implements RepositorioActividades {
        private final FakeSociosRepo socios;
        private final Map<String, ActividadCaja> actividades = new HashMap<>();
        private final Map<String, List<CargoActividad>> cargos = new HashMap<>();
        private final Map<String, List<PagoActividad>> pagos = new HashMap<>();
        private final Map<String, List<GastoActividad>> gastos = new HashMap<>();
        private final Map<String, RepartoActividad> repartos = new HashMap<>();
        private int seq = 1;

        FakeActividadesRepo(FakeSociosRepo socios) { this.socios = socios; }

        @Override
        public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                String descripcion, long fechaMillis, String grupo, String creadoPor, long ahoraMillis) {
            return crear(caja, nombre, tipo, descripcion, fechaMillis, grupo,
                    ActividadCaja.AsignacionGrupo.MANUAL, "0.00", creadoPor, ahoraMillis);
        }

        @Override
        public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                String descripcion, long fechaMillis, String grupo,
                ActividadCaja.AsignacionGrupo asignacionGrupo, String creadoPor, long ahoraMillis) {
            return crear(caja, nombre, tipo, descripcion, fechaMillis, grupo,
                    asignacionGrupo, "0.00", creadoPor, ahoraMillis);
        }

        @Override
        public ActividadCaja crear(String caja, String nombre, ActividadCaja.Tipo tipo,
                String descripcion, long fechaMillis, String grupo,
                ActividadCaja.AsignacionGrupo asignacionGrupo, String precioPredeterminado,
                String creadoPor, long ahoraMillis) {
            String id = "act-" + (seq++);
            ActividadCaja act = new ActividadCaja(id, caja, nombre, tipo, descripcion, fechaMillis,
                    grupo, asignacionGrupo, ActividadCaja.Estado.ABIERTA, creadoPor,
                    ahoraMillis, precioPredeterminado);
            actividades.put(id, act);
            cargos.put(id, new ArrayList<>());
            pagos.put(id, new ArrayList<>());
            gastos.put(id, new ArrayList<>());
            return act;
        }

        @Override public List<ActividadCaja> listarPorCaja(String caja) {
            return new ArrayList<>(actividades.values());
        }
        @Override public List<CargoActividad> listarCargos(String id) { return cargos.get(id); }
        @Override public List<PagoActividad> listarPagos(String id) { return pagos.get(id); }
        @Override public List<GastoActividad> listarGastos(String id) { return gastos.get(id); }

        @Override
        public List<ResumenActividad> listarResumenPorCaja(String caja) {
            List<ResumenActividad> out = new ArrayList<>();
            for (ActividadCaja a : actividades.values()) {
                Dinero tc = Dinero.de("0.00");
                for (CargoActividad c : cargos.get(a.getId())) tc = tc.sumar(Dinero.de(c.getMonto()));
                Dinero tp = Dinero.de("0.00");
                for (PagoActividad p : pagos.get(a.getId())) tp = tp.sumar(Dinero.de(p.getMonto()));
                Dinero tg = Dinero.de("0.00");
                for (GastoActividad g : gastos.get(a.getId())) tg = tg.sumar(Dinero.de(g.getMonto()));
                RepartoActividad rep = repartos.get(a.getId());
                Dinero comp = rep == null ? Dinero.de("0.00") : rep.totalCompensado();
                Dinero pend = tc.restar(tp).restar(comp);
                out.add(new ResumenActividad(a, tc.toString(), tp.toString(),
                        pend.toString(), tg.toString(), tc.restar(tg).toString(), comp.toString()));
            }
            return out;
        }

        @Override
        public void registrarGasto(String id, String concepto, String monto,
                String pagadoPor, String registradoPor, long fechaMillis) {
            gastos.get(id).add(new GastoActividad("g-" + (seq++), id, concepto, monto,
                    pagadoPor, registradoPor, fechaMillis));
        }

        @Override
        public void registrarCargo(String id, String socioId, String concepto,
                int cantidad, String precioUnitario, String registradoPor, long fechaMillis) {
            registrarCargoConPago(id, socioId, concepto, cantidad, precioUnitario,
                    null, "", registradoPor, fechaMillis);
        }

        @Override
        public void registrarCargoConPago(String id, String socioId, String concepto,
                int cantidad, String precioUnitario, String pagoInicial, String obs,
                String registradoPor, long fechaMillis) {
            String monto = Dinero.de(precioUnitario).multiplicar(BigDecimal.valueOf(cantidad)).toString();
            cargos.get(id).add(new CargoActividad("c-" + (seq++), id, socioId, concepto,
                    cantidad, precioUnitario, monto, registradoPor, fechaMillis));
            if (pagoInicial != null && !pagoInicial.trim().isEmpty()) {
                registrarPago(id, socioId, pagoInicial, obs, registradoPor, fechaMillis);
            }
        }

        @Override
        public void registrarPago(String id, String socioId, String monto,
                String obs, String registradoPor, long fechaMillis) {
            pagos.get(id).add(new PagoActividad("p-" + (seq++), id, socioId, monto,
                    obs, registradoPor, fechaMillis));
        }

        @Override
        public RepartoActividad aplicarReparto(String id, boolean acumularCentavos,
                String presidenteId, long fechaMillis) {
            if (actividades.get(id).getEstado() != ActividadCaja.Estado.CERRADA) {
                throw new IllegalStateException("Cierra la actividad antes de aplicar el reparto");
            }
            List<CargoActividad> cs = cargos.get(id);
            int totalU = cs.stream().mapToInt(CargoActividad::getCantidad).sum();
            Dinero totalC = Dinero.de("0.00");
            for (CargoActividad c : cs) totalC = totalC.sumar(Dinero.de(c.getMonto()));
            Dinero totalG = Dinero.de("0.00");
            for (GastoActividad g : gastos.get(id)) totalG = totalG.sumar(Dinero.de(g.getMonto()));
            Dinero resultado = totalC.restar(totalG);
            List<RepartoSocioActividad> items = new ArrayList<>();
            Dinero sumaP = Dinero.de("0.00");
            for (Socio s : socios.listarPorCaja("Caja Norte")) {
                int u = cs.stream().filter(c -> c.getSocioId().equals(s.getId()))
                        .mapToInt(CargoActividad::getCantidad).sum();
                if (u == 0) continue;
                Dinero cSoc = Dinero.de("0.00");
                for (CargoActividad c : cs) if (c.getSocioId().equals(s.getId())) cSoc = cSoc.sumar(Dinero.de(c.getMonto()));
                Dinero pSoc = Dinero.de("0.00");
                for (PagoActividad p : pagos.get(id)) if (p.getSocioId().equals(s.getId())) pSoc = pSoc.sumar(Dinero.de(p.getMonto()));
                DistribucionActividad d = DistribucionActividad.calcular(resultado, totalU, u, cSoc.restar(pSoc));
                items.add(new RepartoSocioActividad(s.getId(), u, d.getParticipacion(),
                        d.getDeuda(), d.getCompensado(), d.getPorRecibir(), d.getSaldoPendiente()));
                sumaP = sumaP.sumar(d.getParticipacion());
            }
            RepartoActividad rep = new RepartoActividad(id, acumularCentavos,
                    resultado.restar(sumaP), presidenteId, fechaMillis, items);
            repartos.put(id, rep);
            return rep;
        }

        @Override public Optional<RepartoActividad> obtenerReparto(String id) {
            return Optional.ofNullable(repartos.get(id));
        }

        @Override public void cerrar(String id, String actorId) {
            ActividadCaja a = actividades.get(id);
            actividades.put(id, new ActividadCaja(a.getId(), a.getNombreCaja(), a.getNombre(),
                    a.getTipo(), a.getDescripcion(), a.getFechaMillis(), a.getGrupoResponsable(),
                    a.getAsignacionGrupo(), ActividadCaja.Estado.CERRADA, a.getCreadoPor(),
                    a.getCreadoEnMillis(), a.getPrecioPredeterminado()));
        }
    }
}
