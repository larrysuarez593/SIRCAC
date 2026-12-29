package com.larrysuarez.sirca.domain.socios.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioCustodiaEfectivo;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.ConfigurarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.PoliticaDeAcceso;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

/** Administra altas, cargos y estado de socios con la política RBAC vigente. */
public final class GestionarSociosUseCase {
    private final RepositorioSocios socios;
    private final GestorSesion sesiones;
    private final ConfigurarPinUseCase configurarPin;
    private final RepositorioCustodiaEfectivo custodia;

    public GestionarSociosUseCase(RepositorioSocios socios, GestorSesion sesiones,
                                  ConfigurarPinUseCase configurarPin,
                                  RepositorioCustodiaEfectivo custodia) {
        this.socios = Objects.requireNonNull(socios);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.configurarPin = Objects.requireNonNull(configurarPin);
        this.custodia = Objects.requireNonNull(custodia);
    }

    public Socio registrar(String dni, String nombre, String telefono, Cargo cargo,
                           char[] pinInicial, long ahoraEpochMillis, long ahoraMonotonoMillis) {
        try {
            Socio actor = actor(ahoraMonotonoMillis);
            if (dni == null || dni.trim().isEmpty() || nombre == null || nombre.trim().isEmpty()
                    || cargo == null || pinInicial == null || ahoraEpochMillis <= 0L) {
                throw new IllegalArgumentException("Completa los datos del socio, cargo y PIN inicial");
            }
            validarAsignacion(actor, cargo);
            if (socios.existeDniPorCaja(actor.getNombreCaja(), dni.trim())) {
                throw new IllegalArgumentException("Ese documento ya está registrado en esta caja");
            }
            if (esCargoUnico(cargo) && socios.tieneCargoActivoPorCaja(actor.getNombreCaja(), cargo)) {
                throw new IllegalStateException("La caja ya tiene una persona activa con ese cargo");
            }
            String id = UUID.randomUUID().toString();
            if (!configurarPin.ejecutar(id, pinInicial)) {
                throw new IllegalStateException("No se pudo configurar el PIN inicial del socio");
            }
            Socio nuevo = new Socio(id, dni.trim(), nombre.trim(), telefono, cargo,
                    actor.getNombreCaja(), true, ahoraEpochMillis, ahoraEpochMillis, false);
            socios.guardar(nuevo);
            return nuevo;
        } finally {
            if (pinInicial != null) Arrays.fill(pinInicial, '\0');
        }
    }

    public Socio cambiarCargo(String socioId, Cargo nuevoCargo, long ahoraMillis,
                              long ahoraMonotonoMillis) {
        Socio actor = actor(ahoraMonotonoMillis);
        Socio objetivo = objetivo(socioId, actor);
        if (actor.getId().equals(objetivo.getId())) {
            throw new SecurityException("No puedes cambiar tu propio cargo");
        }
        validarAsignacion(actor, nuevoCargo);
        validarAsignacion(actor, objetivo.getCargo());
        if (objetivo.puede(Permiso.CUSTODIAR_EFECTIVO)
                && nuevoCargo != objetivo.getCargo()) validarCustodiaVacia(objetivo);
        if (objetivo.esActivo() && esCargoUnico(nuevoCargo)
                && objetivo.getCargo() != nuevoCargo
                && socios.tieneCargoActivoPorCaja(actor.getNombreCaja(), nuevoCargo)) {
            throw new IllegalStateException("La caja ya tiene una persona activa con ese cargo");
        }
        Socio actualizado = copiar(objetivo, nuevoCargo, objetivo.esActivo(), ahoraMillis);
        socios.guardar(actualizado);
        return actualizado;
    }

    public Socio cambiarEstado(String socioId, boolean activo, long ahoraMillis,
                               long ahoraMonotonoMillis) {
        Socio actor = actor(ahoraMonotonoMillis);
        Socio objetivo = objetivo(socioId, actor);
        if (actor.getId().equals(objetivo.getId())) {
            throw new SecurityException("No puedes cambiar tu propio estado de acceso");
        }
        validarAsignacion(actor, objetivo.getCargo());
        if (!activo && objetivo.puede(Permiso.CUSTODIAR_EFECTIVO)) validarCustodiaVacia(objetivo);
        if (activo && esCargoUnico(objetivo.getCargo())
                && socios.tieneCargoActivoPorCaja(actor.getNombreCaja(), objetivo.getCargo())) {
            throw new IllegalStateException("La caja ya tiene una persona activa con ese cargo");
        }
        Socio actualizado = copiar(objetivo, objetivo.getCargo(), activo, ahoraMillis);
        socios.guardar(actualizado);
        return actualizado;
    }

    private Socio actor(long ahoraMonotonoMillis) {
        SesionAutenticada sesion = sesiones.obtenerSesionActiva(ahoraMonotonoMillis)
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada"));
        Socio actor = socios.obtenerPorId(sesion.getSocioId())
                .orElseThrow(() -> new SecurityException("El usuario no existe o está inactivo"));
        if (!actor.puede(Permiso.GESTIONAR_SOCIOS)) {
            throw new SecurityException("El cargo actual no puede administrar socios");
        }
        return actor;
    }

    private Socio objetivo(String id, Socio actor) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("El socio es obligatorio");
        Socio objetivo = socios.obtenerPorId(id.trim())
                .orElseThrow(() -> new IllegalArgumentException("El socio no existe"));
        if (!actor.getNombreCaja().equalsIgnoreCase(objetivo.getNombreCaja())) {
            throw new SecurityException("El socio pertenece a otra caja rural");
        }
        return objetivo;
    }

    private static void validarAsignacion(Socio actor, Cargo cargo) {
        if (cargo == null || !PoliticaDeAcceso.puedeAsignarCargo(actor.getCargo(), cargo)) {
            throw new SecurityException("Tu cargo no puede asignar ese perfil");
        }
    }

    private static Socio copiar(Socio original, Cargo cargo, boolean activo, long ahora) {
        if (ahora <= 0L) throw new IllegalArgumentException("La fecha debe ser válida");
        return new Socio(original.getId(), original.getDni(), original.getNombre(),
                original.getTelefono(), cargo, original.getNombreCaja(), activo,
                original.getCreadoEnMillis(), ahora, original.estaEliminado());
    }

    private static boolean esCargoUnico(Cargo cargo) {
        return cargo == Cargo.PRESIDENTE || cargo == Cargo.VICEPRESIDENTE || cargo == Cargo.TESORERO;
    }

    private void validarCustodiaVacia(Socio custodio) {
        if (!custodia.calcularSaldoDisponible(custodio.getNombreCaja(), custodio.getId())
                .equals(Dinero.de("0.00"))
                || custodia.tieneTransferenciasPendientes(custodio.getNombreCaja(), custodio.getId())) {
            throw new IllegalStateException("Antes de cambiar o desactivar el cargo, entrega el efectivo y resuelve las transferencias pendientes");
        }
    }
}
