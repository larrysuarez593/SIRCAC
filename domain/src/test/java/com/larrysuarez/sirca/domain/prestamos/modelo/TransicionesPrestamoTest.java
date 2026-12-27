package com.larrysuarez.sirca.domain.prestamos.modelo;


import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/** Pruebas de las reglas permitidas para cambiar el estado de un préstamo. */
public class TransicionesPrestamoTest {

    @Test
    public void requiereDosVotosParaAprobar() {
        assertThrows(
                IllegalArgumentException.class,
                () -> TransicionesPrestamo.aprobar(solicitud("1000.00"), aprobadores("socio-1"))
        );
    }

    @Test
    public void apruebaLaSolicitudAlAlcanzarElQuorum() {
        Prestamo aprobado = TransicionesPrestamo.aprobar(
                solicitud("1000.00"),
                aprobadores("socio-1", "socio-2")
        );

        assertEquals(EstadoPrestamo.APROBADO, aprobado.getEstado());
    }

    @Test
    public void apruebaElMontoMenorYConservaLaSolicitudYLosVotos() {
        Prestamo aprobado = TransicionesPrestamo.aprobar(
                solicitud("1000.00"),
                Arrays.asList(
                        voto("socio-1", "850.00"),
                        voto("socio-2", "700.00")
                )
        );

        assertEquals(Dinero.de("1000.00"), aprobado.getMontoSolicitado());
        assertEquals(Dinero.de("700.00"), aprobado.getMontoBase());
        assertEquals(2, aprobado.getAprobaciones().size());
    }

    @Test
    public void rechazaDosVotosDelMismoMiembro() {
        assertThrows(
                IllegalArgumentException.class,
                () -> TransicionesPrestamo.aprobar(
                        solicitud("1000.00"),
                        Arrays.asList(
                                voto("socio-1", "850.00"),
                                voto(" socio-1 ", "700.00")
                        )
                )
        );
    }

    @Test
    public void rechazaUnVotoDeUnCargoSinPermisoParaAprobar() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new VotoAprobacionPrestamo(
                        "solicitud-test",
                        "socio-1",
                        Cargo.TESORERO,
                        Dinero.de("700.00")
                )
        );
    }

    @Test
    public void rechazaUnaPropuestaMayorQueElMontoSolicitado() {
        assertThrows(
                IllegalArgumentException.class,
                () -> TransicionesPrestamo.aprobar(
                        solicitud("1000.00"),
                        Arrays.asList(
                                voto("socio-1", "1100.00"),
                                voto("socio-2", "900.00")
                        )
                )
        );
    }

    @Test
    public void ejecutaElFlujoHastaElDesembolso() {
        Prestamo solicitud = solicitud("1000.00");
        Prestamo aprobado = TransicionesPrestamo.aprobar(
                solicitud,
                aprobadores("socio-1", "socio-2")
        );
        Prestamo enPapeleo = TransicionesPrestamo.pasarAPapeleo(aprobado);
        Prestamo desembolsado = TransicionesPrestamo.desembolsar(enPapeleo, 123456L);

        assertEquals(EstadoPrestamo.SOLICITADO, solicitud.getEstado());
        assertEquals(EstadoPrestamo.APROBADO, aprobado.getEstado());
        assertEquals(EstadoPrestamo.EN_PAPELEO, enPapeleo.getEstado());
        assertEquals(EstadoPrestamo.DESEMBOLSADO, desembolsado.getEstado());
        assertEquals(Dinero.de("1000.00"), desembolsado.getSaldoPendiente());
        assertEquals(123456L, desembolsado.getProximoVencimiento());
        assertEquals(Dinero.de("0.00"), desembolsado.getMoraPendiente());
    }

    @Test
    public void rechazaUnaSolicitudPendiente() {
        Prestamo rechazado = TransicionesPrestamo.rechazar(solicitud("1000.00"));

        assertEquals(EstadoPrestamo.RECHAZADO, rechazado.getEstado());
    }

    @Test
    public void permiteAnularUnaAprobacionAntesDelPapeleo() {
        Prestamo aprobado = TransicionesPrestamo.aprobar(
                solicitud("1000.00"),
                aprobadores("socio-1", "socio-2")
        );

        assertEquals(
                EstadoPrestamo.RECHAZADO,
                TransicionesPrestamo.rechazar(aprobado).getEstado()
        );
    }

    @Test
    public void noPermiteSaltarElPasoDePapeleo() {
        Prestamo aprobado = TransicionesPrestamo.aprobar(
                solicitud("1000.00"),
                aprobadores("socio-1", "socio-2")
        );

        assertThrows(
                IllegalStateException.class,
                () -> TransicionesPrestamo.desembolsar(aprobado, 123456L)
        );
    }

    @Test
    public void rechazaDesembolsoSinFechaDeVencimiento() {
        Prestamo enPapeleo = TransicionesPrestamo.pasarAPapeleo(
                TransicionesPrestamo.aprobar(
                        solicitud("1000.00"),
                        aprobadores("socio-1", "socio-2")
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> TransicionesPrestamo.desembolsar(enPapeleo, 0L)
        );
    }

    @Test
    public void noApruebaUnaSolicitudSinMontoAprobable() {
        assertThrows(
                IllegalArgumentException.class,
                () -> TransicionesPrestamo.aprobar(
                        solicitud("0.00"),
                        aprobadores("socio-1", "socio-2")
                )
        );
    }

    @Test
    public void noPermiteRechazarUnPrestamoYaDesembolsado() {
        Prestamo desembolsado = TransicionesPrestamo.desembolsar(
                TransicionesPrestamo.pasarAPapeleo(
                        TransicionesPrestamo.aprobar(
                                solicitud("1000.00"),
                                aprobadores("socio-1", "socio-2")
                        )
                ),
                123456L
        );

        assertThrows(
                IllegalStateException.class,
                () -> TransicionesPrestamo.rechazar(desembolsado)
        );
    }

    /** Crea una solicitud sin saldo desembolsado para usarla en las pruebas. */
    private static Prestamo solicitud(String monto) {
        return new Prestamo(
                "solicitud-test",
                Dinero.de(monto),
                10,
                EstadoPrestamo.SOLICITADO,
                Dinero.de("0.00"),
                0L,
                Dinero.de("0.00"),
                Dinero.de("0.00")
        );
    }

    /** Crea votos de prueba con cargo y monto explícitos para cada miembro. */
    private static List<VotoAprobacionPrestamo> aprobadores(String... identificadores) {
        List<VotoAprobacionPrestamo> votos = new ArrayList<>();
        for (String identificador : identificadores) {
            votos.add(voto(identificador, "1000.00"));
        }
        return votos;
    }

    /** Crea un voto del comité con el monto sugerido por su miembro. */
    private static VotoAprobacionPrestamo voto(String identificador, String monto) {
        return new VotoAprobacionPrestamo(
                "solicitud-test",
                identificador,
                Cargo.COMITE_CREDITO,
                Dinero.de(monto)
        );
    }
}
