package com.larrysuarez.sirca.socios.datos.locales;

import android.database.sqlite.SQLiteConstraintException;

import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.sincronizacion.casosdeuso.EncolarCambioSyncUseCase;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Optional;
import java.util.ArrayList;
import java.util.List;

/** Implementa el catálogo de socios y cargos activos con Room. */
public final class RepositorioSociosRoom implements RepositorioSocios {

    private final SocioDao dao;
    private final EncolarCambioSyncUseCase encolarCambioSync;

    /** Crea el repositorio con el DAO que comparte la base cifrada. */
    public RepositorioSociosRoom(SocioDao dao) {
        this(dao, null);
    }

    /** Crea el repositorio con soporte opcional para encolar cambios en la bandeja de salida. */
    public RepositorioSociosRoom(SocioDao dao, EncolarCambioSyncUseCase encolarCambioSync) {
        if (dao == null) {
            throw new IllegalArgumentException("dao no puede ser null");
        }
        this.dao = dao;
        this.encolarCambioSync = encolarCambioSync;
    }

    @Override
    public Optional<Socio> obtenerPorId(String socioId) {
        String id = validarId(socioId);
        SocioEntity entity = dao.obtenerPorId(id);
        return entity == null ? Optional.empty() : Optional.of(SocioMapper.aDominio(entity));
    }

    @Override
    public Optional<Socio> obtenerActivoPorDniYCaja(String dni, String nombreCaja) {
        SocioEntity entity = dao.buscarActivoPorDniYCaja(
                validarTexto(dni, "dni"), validarTexto(nombreCaja, "nombreCaja")
        );
        return entity == null ? Optional.empty() : Optional.of(SocioMapper.aDominio(entity));
    }

    @Override
    public boolean haySociosRegistrados() {
        return dao.contarSociosNoEliminados() > 0;
    }

    @Override
    public Optional<Cargo> obtenerCargoActivo(String socioId) {
        String id = validarId(socioId);
        String cargoGuardado = dao.obtenerCargoActivo(id);
        if (cargoGuardado == null) {
            return Optional.empty();
        }

        try {
            return Optional.of(Cargo.valueOf(cargoGuardado));
        } catch (IllegalArgumentException exception) {
            // Un valor alterado nunca se convierte en un cargo con permisos.
            throw new IllegalStateException("El cargo almacenado para el socio no es válido", exception);
        }
    }

    @Override
    public List<Socio> listarCustodiosActivosPorCaja(String nombreCaja) {
        List<SocioEntity> filas = dao.listarCustodiosActivos(validarTexto(nombreCaja, "nombreCaja"));
        List<Socio> custodios = new ArrayList<>(filas.size());
        for (SocioEntity fila : filas) custodios.add(SocioMapper.aDominio(fila));
        return custodios;
    }

    @Override
    public List<Socio> listarPorCaja(String nombreCaja) {
        List<SocioEntity> filas = dao.listarPorCaja(validarTexto(nombreCaja, "nombreCaja"));
        List<Socio> resultado = new ArrayList<>(filas.size());
        for (SocioEntity fila : filas) resultado.add(SocioMapper.aDominio(fila));
        return resultado;
    }

    @Override
    public boolean tieneCargoActivoPorCaja(String nombreCaja, Cargo cargo) {
        if (cargo == null) throw new IllegalArgumentException("cargo es obligatorio");
        return dao.contarCargoActivo(validarTexto(nombreCaja, "nombreCaja"), cargo.name()) > 0;
    }

    @Override
    public boolean existeDniPorCaja(String nombreCaja, String dni) {
        return dao.contarDocumento(validarTexto(nombreCaja, "nombreCaja"), validarTexto(dni, "dni")) > 0;
    }

    @Override
    public List<Socio> listarTodos() {
        List<SocioEntity> filas = dao.listarTodos();
        List<Socio> resultado = new ArrayList<>(filas.size());
        for (SocioEntity fila : filas) resultado.add(SocioMapper.aDominio(fila));
        return resultado;
    }

    @Override
    public synchronized void guardar(Socio socio) {
        if (socio == null) {
            throw new IllegalArgumentException("socio no puede ser null");
        }

        SocioEntity entity = SocioMapper.deDominio(socio);
        try {
            if (dao.buscarFilaPorId(entity.id) == null) {
                dao.insertar(entity);
            } else if (dao.actualizar(entity) != 1) {
                throw new IllegalStateException("No se encontró el socio que debía actualizarse");
            }
            encolarCambioSocio(entity);
        } catch (SQLiteConstraintException exception) {
            throw new IllegalStateException(
                    "El DNI ya está registrado en esa caja rural",
                    exception
            );
        }
    }

    private void encolarCambioSocio(SocioEntity entity) {
        if (encolarCambioSync == null) {
            return;
        }
        try {
            JSONObject datos = new JSONObject();
            datos.put("id", entity.id);
            datos.put("nombreCaja", entity.nombreCaja);
            datos.put("dni", entity.dni);
            datos.put("nombre", entity.nombre);
            datos.put("cargo", entity.cargo);
            datos.put("activo", entity.activo);
            long ahora = System.currentTimeMillis();
            encolarCambioSync.ejecutar("socio", entity.id, ahora, ahora, false, datos.toString());
        } catch (JSONException e) {
            throw new IllegalStateException("No se pudo serializar el cambio de socio", e);
        }
    }

    /** Rechaza identificadores ausentes antes de consultar el almacenamiento. */
    private static String validarId(String socioId) {
        if (socioId == null || socioId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del socio no puede estar vacío");
        }
        return socioId.trim();
    }

    private static String validarTexto(String valor, String nombreCampo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(nombreCampo + " no puede estar vacío");
        }
        return valor.trim();
    }
}
