package com.larrysuarez.sirca.domain.acceso.seguridad;

import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** Resuelve documento y caja, verifica el PIN e inicia la sesión en memoria. */
public final class AutenticarSocioUseCase {

    public enum TipoResultado { AUTENTICADO, CREDENCIALES_INVALIDAS, BLOQUEADO }

    public static final class Resultado {
        private final TipoResultado tipo;
        private final String nombreSocio;
        private final String nombreCaja;
        private final long esperaRestanteMillis;

        private Resultado(
                TipoResultado tipo, String nombreSocio, String nombreCaja, long esperaRestanteMillis
        ) {
            this.tipo = tipo;
            this.nombreSocio = nombreSocio;
            this.nombreCaja = nombreCaja;
            this.esperaRestanteMillis = esperaRestanteMillis;
        }

        public TipoResultado getTipo() { return tipo; }
        public String getNombreSocio() { return nombreSocio; }
        public String getNombreCaja() { return nombreCaja; }
        public long getEsperaRestanteMillis() { return esperaRestanteMillis; }
    }

    private final RepositorioSocios socios;
    private final AutenticarPinUseCase autenticarPin;
    private final GestorSesion sesiones;

    public AutenticarSocioUseCase(
            RepositorioSocios socios, AutenticarPinUseCase autenticarPin, GestorSesion sesiones
    ) {
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.autenticarPin = Objects.requireNonNull(autenticarPin, "autenticarPin no puede ser null");
        this.sesiones = Objects.requireNonNull(sesiones, "sesiones no puede ser null");
    }

    /** El PIN se limpia incluso cuando faltan datos o el perfil no existe. */
    public Resultado ejecutar(
            String dni,
            String nombreCaja,
            char[] pin,
            long ahoraMillis,
            long ahoraMonotonoMillis
    ) {
        try {
            if (dni == null || dni.trim().isEmpty()
                    || nombreCaja == null || nombreCaja.trim().isEmpty() || pin == null) {
                return new Resultado(TipoResultado.CREDENCIALES_INVALIDAS, null, null, 0L);
            }

            Optional<Socio> socioEncontrado = socios.obtenerActivoPorDniYCaja(
                    dni.trim(), nombreCaja.trim()
            );
            if (socioEncontrado.isEmpty()) {
                return new Resultado(TipoResultado.CREDENCIALES_INVALIDAS, null, null, 0L);
            }

            Socio socio = socioEncontrado.get();
            ResultadoAutenticacionPin resultadoPin = autenticarPin.ejecutar(
                    socio.getId(), pin, ahoraMillis
            );
            if (resultadoPin.getTipo() == ResultadoAutenticacionPin.Tipo.BLOQUEADO) {
                return new Resultado(TipoResultado.BLOQUEADO, null, null,
                        resultadoPin.getEsperaRestanteMillis());
            }
            if (resultadoPin.getTipo() != ResultadoAutenticacionPin.Tipo.AUTENTICADO
                    || !sesiones.iniciar(resultadoPin, ahoraMonotonoMillis)) {
                return new Resultado(TipoResultado.CREDENCIALES_INVALIDAS, null, null, 0L);
            }
            return new Resultado(TipoResultado.AUTENTICADO, socio.getNombre(),
                    socio.getNombreCaja(), 0L);
        } finally {
            if (pin != null) {
                Arrays.fill(pin, '\0');
            }
        }
    }
}
