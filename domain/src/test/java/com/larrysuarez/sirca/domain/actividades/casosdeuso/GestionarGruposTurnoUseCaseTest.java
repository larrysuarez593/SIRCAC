package com.larrysuarez.sirca.domain.actividades.casosdeuso;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion;
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;
import com.larrysuarez.sirca.domain.actividades.contratos.RepositorioGrupos;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.EstadoIntentosPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.HashPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.LimitadorIntentos;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pruebas unitarias para GestionarGruposTurnoUseCase. */
public class GestionarGruposTurnoUseCaseTest {

    @Test
    public void creaMueveYConfiguraRotacionDeGrupos() {
        FakeSociosRepo socios = new FakeSociosRepo();
        socios.agregar(new Socio("pres-1", "0801-1990-00001", "Ana", "", Cargo.PRESIDENTE,
                "Caja Sur", true, 1L, 1L, false));
        FakeGruposRepo grupos = new FakeGruposRepo();
        GestorSesion sesion = autenticar("pres-1", 10L);

        GestionarGruposTurnoUseCase useCase = new GestionarGruposTurnoUseCase(grupos, socios, sesion);
        useCase.crear("Grupo A", List.of("pres-1"), 11L);
        GestionarGruposTurnoUseCase.EstadoGrupos estado = useCase.crear("Grupo B", List.of("pres-1"), 12L);
        assertEquals(2, estado.getGrupos().size());
        assertFalse(estado.getConfiguracion().getActiva());

        estado = useCase.mover(estado.getGrupos().get(1).getId(), -1, 13L);
        assertEquals("Grupo B", estado.getGrupos().get(0).getNombre());

        estado = useCase.configurarRotacion(1_700_000_000_000L, true, 14L);
        assertTrue(estado.getConfiguracion().getActiva());
    }

    @Test
    public void rechazaUsuarioSinPermisoDeActividades() {
        FakeSociosRepo socios = new FakeSociosRepo();
        socios.agregar(new Socio("soc-1", "0801-1990-00002", "Luis", "", Cargo.COMITE_FISCALIZACION,
                "Caja Sur", true, 1L, 1L, false));
        GestorSesion sesion = autenticar("soc-1", 10L);

        GestionarGruposTurnoUseCase useCase = new GestionarGruposTurnoUseCase(
                new FakeGruposRepo(), socios, sesion);
        assertThrows(SecurityException.class, () -> useCase.crear("Grupo A", List.of("soc-1"), 11L));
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

    private static final class FakeSociosRepo implements RepositorioSocios {
        private final Map<String, Socio> datos = new HashMap<>();
        void agregar(Socio s) { datos.put(s.getId(), s); }
        @Override public Optional<Socio> obtenerPorId(String id) { return Optional.ofNullable(datos.get(id)); }
        @Override public Optional<Socio> obtenerActivoPorDniYCaja(String dni, String caja) { return Optional.empty(); }
        @Override public boolean haySociosRegistrados() { return !datos.isEmpty(); }
        @Override public Optional<Cargo> obtenerCargoActivo(String id) { return obtenerPorId(id).map(Socio::getCargo); }
        @Override public void guardar(Socio socio) { datos.put(socio.getId(), socio); }
    }

    private static final class FakeGruposRepo implements RepositorioGrupos {
        private final List<GrupoTurno> lista = new ArrayList<>();
        private ConfiguracionRotacion config = new ConfiguracionRotacion(0L, false);

        @Override public GrupoTurno crear(String caja, String nombre, List<String> socioIds) {
            GrupoTurno g = new GrupoTurno("g-" + (lista.size() + 1), nombre, lista.size() + 1, socioIds);
            lista.add(g);
            return g;
        }
        @Override public List<GrupoTurno> listar(String caja) { return new ArrayList<>(lista); }
        @Override public void actualizarIntegrantes(String caja, String grupoId, List<String> socioIds) {
            for (int i = 0; i < lista.size(); i++) {
                if (lista.get(i).getId().equals(grupoId)) {
                    GrupoTurno actual = lista.get(i);
                    lista.set(i, new GrupoTurno(actual.getId(), actual.getNombre(), actual.getOrdenRotacion(), socioIds));
                }
            }
        }
        @Override public void mover(String caja, String grupoId, int desplazamiento) {
            int idx = -1;
            for (int i = 0; i < lista.size(); i++) if (lista.get(i).getId().equals(grupoId)) idx = i;
            int nuevo = idx + desplazamiento;
            if (idx >= 0 && nuevo >= 0 && nuevo < lista.size()) Collections.swap(lista, idx, nuevo);
        }
        @Override public void configurarRotacion(String caja, long mesInicioMillis, boolean activa) {
            config = new ConfiguracionRotacion(mesInicioMillis, activa);
        }
        @Override public ConfiguracionRotacion obtenerConfiguracion(String caja) { return config; }
        @Override public GrupoTurno sugerir(String caja, long fechaMillis) {
            return lista.isEmpty() ? null : lista.get(0);
        }
    }
}
