package com.larrysuarez.sirca.domain.sincronizacion.casosdeuso;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoDispositivo;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.ResultadoEmparejamiento;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.acceso.seguridad.AlmacenTokenDispositivo;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class EmparejarDispositivoUseCaseTest {

    private static final String TOKEN_VALIDO = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    public void canjeValidoNormalizaCodigoYGuardaToken() {
        ClienteStub cliente = new ClienteStub(
                new ResultadoEmparejamiento(TOKEN_VALIDO, EstadoDispositivo.PENDIENTE, null),
                null
        );
        AlmacenMemoria almacen = new AlmacenMemoria();
        EmparejarDispositivoUseCase useCase = new EmparejarDispositivoUseCase(cliente, almacen);

        ResultadoEmparejamiento resultado = useCase.ejecutar(" ab23 - cd45 ", "inst-12345678");

        assertEquals("AB23CD45", cliente.ultimoCodigo);
        assertEquals("inst-12345678", cliente.ultimoIdInstalacion);
        assertEquals(EstadoDispositivo.PENDIENTE, resultado.getEstado());
        assertEquals(Optional.of(TOKEN_VALIDO), almacen.obtenerToken());
    }

    @Test
    public void rechazaCodigoOIdInstalacionInvalidosSinLlamarAlServidor() {
        ClienteStub cliente = new ClienteStub(
                new ResultadoEmparejamiento(TOKEN_VALIDO, EstadoDispositivo.PENDIENTE, null),
                null
        );
        AlmacenMemoria almacen = new AlmacenMemoria();
        EmparejarDispositivoUseCase useCase = new EmparejarDispositivoUseCase(cliente, almacen);

        assertThrows(IllegalArgumentException.class, () -> useCase.ejecutar("CORTO", "inst-12345678"));
        assertThrows(IllegalArgumentException.class, () -> useCase.ejecutar("ABCD2345", "corto"));
        assertThrows(IllegalArgumentException.class, () -> useCase.ejecutar("ABCD2345", "id con espacios"));
        assertFalse(cliente.llamado);
        assertFalse(almacen.obtenerToken().isPresent());
    }

    @Test
    public void rechazaRespuestaNulaOEstadoInesperadoSinGuardarToken() {
        ClienteStub clienteNulo = new ClienteStub(null, null);
        AlmacenMemoria almacen = new AlmacenMemoria();
        assertThrows(IllegalStateException.class,
                () -> new EmparejarDispositivoUseCase(clienteNulo, almacen).ejecutar("ABCD2345", "inst-12345678"));
        assertNull(almacen.token);

        ClienteStub clienteAprobado = new ClienteStub(
                new ResultadoEmparejamiento(TOKEN_VALIDO, EstadoDispositivo.APROBADO, null),
                null
        );
        assertThrows(IllegalStateException.class,
                () -> new EmparejarDispositivoUseCase(clienteAprobado, almacen).ejecutar("ABCD2345", "inst-12345678"));
        assertFalse(almacen.obtenerToken().isPresent());
    }

    @Test
    public void noGuardaTokenSiElServidorFalla() {
        ClienteStub cliente = new ClienteStub(null, new IllegalStateException("HTTP 401"));
        AlmacenMemoria almacen = new AlmacenMemoria();
        EmparejarDispositivoUseCase useCase = new EmparejarDispositivoUseCase(cliente, almacen);

        assertThrows(IllegalStateException.class, () -> useCase.ejecutar("ABCD2345", "inst-12345678"));
        assertTrue(cliente.llamado);
        assertFalse(almacen.obtenerToken().isPresent());
    }

    private static class AlmacenMemoria implements AlmacenTokenDispositivo {
        String token;

        @Override public String obtenerOGenerarIdInstalacion() { return "inst-12345678"; }
        @Override public void guardarToken(String token) { this.token = token; }
        @Override public Optional<String> obtenerToken() { return Optional.ofNullable(token); }
        @Override public void limpiarToken() { this.token = null; }
    }

    private static class ClienteStub implements ClienteSincronizacionRemota {
        private final ResultadoEmparejamiento respuesta;
        private final RuntimeException error;
        boolean llamado;
        String ultimoCodigo;
        String ultimoIdInstalacion;

        ClienteStub(ResultadoEmparejamiento respuesta, RuntimeException error) {
            this.respuesta = respuesta;
            this.error = error;
        }

        @Override
        public ResultadoEmparejamiento canjearCodigoEmparejamiento(String codigo, String idInstalacion) {
            this.llamado = true;
            this.ultimoCodigo = codigo;
            this.ultimoIdInstalacion = idInstalacion;
            if (error != null) {
                throw error;
            }
            return respuesta;
        }

        @Override
        public ResultadoEmparejamiento solicitarVinculacionPorSesion(
                String jwtSesion, String tokenDispositivoAutorizante, String cajaId, String idInstalacion) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<AcuseCambio> enviarCambios(String token, List<CambioPendiente> cambios) {
            return Collections.emptyList();
        }

        @Override
        public ResultadoPull obtenerCambios(String token, String cursorActual) {
            return new ResultadoPull(cursorActual, Collections.emptyList());
        }
    }
}
