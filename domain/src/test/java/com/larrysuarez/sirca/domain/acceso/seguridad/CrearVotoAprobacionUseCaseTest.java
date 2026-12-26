package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.ResultadoAutenticacionPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;
import com.larrysuarez.sirca.domain.prestamos.casosdeuso.CrearVotoAprobacionUseCase;
import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.VotoAprobacionPrestamo;
import com.larrysuarez.sirca.domain.repository.RepositorioCargosSocio;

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
        GestorSesion sesion = sesionActiva("socio-comite");
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(repositorio, sesion);

        VotoAprobacionPrestamo voto = caso.ejecutar(
                solicitud(),
                Dinero.de("800.00"),
                1L
        );

        assertEquals("solicitud-1", voto.getPrestamoId());
        assertEquals("socio-comite", voto.getMiembroId());
        assertEquals(Cargo.COMITE_CREDITO, voto.getCargo());
        assertEquals(Dinero.de("800.00"), voto.getMontoPropuesto());
    }

    @Test
    public void rechazaUnaSesionAusente() {
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(
                new RepositorioCargosEnMemoria(),
                new GestorSesion()
        );

        assertThrows(
                SecurityException.class,
                () -> caso.ejecutar(solicitud(), Dinero.de("800.00"), 1L)
        );
    }

    @Test
    public void rechazaUnSocioInexistenteOInactivo() {
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(
                new RepositorioCargosEnMemoria(),
                sesionActiva("socio-inactivo")
        );

        assertThrows(
                SecurityException.class,
                () -> caso.ejecutar(
                        solicitud(),
                        Dinero.de("800.00"),
                        1L
                )
        );
    }

    @Test
    public void rechazaUnSocioSinPermisoDeAprobacion() {
        RepositorioCargosEnMemoria repositorio = new RepositorioCargosEnMemoria();
        repositorio.cargos.put("socio-tesorero", Cargo.TESORERO);
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(
                repositorio,
                sesionActiva("socio-tesorero")
        );

        assertThrows(
                SecurityException.class,
                () -> caso.ejecutar(
                        solicitud(),
                        Dinero.de("800.00"),
                        1L
                )
        );
    }

    @Test
    public void soloPermiteVotarSolicitudesPendientes() {
        RepositorioCargosEnMemoria repositorio = new RepositorioCargosEnMemoria();
        repositorio.cargos.put("socio-comite", Cargo.COMITE_CREDITO);
        CrearVotoAprobacionUseCase caso = new CrearVotoAprobacionUseCase(
                repositorio,
                sesionActiva("socio-comite")
        );
        Prestamo aprobado = new Prestamo(
                "solicitud-1", Dinero.de("1000.00"), Dinero.de("800.00"), 10,
                EstadoPrestamo.APROBADO, Dinero.de("0.00"), 0L,
                Dinero.de("0.00"), Dinero.de("0.00")
        );

        assertThrows(
                IllegalStateException.class,
                () -> caso.ejecutar(
                        aprobado,
                        Dinero.de("800.00"),
                        1L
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

    private static GestorSesion sesionActiva(String socioId) {
        GestorSesion gestor = new GestorSesion();
        ResultadoAutenticacionPin resultado = new ResultadoAutenticacionPin(
                ResultadoAutenticacionPin.Tipo.AUTENTICADO,
                0L,
                new SesionAutenticada(socioId)
        );
        gestor.iniciar(resultado, 0L);
        return gestor;
    }

    private static final class RepositorioCargosEnMemoria implements RepositorioCargosSocio {

        private final Map<String, Cargo> cargos = new HashMap<>();

        @Override
        public Optional<Cargo> obtenerCargoActivo(String socioId) {
            return Optional.ofNullable(cargos.get(socioId));
        }
    }
}
