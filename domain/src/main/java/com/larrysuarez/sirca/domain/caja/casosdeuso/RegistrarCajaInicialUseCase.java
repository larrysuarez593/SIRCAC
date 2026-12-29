package com.larrysuarez.sirca.domain.caja.casosdeuso;

import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioDatosCaja;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

/** Crea una caja y su primera cuenta presidencial solo en una instalación vacía. */
public final class RegistrarCajaInicialUseCase {

    private final RepositorioSocios socios;
    private final RepositorioDatosCaja datosCaja;
    private final ConfigurarPinUseCase configurarPin;

    public RegistrarCajaInicialUseCase(
            RepositorioSocios socios,
            RepositorioDatosCaja datosCaja,
            ConfigurarPinUseCase configurarPin
    ) {
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.datosCaja = Objects.requireNonNull(datosCaja, "datosCaja no puede ser null");
        this.configurarPin = Objects.requireNonNull(configurarPin, "configurarPin no puede ser null");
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
            if (datosCaja.obtener().isPresent() || socios.haySociosRegistrados()) {
                throw new IllegalStateException("El alta inicial solo está disponible en una instalación vacía");
            }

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
        } finally {
            if (pin != null) {
                Arrays.fill(pin, '\0');
            }
        }
    }
}
