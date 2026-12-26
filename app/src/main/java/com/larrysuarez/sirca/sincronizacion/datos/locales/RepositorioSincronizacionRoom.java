package com.larrysuarez.sirca.sincronizacion.datos.locales;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.RepositorioSincronizacion;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Implementación Room de la bandeja de salida de sincronización.
 */
public class RepositorioSincronizacionRoom implements RepositorioSincronizacion {

    private final CambioPendienteDao dao;

    public RepositorioSincronizacionRoom(CambioPendienteDao dao) {
        this.dao = Objects.requireNonNull(dao, "dao es obligatorio");
    }

    @Override
    public void encolarCambio(CambioPendiente cambio) {
        dao.insertar(CambioPendienteMapper.aEntidad(cambio));
    }

    @Override
    public List<CambioPendiente> obtenerPendientes(int limite) {
        List<CambioPendienteEntity> entidades = dao.obtenerPendientes(limite);
        List<CambioPendiente> resultado = new ArrayList<>(entidades.size());
        for (CambioPendienteEntity entidad : entidades) {
            resultado.add(CambioPendienteMapper.aModelo(entidad));
        }
        return resultado;
    }

    @Override
    public void marcarSincronizado(String cambioId) {
        dao.marcarSincronizado(cambioId);
    }

    @Override
    public void marcarConflicto(String cambioId, String codigoConflicto) {
        dao.marcarConflicto(cambioId, codigoConflicto);
    }

    @Override
    public int contarPendientes() {
        return dao.contarPendientes();
    }
}
