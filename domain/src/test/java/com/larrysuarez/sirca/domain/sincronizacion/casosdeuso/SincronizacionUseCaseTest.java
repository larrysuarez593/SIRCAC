package com.larrysuarez.sirca.domain.sincronizacion.casosdeuso;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoCambioSync;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.RepositorioSincronizacion;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class SincronizacionUseCaseTest {

    @Test
    public void encolarCambioGeneraUuidYEstadoPendiente() {
        RepositorioSincronizacionMemoria repo = new RepositorioSincronizacionMemoria();
        EncolarCambioSyncUseCase useCase = new EncolarCambioSyncUseCase(repo);

        CambioPendiente cambio = useCase.ejecutar("aporte", "ap-1", 1L, 1000L, false, "{\"monto\":500}");

        assertNotNull(cambio.getCambioId());
        assertFalse(cambio.getCambioId().isEmpty());
        assertEquals("aporte", cambio.getEntidad());
        assertEquals("ap-1", cambio.getEntidadId());
        assertEquals(EstadoCambioSync.PENDIENTE, cambio.getEstado());
        assertNull(cambio.getCodigoConflicto());
        assertEquals(1, repo.contarPendientes());
    }

    @Test(expected = IllegalArgumentException.class)
    public void encolarCambioRechazaEntidadVacia() {
        RepositorioSincronizacionMemoria repo = new RepositorioSincronizacionMemoria();
        EncolarCambioSyncUseCase useCase = new EncolarCambioSyncUseCase(repo);
        useCase.ejecutar("  ", "ap-1", 1L, 1000L, false, "{}");
    }

    @Test
    public void procesarAcuseAceptadoMarcaSincronizado() {
        RepositorioSincronizacionMemoria repo = new RepositorioSincronizacionMemoria();
        EncolarCambioSyncUseCase encolar = new EncolarCambioSyncUseCase(repo);
        ProcesarAcuseSyncUseCase procesar = new ProcesarAcuseSyncUseCase(repo);

        CambioPendiente cambio = encolar.ejecutar("socio", "soc-1", 1L, 2000L, false, "{}");
        procesar.ejecutar(cambio.getCambioId(), true, null);

        assertEquals(0, repo.contarPendientes());
        assertEquals(EstadoCambioSync.SINCRONIZADO, repo.obtener(cambio.getCambioId()).getEstado());
    }

    @Test
    public void procesarAcuseRechazadoMarcaConflictoConCodigo() {
        RepositorioSincronizacionMemoria repo = new RepositorioSincronizacionMemoria();
        EncolarCambioSyncUseCase encolar = new EncolarCambioSyncUseCase(repo);
        ProcesarAcuseSyncUseCase procesar = new ProcesarAcuseSyncUseCase(repo);

        CambioPendiente cambio = encolar.ejecutar("prestamo", "pr-1", 2L, 3000L, false, "{}");
        procesar.ejecutar(cambio.getCambioId(), false, "VERSION_OBSOLETA");

        CambioPendiente actualizado = repo.obtener(cambio.getCambioId());
        assertEquals(EstadoCambioSync.CONFLICTO, actualizado.getEstado());
        assertEquals("VERSION_OBSOLETA", actualizado.getCodigoConflicto());
        assertEquals(0, repo.contarPendientes());
    }

    private static class RepositorioSincronizacionMemoria implements RepositorioSincronizacion {
        private final Map<String, CambioPendiente> cambios = new LinkedHashMap<>();

        @Override
        public void encolarCambio(CambioPendiente cambio) {
            cambios.put(cambio.getCambioId(), cambio);
        }

        @Override
        public List<CambioPendiente> obtenerPendientes(int limite) {
            List<CambioPendiente> resultado = new ArrayList<>();
            for (CambioPendiente c : cambios.values()) {
                if (c.getEstado() == EstadoCambioSync.PENDIENTE) {
                    resultado.add(c);
                    if (resultado.size() >= limite) {
                        break;
                    }
                }
            }
            return resultado;
        }

        @Override
        public void marcarSincronizado(String cambioId) {
            CambioPendiente actual = cambios.get(cambioId);
            if (actual != null) {
                cambios.put(cambioId, new CambioPendiente(
                        actual.getCambioId(),
                        actual.getEntidad(),
                        actual.getEntidadId(),
                        actual.getVersionLocal(),
                        actual.getRegistradoEn(),
                        actual.isEliminado(),
                        actual.getDatosJson(),
                        EstadoCambioSync.SINCRONIZADO,
                        null
                ));
            }
        }

        @Override
        public void marcarConflicto(String cambioId, String codigoConflicto) {
            CambioPendiente actual = cambios.get(cambioId);
            if (actual != null) {
                cambios.put(cambioId, new CambioPendiente(
                        actual.getCambioId(),
                        actual.getEntidad(),
                        actual.getEntidadId(),
                        actual.getVersionLocal(),
                        actual.getRegistradoEn(),
                        actual.isEliminado(),
                        actual.getDatosJson(),
                        EstadoCambioSync.CONFLICTO,
                        codigoConflicto
                ));
            }
        }

        @Override
        public int contarPendientes() {
            int total = 0;
            for (CambioPendiente c : cambios.values()) {
                if (c.getEstado() == EstadoCambioSync.PENDIENTE) {
                    total++;
                }
            }
            return total;
        }

        CambioPendiente obtener(String cambioId) {
            return cambios.get(cambioId);
        }
    }
}
