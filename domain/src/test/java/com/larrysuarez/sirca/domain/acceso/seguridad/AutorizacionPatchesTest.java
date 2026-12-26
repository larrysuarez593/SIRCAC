package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.repository.RepositorioCargosSocio;
import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.CrearVotoAprobacionUseCase;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.Test;

public class AutorizacionPatchesTest {

    @Test
    public void miembroDelComiteNoVotaSuPropioPrestamo() {
        Prestamo propio = Prestamo.solicitar("L1", "c1", "Caja Sur", Dinero.de("1000.00"), 6, 10L);
        GestorSesion sesion = new GestorSesion();
        sesion.iniciar(new ResultadoAutenticacionPin(
                ResultadoAutenticacionPin.Tipo.AUTENTICADO, 0L, new SesionAutenticada("c1")), 1L);
        RepositorioCargosSocio cargos = id -> Optional.of(Cargo.COMITE_CREDITO);

        assertThrows(SecurityException.class, () ->
                new CrearVotoAprobacionUseCase(cargos, sesion).ejecutar(propio, Dinero.de("1000.00"), 2L));
    }

    @Test
    public void rechazaPinsTriviales() {
        for (String pin : new String[] {"0000", "1111", "1234", "4321", "123456", "987654"}) {
            assertTrue(pin, ConfigurarPinUseCase.esPinTrivial(pin.toCharArray()));
        }
        for (String pin : new String[] {"4829", "1357", "135790"}) {
            assertFalse(pin, ConfigurarPinUseCase.esPinTrivial(pin.toCharArray()));
        }
    }

    @Test
    public void configurarPinNoGuardaPinTrivial() {
        Map<String, String> hashes = new HashMap<>();
        RepositorioCredencialesPin creds = new RepositorioCredencialesPin() {
            @Override public String obtenerHash(String id) { return hashes.get(id); }
            @Override public boolean guardarHashSiNoExiste(String id, String h) { return hashes.putIfAbsent(id, h) == null; }
        };
        ConfigurarPinUseCase useCase = new ConfigurarPinUseCase(creds, new HashPin());

        assertThrows(IllegalArgumentException.class, () -> useCase.ejecutar("s1", "1234".toCharArray()));
        assertTrue(hashes.isEmpty());
        assertTrue(useCase.ejecutar("s1", "4829".toCharArray()));
    }
}
