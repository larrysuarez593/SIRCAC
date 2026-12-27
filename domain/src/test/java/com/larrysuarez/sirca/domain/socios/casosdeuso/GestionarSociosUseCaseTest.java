package com.larrysuarez.sirca.domain.socios.casosdeuso;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioCustodiaEfectivo;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.EstadoIntentosPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.HashPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.LimitadorIntentos;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.Test;

public class GestionarSociosUseCaseTest {

    private final Map<String, Socio> datos = new HashMap<>();
    private final RepositorioSocios socios = new RepositorioSocios() {
        @Override public Optional<Socio> obtenerPorId(String id) { return Optional.ofNullable(datos.get(id)); }
        @Override public Optional<Socio> obtenerActivoPorDniYCaja(String d, String c) { return Optional.empty(); }
        @Override public boolean haySociosRegistrados() { return !datos.isEmpty(); }
        @Override public Optional<Cargo> obtenerCargoActivo(String id) { return obtenerPorId(id).map(Socio::getCargo); }
        @Override public void guardar(Socio s) { datos.put(s.getId(), s); }
    };

    @Test
    public void tesoreroNoPuedeDegradarAlPresidente() {
        agregar("pres", Cargo.PRESIDENTE);
        agregar("tes", Cargo.TESORERO);
        GestionarSociosUseCase useCase = crear("tes");

        assertThrows(SecurityException.class,
                () -> useCase.cambiarCargo("pres", Cargo.SOCIO_COMUN, 5L, 11L));
        assertEquals(Cargo.PRESIDENTE, datos.get("pres").getCargo());
    }

    @Test
    public void presidentePuedeAsignarCargoNoAdministrativo() {
        agregar("pres", Cargo.PRESIDENTE);
        agregar("soc", Cargo.SOCIO_COMUN);

        Socio resultado = crear("pres").cambiarCargo("soc", Cargo.COMITE_CREDITO, 5L, 11L);

        assertEquals(Cargo.COMITE_CREDITO, resultado.getCargo());
    }

    private void agregar(String id, Cargo cargo) {
        datos.put(id, new Socio(id, "dni-" + id, "Nombre " + id, "", cargo, "Caja Sur", true, 1L, 1L, false));
    }

    private GestionarSociosUseCase crear(String actorId) {
        Map<String, String> hashes = new HashMap<>();
        RepositorioCredencialesPin creds = new RepositorioCredencialesPin() {
            @Override public String obtenerHash(String id) { return hashes.get(id); }
            @Override public boolean guardarHashSiNoExiste(String id, String h) { return hashes.putIfAbsent(id, h) == null; }
        };
        Map<String, EstadoIntentosPin> intentos = new HashMap<>();
        AlmacenIntentosPin almacen = new AlmacenIntentosPin() {
            @Override public EstadoIntentosPin cargar(String id) { return intentos.get(id); }
            @Override public void guardar(String id, EstadoIntentosPin e) { intentos.put(id, e); }
        };
        HashPin hasher = new HashPin();
        ConfigurarPinUseCase configurar = new ConfigurarPinUseCase(creds, hasher);
        configurar.ejecutar(actorId, "4829".toCharArray());
        GestorSesion sesion = new GestorSesion();
        sesion.iniciar(new AutenticarPinUseCase(creds, hasher, new LimitadorIntentos(almacen))
                .ejecutar(actorId, "4829".toCharArray(), 10L), 10L);
        RepositorioCustodiaEfectivo custodia = (RepositorioCustodiaEfectivo) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {RepositorioCustodiaEfectivo.class},
                (p, m, a) -> null);
        return new GestionarSociosUseCase(socios, sesion, configurar, custodia);
    }
}
