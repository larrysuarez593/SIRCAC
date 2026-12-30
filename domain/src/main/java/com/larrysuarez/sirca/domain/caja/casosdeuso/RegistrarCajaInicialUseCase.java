package com.larrysuarez.sirca.domain.caja.casosdeuso;

import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioDatosCaja;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.ResultadoAutenticacionPin;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Crea una caja y su primera cuenta presidencial solo en una instalación vacía o recupera un alta interrumpida. */
public final class RegistrarCajaInicialUseCase {

    private final RepositorioSocios socios;
    private final RepositorioDatosCaja datosCaja;
    private final ConfigurarPinUseCase configurarPin;
    private final AutenticarPinUseCase autenticarPin;

    public RegistrarCajaInicialUseCase(
            RepositorioSocios socios,
            RepositorioDatosCaja datosCaja,
            ConfigurarPinUseCase configurarPin,
            AutenticarPinUseCase autenticarPin
    ) {
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.datosCaja = Objects.requireNonNull(datosCaja, "datosCaja no puede ser null");
        this.configurarPin = Objects.requireNonNull(configurarPin, "configurarPin no puede ser null");
        this.autenticarPin = Objects.requireNonNull(autenticarPin, "autenticarPin no puede ser null");
    }

    public synchronized Socio ejecutar(
            DatosCaja datos,
            String dni,
            String nombrePresidente,
            String telefonoPresidente,
            char[] pin,
            long ahoraMillis
    ) {
        try {
            if (datos == null || dni == null || dni.trim().isEmpty()
                    || nombrePresidente == null || nombrePresidente.trim().isEmpty()
                    || telefonoPresidente == null || pin == null || ahoraMillis < 0L) {
                throw new IllegalArgumentException("Completa los datos de la caja y de su presidente");
            }

            boolean datosCajaExisten = datosCaja.obtener().isPresent();
            List<Socio> todosLosSocios = socios.listarTodos();

            if (datosCajaExisten) {
                throw new IllegalStateException("El alta inicial solo está disponible en una instalación vacía");
            }

            if (todosLosSocios.isEmpty()) {
                String id = UUID.randomUUID().toString();
                if (!configurarPin.ejecutar(id, pin)) {
                    throw new IllegalStateException("No se pudo configurar el PIN inicial");
                }
                Socio presidente = new Socio(
                        id,
                        dni.trim(),
                        nombrePresidente.trim(),
                        telefonoPresidente.trim(),
                        Cargo.PRESIDENTE,
                        datos.getNombre(),
                        true,
                        ahoraMillis,
                        ahoraMillis,
                        false
                );
                socios.guardar(presidente);
                if (!datosCaja.guardarSiNoExiste(datos)) {
                    throw new IllegalStateException("Los datos de otra caja ya están registrados");
                }
                return presidente;
            } else if (todosLosSocios.size() == 1) {
                Socio existente = todosLosSocios.get(0);
                boolean esPresidenteValido = existente.esActivo()
                        && existente.getCargo() == Cargo.PRESIDENTE
                        && existente.getDni().equalsIgnoreCase(dni.trim())
                        && existente.getNombreCaja().equalsIgnoreCase(datos.getNombre().trim());

                if (!esPresidenteValido) {
                    throw new IllegalStateException("El alta inicial solo está disponible en una instalación vacía");
                }

                ResultadoAutenticacionPin resultadoPin = autenticarPin.ejecutar(existente.getId(), pin, ahoraMillis);
                if (resultadoPin.getTipo() == ResultadoAutenticacionPin.Tipo.BLOQUEADO) {
                    throw new IllegalStateException("Demasiados intentos fallidos. Cuenta bloqueada temporalmente.");
                }
                if (resultadoPin.getTipo() != ResultadoAutenticacionPin.Tipo.AUTENTICADO) {
                    throw new IllegalArgumentException("PIN incorrecto");
                }

                socios.guardar(existente);
                if (!datosCaja.guardarSiNoExiste(datos)) {
                    throw new IllegalStateException("Los datos de otra caja ya están registrados");
                }
                return existente;
            } else {
                throw new IllegalStateException("El alta inicial solo está disponible en una instalación vacía");
            }
        } finally {
            if (pin != null) {
                Arrays.fill(pin, '\0');
            }
        }
    }
}
