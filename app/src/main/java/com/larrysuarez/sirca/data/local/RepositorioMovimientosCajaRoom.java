package com.larrysuarez.sirca.data.local;

import com.larrysuarez.sirca.domain.model.MovimientoCaja;
import com.larrysuarez.sirca.domain.model.RepositorioMovimientosCaja;

import java.util.ArrayList;
import java.util.List;

/** Lee ingresos y egresos persistidos en la base cifrada. */
public final class RepositorioMovimientosCajaRoom implements RepositorioMovimientosCaja {

    private static final int LIMITE_MAXIMO = 200;
    private final MovimientoCajaDao dao;

    public RepositorioMovimientosCajaRoom(MovimientoCajaDao dao) {
        if (dao == null) {
            throw new IllegalArgumentException("dao no puede ser null");
        }
        this.dao = dao;
    }

    @Override
    public List<MovimientoCaja> listarPorCaja(String nombreCaja, int limite) {
        return convertir(dao.listarPorCaja(validarTexto(nombreCaja, "nombreCaja"), validarLimite(limite)));
    }

    @Override
    public List<MovimientoCaja> listarPorPrestamo(String prestamoId, int limite) {
        return convertir(dao.listarPorPrestamo(validarTexto(prestamoId, "prestamoId"), validarLimite(limite)));
    }

    private static List<MovimientoCaja> convertir(List<MovimientoCajaEntity> filas) {
        List<MovimientoCaja> movimientos = new ArrayList<>(filas.size());
        for (MovimientoCajaEntity fila : filas) {
            movimientos.add(MovimientoCajaMapper.aDominio(fila));
        }
        return movimientos;
    }

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío");
        }
        return valor.trim();
    }

    private static int validarLimite(int limite) {
        if (limite <= 0 || limite > LIMITE_MAXIMO) {
            throw new IllegalArgumentException("El límite debe estar entre 1 y " + LIMITE_MAXIMO);
        }
        return limite;
    }
}
