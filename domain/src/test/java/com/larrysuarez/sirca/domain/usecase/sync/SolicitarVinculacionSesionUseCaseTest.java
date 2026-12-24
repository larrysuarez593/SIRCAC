package com.larrysuarez.sirca.domain.usecase.sync;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.model.CambioPendiente;
import com.larrysuarez.sirca.domain.model.EstadoDispositivo;
import com.larrysuarez.sirca.domain.model.ResultadoEmparejamiento;
import com.larrysuarez.sirca.domain.repository.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.security.AlmacenTokenDispositivo;
import com.larrysuarez.sirca.domain.security.Cargo;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class SolicitarVinculacionSesionUseCaseTest {

    private static final String JWT = "header.payload.signature";
    private static final String TOKEN_AUTORIZANTE = "d".repeat(64);
    private static final String TOKEN_NUEVO = "e".repeat(64);

    @Test
    public void presidenteYTesoreroPuedenSolicitarVinculacionYGuardarToken() {
        for (Cargo cargo : new Cargo[] { Cargo.PRESIDENTE, Cargo.TESORERO }) {
            ClienteStub cliente = new ClienteStub(
                    new ResultadoEmparejamiento(TOKEN_NUEVO, EstadoDispositivo.PENDIENTE, "disp-42")
            );
            AlmacenMemoria almacen = new AlmacenMemoria();
            SolicitarVinculacionSesionUseCase useCase = new SolicitarVinculacionSesionUseCase(cliente, almacen);

            ResultadoEmparejamiento resultado = useCase.ejecutar(
                    cargo,
                    JWT,
                    TOKEN_AUTORIZANTE,
                    "caja-1",
                    "inst-12345678"
            );

            assertEquals(JWT, cliente.ultimoJwt);
            assertEquals(TOKEN_AUTORIZANTE, cliente.ultimoTokenAutorizante);
            assertEquals("caja-1", cliente.ultimaCaja);
            assertEquals("inst-12345678", cliente.ultimoIdInstalacion);
            assertEquals("disp-42", resultado.getDispositivoId());
            assertEquals(EstadoDispositivo.PENDIENTE, resultado.getEstado());
            assertEquals(Optional.of(TOKEN_NUEVO), almacen.obtenerToken());
        }
    }

    @Test
    public void otrosCargosNoPuedenSolicitarVinculacionNiLlamarAlServidor() {
        ClienteStub cliente = new ClienteStub(
                new ResultadoEmparejamiento(TOKEN_NUEVO, EstadoDispositivo.PENDIENTE, "disp-42")
        );
        AlmacenMemoria almacen = new AlmacenMemoria();
        SolicitarVinculacionSesionUseCase useCase = new SolicitarVinculacionSesionUseCase(cliente, almacen);

        for (Cargo cargo : Cargo.values()) {
            if (cargo != Cargo.PRESIDENTE && cargo != Cargo.TESORERO) {
                assertThrows(SecurityException.class,
                        () -> useCase.ejecutar(cargo, JWT, TOKEN_AUTORIZANTE, "caja-1", "inst-12345678"));
            }
        }
        assertThrows(SecurityException.class,
                () -> useCase.ejecutar(null, JWT, TOKEN_AUTORIZANTE, "caja-1", "inst-12345678"));
        assertFalse(cliente.llamado);
        assertFalse(almacen.obtenerToken().isPresent());
    }

    @Test
    public void rechazaParametrosInvalidosSinLlamarAlServidor() {
        ClienteStub cliente = new ClienteStub(
                new ResultadoEmparejamiento(TOKEN_NUEVO, EstadoDispositivo.PENDIENTE, "disp-42")
        );
        AlmacenMemoria almacen = new AlmacenMemoria();
        SolicitarVinculacionSesionUseCase useCase = new SolicitarVinculacionSesionUseCase(cliente, almacen);

        assertThrows(IllegalArgumentException.class,
                () -> useCase.ejecutar(Cargo.PRESIDENTE, "  ", TOKEN_AUTORIZANTE, "caja-1", "inst-12345678"));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.ejecutar(Cargo.PRESIDENTE, "jwt\ninvalido", TOKEN_AUTORIZANTE, "caja-1", "inst-12345678"));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.ejecutar(Cargo.PRESIDENTE, JWT, "corto", "caja-1", "inst-12345678"));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.ejecutar(Cargo.PRESIDENTE, JWT, TOKEN_AUTORIZANTE, "", "inst-12345678"));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.ejecutar(Cargo.PRESIDENTE, JWT, TOKEN_AUTORIZANTE, "caja con espacio", "inst-12345678"));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.ejecutar(Cargo.PRESIDENTE, JWT, TOKEN_AUTORIZANTE, "caja-1", "corto"));
        assertFalse(cliente.llamado);
        assertFalse(almacen.obtenerToken().isPresent());
    }

    @Test
    public void rechazaEstadoInesperadoSinGuardarToken() {
        ClienteStub cliente = new ClienteStub(
                new ResultadoEmparejamiento(TOKEN_NUEVO, EstadoDispositivo.APROBADO, "disp-42")
        );
        AlmacenMemoria almacen = new AlmacenMemoria();
        SolicitarVinculacionSesionUseCase useCase = new SolicitarVinculacionSesionUseCase(cliente, almacen);

        assertThrows(IllegalStateException.class,
                () -> useCase.ejecutar(Cargo.TESORERO, JWT, TOKEN_AUTORIZANTE, "caja-1", "inst-12345678"));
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
        boolean llamado;
        String ultimoJwt;
        String ultimoTokenAutorizante;
        String ultimaCaja;
        String ultimoIdInstalacion;

        ClienteStub(ResultadoEmparejamiento respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public ResultadoEmparejamiento canjearCodigoEmparejamiento(String codigo, String idInstalacion) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ResultadoEmparejamiento solicitarVinculacionPorSesion(
                String jwtSesion,
                String tokenDispositivoAutorizante,
                String cajaId,
                String idInstalacion
        ) {
            this.llamado = true;
            this.ultimoJwt = jwtSesion;
            this.ultimoTokenAutorizante = tokenDispositivoAutorizante;
            this.ultimaCaja = cajaId;
            this.ultimoIdInstalacion = idInstalacion;
            return respuesta;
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
