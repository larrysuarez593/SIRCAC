package com.larrysuarez.sirca.domain.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.CrearVotoAprobacionUseCase;
import com.larrysuarez.sirca.domain.model.EstadoPrestamo;
import com.larrysuarez.sirca.domain.model.Prestamo;
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.Test;

/** Comprueba que solo la identidad autenticada y su cargo activo puedan votar. */
public class CrearVotoAprobacionUseCaseTest {

    @Test
    public void obtieneElCargoDesdeElRepositorioYAsociaElVoto() {
        RepositorioCargosEnMemoria repositorio = new RepositorioCargosEnMemoria();
        repositorio.cargos.put("socio-comite", Cargo.COMITE_CREDITO);
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(repositorio);

        VotoAprobacionPrestamo voto = caso.ejecutar(
                solicitud(),
                new SesionAutenticada("socio-comite"),
                Dinero.de("800.00")
        );

        assertEquals("solicitud-1", voto.getPrestamoId());
        assertEquals("socio-comite", voto.getMiembroId());
        assertEquals(Cargo.COMITE_CREDITO, voto.getCargo());
        assertEquals(Dinero.de("800.00"), voto.getMontoPropuesto());
    }

    @Test
    public void rechazaUnaSesionAusente() {
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(
                new RepositorioCargosEnMemoria()
        );

        assertThrows(
                SecurityException.class,
                () -> caso.ejecutar(solicitud(), null, Dinero.de("800.00"))
        );
    }

    @Test
    public void rechazaUnSocioInexistenteOInactivo() {
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(
                new RepositorioCargosEnMemoria()
        );

        assertThrows(
                SecurityException.class,
                () -> caso.ejecutar(
                        solicitud(),
                        new SesionAutenticada("socio-inactivo"),
                        Dinero.de("800.00")
                )
        );
    }

    @Test
    public void rechazaUnSocioSinPermisoDeAprobacion() {
        RepositorioCargosEnMemoria repositorio = new RepositorioCargosEnMemoria();
        repositorio.cargos.put("socio-tesorero", Cargo.TESORERO);
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(repositorio);

        assertThrows(
                SecurityException.class,
                () -> caso.ejecutar(
                        solicitud(),
                        new SesionAutenticada("socio-tesorero"),
                        Dinero.de("800.00")
                )
        );
    }

    @Test
    public void soloPermiteVotarSolicitudesPendientes() {
        RepositorioCargosEnMemoria repositorio = new RepositorioCargosEnMemoria();
        repositorio.cargos.put("socio-comite", Cargo.COMITE_CREDITO);
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(repositorio);
        Prestamo aprobado = new Prestamo(
                "solicitud-1", Dinero.de("1000.00"), Dinero.de("800.00"), 10,
                EstadoPrestamo.APROBADO, Dinero.de("0.00"), 0L,
                Dinero.de("0.00"), Dinero.de("0.00")
        );

        assertThrows(
                IllegalStateException.class,
                () -> caso.ejecutar(
                        aprobado,
                        new SesionAutenticada("socio-comite"),
                        Dinero.de("800.00")
                )
        );
    }

    private static Prestamo solicitud() {
        return new Prestamo(
                "solicitud-1",
                Dinero.de("1000.00"),
                10,
                EstadoPrestamo.SOLICITADO,
                Dinero.de("0.00"),
                0L,
                Dinero.de("0.00"),
                Dinero.de("0.00")
        );
    }

    private static final class RepositorioCargosEnMemoria implements RepositorioCargosSocio {

        private final Map<String, Cargo> cargos = new HashMap<>();

        @Override
        public Optional<Cargo> obtenerCargoActivo(String socioId) {
            return Optional.ofNullable(cargos.get(socioId));
        }
    }
}
