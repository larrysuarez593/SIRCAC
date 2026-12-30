package com.larrysuarez.sirca.domain.caja.casosdeuso;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.EstadoIntentosPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.HashPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.LimitadorIntentos;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioDatosCaja;
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RegistrarCajaInicialUseCaseTest {

    private Map<String, Socio> sociosMap;
    private Map<String, String> credencialesMap;
    private Map<String, EstadoIntentosPin> intentosMap;
    private Optional<DatosCaja> datosCajaOpt;
    private boolean simularFalloGuardarSocio;
    private boolean simularFalloGuardarCaja;

    private RepositorioSocios repositorioSocios;
    private RepositorioDatosCaja repositorioDatosCaja;
    private ConfigurarPinUseCase configurarPinUseCase;
    private AutenticarPinUseCase autenticarPinUseCase;
    private RegistrarCajaInicialUseCase useCase;

    @Before
    public void setUp() {
        sociosMap = new HashMap<>();
        credencialesMap = new HashMap<>();
        intentosMap = new HashMap<>();
        datosCajaOpt = Optional.empty();
        simularFalloGuardarSocio = false;
        simularFalloGuardarCaja = false;

        repositorioSocios = new RepositorioSocios() {
            @Override
            public Optional<Socio> obtenerPorId(String id) {
                return Optional.ofNullable(sociosMap.get(id));
            }

            @Override
            public Optional<Socio> obtenerActivoPorDniYCaja(String dni, String nombreCaja) {
                for (Socio s : sociosMap.values()) {
                    if (s.esActivo() && s.getDni().equalsIgnoreCase(dni) && s.getNombreCaja().equalsIgnoreCase(nombreCaja)) {
                        return Optional.of(s);
                    }
                }
                return Optional.empty();
            }

            @Override
            public boolean haySociosRegistrados() {
                return !sociosMap.isEmpty();
            }

            @Override
            public Optional<Cargo> obtenerCargoActivo(String socioId) {
                Socio s = sociosMap.get(socioId);
                return (s != null && s.esActivo()) ? Optional.of(s.getCargo()) : Optional.empty();
            }

            @Override
            public List<Socio> listarTodos() {
                return new ArrayList<>(sociosMap.values());
            }

            @Override
            public void guardar(Socio socio) {
                if (simularFalloGuardarSocio) {
                    throw new RuntimeException("Fallo simulado al guardar socio");
                }
                sociosMap.put(socio.getId(), socio);
            }
        };

        repositorioDatosCaja = new RepositorioDatosCaja() {
            @Override
            public Optional<DatosCaja> obtener() {
                return datosCajaOpt;
            }

            @Override
            public boolean guardarSiNoExiste(DatosCaja datos) {
                if (simularFalloGuardarCaja) {
                    throw new RuntimeException("Fallo simulado al guardar caja");
                }
                if (datosCajaOpt.isPresent()) {
                    return false;
                }
                datosCajaOpt = Optional.of(datos);
                return true;
            }
        };

        RepositorioCredencialesPin credsRepo = new RepositorioCredencialesPin() {
            @Override
            public String obtenerHash(String socioId) {
                return credencialesMap.get(socioId);
            }

            @Override
            public boolean guardarHashSiNoExiste(String socioId, String hash) {
                return credencialesMap.putIfAbsent(socioId, hash) == null;
            }
        };

        AlmacenIntentosPin almacenIntentos = new AlmacenIntentosPin() {
            @Override
            public EstadoIntentosPin cargar(String socioId) {
                return intentosMap.get(socioId);
            }

            @Override
            public void guardar(String socioId, EstadoIntentosPin estado) {
                intentosMap.put(socioId, estado);
            }
        };

        HashPin hasher = new HashPin();
        LimitadorIntentos limitador = new LimitadorIntentos(almacenIntentos);
        configurarPinUseCase = new ConfigurarPinUseCase(credsRepo, hasher);
        autenticarPinUseCase = new AutenticarPinUseCase(credsRepo, hasher, limitador);

        useCase = new RegistrarCajaInicialUseCase(
                repositorioSocios,
                repositorioDatosCaja,
                configurarPinUseCase,
                autenticarPinUseCase
        );
    }

    @Test
    public void altaNormalExitosa() {
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");
        char[] pin = "4829".toCharArray();

        Socio presidente = useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pin, 1000L);

        assertNotNull(presidente);
        assertEquals(Cargo.PRESIDENTE, presidente.getCargo());
        assertTrue(datosCajaOpt.isPresent());
        assertEquals("Caja Central", datosCajaOpt.get().getNombre());
        assertTrue(repositorioSocios.haySociosRegistrados());
        assertPinLimpio(pin);
    }

    @Test
    public void falloAlGuardarPresidenteYReintento() {
        simularFalloGuardarSocio = true;
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 1000L));

        simularFalloGuardarSocio = false;
        Socio presidente = useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 2000L);
        assertNotNull(presidente);
        assertTrue(datosCajaOpt.isPresent());
        assertEquals("Caja Central", datosCajaOpt.get().getNombre());
    }

    @Test
    public void falloAlGuardarCajaYReintentoRecuperacion() {
        simularFalloGuardarCaja = true;
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");
        char[] pin = "4829".toCharArray();

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pin, 1000L));
        assertPinLimpio(pin);

        assertTrue(repositorioSocios.haySociosRegistrados());
        assertTrue(datosCajaOpt.isEmpty());

        simularFalloGuardarCaja = false;
        char[] pinRecup = "4829".toCharArray();
        Socio recuperado = useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pinRecup, 2000L);

        assertNotNull(recuperado);
        assertTrue(datosCajaOpt.isPresent());
        assertEquals("Caja Central", datosCajaOpt.get().getNombre());
        assertPinLimpio(pinRecup);
    }

    @Test
    public void falloDespuesDeGuardarSocioYReintentoCompletaCajaYSocioUnico() {
        List<String> guardarIds = new ArrayList<>();
        repositorioSocios = new RepositorioSocios() {
            @Override public Optional<Socio> obtenerPorId(String id) { return Optional.ofNullable(sociosMap.get(id)); }
            @Override public Optional<Socio> obtenerActivoPorDniYCaja(String d, String c) {
                return sociosMap.values().stream().filter(s -> s.esActivo() && s.getDni().equalsIgnoreCase(d)).findFirst();
            }
            @Override public boolean haySociosRegistrados() { return !sociosMap.isEmpty(); }
            @Override public Optional<Cargo> obtenerCargoActivo(String id) { return Optional.empty(); }
            @Override public List<Socio> listarTodos() { return new ArrayList<>(sociosMap.values()); }
            @Override public void guardar(Socio s) {
                sociosMap.put(s.getId(), s);
                guardarIds.add(s.getId());
                if (guardarIds.size() == 1) {
                    throw new RuntimeException("Fallo al encolar cambio de socio");
                }
            }
        };
        useCase = new RegistrarCajaInicialUseCase(repositorioSocios, repositorioDatosCaja, configurarPinUseCase, autenticarPinUseCase);

        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");
        char[] pin = "4829".toCharArray();

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pin, 1000L));
        assertPinLimpio(pin);

        assertTrue(repositorioSocios.haySociosRegistrados());
        assertTrue(datosCajaOpt.isEmpty());
        assertEquals(1, sociosMap.size());
        String primerId = guardarIds.get(0);

        char[] pinRetry = "4829".toCharArray();
        Socio recuperado = useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pinRetry, 2000L);

        assertNotNull(recuperado);
        assertTrue(datosCajaOpt.isPresent());
        assertEquals(1, sociosMap.size());
        assertEquals(2, guardarIds.size());
        assertEquals(primerId, guardarIds.get(1));
        assertPinLimpio(pinRetry);
    }

    @Test
    public void pinIncorrectoEnRecuperacionEsRechazado() {
        simularFalloGuardarCaja = true;
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 1000L));

        simularFalloGuardarCaja = false;
        char[] pinMal = "9284".toCharArray();
        assertThrows(IllegalArgumentException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pinMal, 2000L));
        assertPinLimpio(pinMal);
    }

    @Test
    public void bloqueoPorIntentosFallidosEnRecuperacion() {
        simularFalloGuardarCaja = true;
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 1000L));

        simularFalloGuardarCaja = false;
        char[] pinIncorrecto = "9284".toCharArray();

        for (int i = 0; i < 5; i++) {
            final int index = i;
            assertThrows(Exception.class, () ->
                    useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", pinIncorrecto, 2000L + index * 100L));
        }

        assertThrows(IllegalStateException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 3000L));
    }

    @Test
    public void dniDistintoEnRecuperacionEsRechazado() {
        simularFalloGuardarCaja = true;
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 1000L));

        simularFalloGuardarCaja = false;
        char[] pinDni = "4829".toCharArray();
        assertThrows(IllegalStateException.class, () ->
                useCase.ejecutar(datos, "0801199099999", "Juan Pérez", "98765432", pinDni, 2000L));
        assertPinLimpio(pinDni);
    }

    @Test
    public void cajaDistintaEnRecuperacionEsRechazada() {
        simularFalloGuardarCaja = true;
        DatosCaja datosOriginal = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(RuntimeException.class, () ->
                useCase.ejecutar(datosOriginal, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 1000L));

        simularFalloGuardarCaja = false;
        DatosCaja datosNueva = new DatosCaja("Caja Norte", "12345678901234", "San Pedro Sula", "98765432");
        assertThrows(IllegalStateException.class, () ->
                useCase.ejecutar(datosNueva, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 2000L));
    }

    @Test
    public void socioAdicionalEliminadoImpideRecuperacion() {
        Socio p = new Socio("p1", "0801199012345", "Juan", "", Cargo.PRESIDENTE, "Caja Central", true, 1L, 1L, false);
        Socio eliminado = new Socio("e1", "0801199054321", "Pedro", "", Cargo.SOCIO_COMUN, "Caja Central", false, 1L, 1L, true);
        sociosMap.put(p.getId(), p);
        sociosMap.put(eliminado.getId(), eliminado);

        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(IllegalStateException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan", "", "4829".toCharArray(), 2000L));
    }

    @Test
    public void presidenteInactivoImpideRecuperacion() {
        Socio p = new Socio("p1", "0801199012345", "Juan", "", Cargo.PRESIDENTE, "Caja Central", false, 1L, 1L, false);
        sociosMap.put(p.getId(), p);

        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        assertThrows(IllegalStateException.class, () ->
                useCase.ejecutar(datos, "0801199012345", "Juan", "", "4829".toCharArray(), 2000L));
    }

    @Test
    public void altaYaCompletaEsRechazada() {
        DatosCaja datos = new DatosCaja("Caja Central", "12345678901234", "Tegucigalpa", "98765432");

        useCase.ejecutar(datos, "0801199012345", "Juan Pérez", "98765432", "4829".toCharArray(), 1000L);

        assertThrows(IllegalStateException.class, () ->
                useCase.ejecutar(datos, "0801199099999", "Otro", "12345678", "4829".toCharArray(), 2000L));
    }

    private void assertPinLimpio(char[] pin) {
        for (char c : pin) {
            assertEquals('\0', c);
        }
    }
}
