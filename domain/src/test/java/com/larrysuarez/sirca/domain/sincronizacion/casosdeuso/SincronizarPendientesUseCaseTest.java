package com.larrysuarez.sirca.domain.sincronizacion.casosdeuso;

import static org.junit.Assert.assertEquals;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoCambioSync;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoDispositivo;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.ResultadoEmparejamiento;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.RepositorioSincronizacion;
import com.larrysuarez.sirca.domain.acceso.seguridad.AlmacenTokenDispositivo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.Test;

public class SincronizarPendientesUseCaseTest {

    @Test
    public void sinTokenNoEnviaCambios() {
        RepoMemoria repo = new RepoMemoria();
        repo.encolarCambio(new CambioPendiente("c1", "socio", "s1", 1L, 100L, false, "{}", EstadoCambioSync.PENDIENTE, null));
        AlmacenMemoria almacen = new AlmacenMemoria(null);
        ClienteFalso cliente = new ClienteFalso();

        SincronizarPendientesUseCase useCase = new SincronizarPendientesUseCase(
                repo, almacen, cliente, new ProcesarAcuseSyncUseCase(repo));

        assertEquals(0, useCase.ejecutar());
        assertEquals(1, repo.contarPendientes());
    }

    @Test
    public void conTokenEnviaPendientesYProcesaAcuses() {
        RepoMemoria repo = new RepoMemoria();
        repo.encolarCambio(new CambioPendiente("c1", "socio", "s1", 1L, 100L, false, "{}", EstadoCambioSync.PENDIENTE, null));
        repo.encolarCambio(new CambioPendiente("c2", "socio", "s2", 1L, 101L, false, "{}", EstadoCambioSync.PENDIENTE, null));
        AlmacenMemoria almacen = new AlmacenMemoria("token-123");
        ClienteFalso cliente = new ClienteFalso();

        SincronizarPendientesUseCase useCase = new SincronizarPendientesUseCase(
                repo, almacen, cliente, new ProcesarAcuseSyncUseCase(repo));

        assertEquals(2, useCase.ejecutar());
        assertEquals(0, repo.contarPendientes());
    }

    private static class AlmacenMemoria implements AlmacenTokenDispositivo {
        private String token;

        AlmacenMemoria(String token) {
            this.token = token;
        }

        @Override public String obtenerOGenerarIdInstalacion() { return "inst-1"; }
        @Override public void guardarToken(String token) { this.token = token; }
        @Override public Optional<String> obtenerToken() { return Optional.ofNullable(token); }
        @Override public void limpiarToken() { this.token = null; }
    }

    private static class ClienteFalso implements ClienteSincronizacionRemota {
        private static final String TOKEN_DEMO = "a".repeat(64);

        @Override
        public ResultadoEmparejamiento canjearCodigoEmparejamiento(String codigo, String id) {
            return new ResultadoEmparejamiento(TOKEN_DEMO, EstadoDispositivo.PENDIENTE, null);
        }

        @Override
        public ResultadoEmparejamiento solicitarVinculacionPorSesion(
                String jwtSesion,
                String tokenDispositivoAutorizante,
                String cajaId,
                String idInstalacion
        ) {
            return new ResultadoEmparejamiento(TOKEN_DEMO, EstadoDispositivo.PENDIENTE, "disp-1");
        }

        @Override
        public List<AcuseCambio> enviarCambios(String token, List<CambioPendiente> cambios) {
            List<AcuseCambio> acuses = new ArrayList<>();
            for (CambioPendiente c : cambios) {
                acuses.add(new AcuseCambio(c.getCambioId(), true, null));
            }
            return acuses;
        }

        @Override
        public ResultadoPull obtenerCambios(String token, String cursorActual) {
            return new ResultadoPull(cursorActual, Collections.emptyList());
        }
    }

    private static class RepoMemoria implements RepositorioSincronizacion {
        private final Map<String, CambioPendiente> mapa = new LinkedHashMap<>();

        @Override public void encolarCambio(CambioPendiente c) { mapa.put(c.getCambioId(), c); }

        @Override
        public List<CambioPendiente> obtenerPendientes(int limite) {
            List<CambioPendiente> out = new ArrayList<>();
            for (CambioPendiente c : mapa.values()) {
                if (c.getEstado() == EstadoCambioSync.PENDIENTE) {
                    out.add(c);
                    if (out.size() >= limite) break;
                }
            }
            return out;
        }

        @Override
        public void marcarSincronizado(String cambioId) {
            CambioPendiente c = mapa.get(cambioId);
            if (c != null) {
                mapa.put(cambioId, new CambioPendiente(c.getCambioId(), c.getEntidad(), c.getEntidadId(),
                        c.getVersionLocal(), c.getRegistradoEn(), c.isEliminado(), c.getDatosJson(),
                        EstadoCambioSync.SINCRONIZADO, null));
            }
        }

        @Override
        public void marcarConflicto(String cambioId, String codigo) {
            CambioPendiente c = mapa.get(cambioId);
            if (c != null) {
                mapa.put(cambioId, new CambioPendiente(c.getCambioId(), c.getEntidad(), c.getEntidadId(),
                        c.getVersionLocal(), c.getRegistradoEn(), c.isEliminado(), c.getDatosJson(),
                        EstadoCambioSync.CONFLICTO, codigo));
            }
        }

        @Override
        public int contarPendientes() {
            int n = 0;
            for (CambioPendiente c : mapa.values()) {
                if (c.getEstado() == EstadoCambioSync.PENDIENTE) n++;
            }
            return n;
        }
    }
}
