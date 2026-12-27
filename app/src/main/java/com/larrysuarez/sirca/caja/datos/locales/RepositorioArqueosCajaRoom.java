package com.larrysuarez.sirca.caja.datos.locales;

import com.larrysuarez.sirca.data.local.AppDatabase;
import com.larrysuarez.sirca.caja.datos.locales.SaldoCustodiaEfectivo;
import com.larrysuarez.sirca.caja.datos.locales.RepositorioMovimientosCajaRoom;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioArqueosCaja;
import com.larrysuarez.sirca.domain.comun.util.Dinero;
import java.util.ArrayList;
import java.util.List;

public final class RepositorioArqueosCajaRoom implements RepositorioArqueosCaja {
    private static final int LIMITE_MAXIMO = 200;
    private final AppDatabase db;
    private final ArqueoCajaDao dao;

    public RepositorioArqueosCajaRoom(AppDatabase db) {
        if (db == null) throw new IllegalArgumentException("db no puede ser null");
        this.db = db;
        this.dao = db.arqueoCajaDao();
    }

    @Override public ArqueoCaja registrar(String caja, String operadorId, Dinero contado,
                                          String observaciones, long fechaMillis) {
        if (caja == null || caja.trim().isEmpty() || operadorId == null || operadorId.trim().isEmpty()
                || contado == null || fechaMillis <= 0L) {
            throw new IllegalArgumentException("Los datos del arqueo son obligatorios");
        }
        final ArqueoCaja[] resultado = new ArqueoCaja[1];
        db.runInTransaction(() -> {
            SocioEntity operador = db.socioDao().obtenerPorId(operadorId.trim());
            if (operador == null || !operador.activo || operador.eliminado
                    || !operador.nombreCaja.equalsIgnoreCase(caja.trim())
                    || !("PRESIDENTE".equals(operador.cargo)
                    || "VICEPRESIDENTE".equals(operador.cargo)
                    || "TESORERO".equals(operador.cargo)
                    || "COMITE_FISCALIZACION".equals(operador.cargo))) {
                throw new IllegalStateException("El operador del arqueo no está activo en esta caja");
            }
            Dinero esperado = new RepositorioMovimientosCajaRoom(db).calcularLiquidezCaja(caja)
                    .restar(SaldoCustodiaEfectivo.sumar(daoMontosPendientes(caja)));
            ArqueoCaja arqueo = ArqueoCaja.crear(caja, operadorId, esperado,
                    contado, observaciones, fechaMillis);
            dao.insertar(ArqueoCajaMapper.deDominio(arqueo));
            resultado[0] = arqueo;
        });
        return resultado[0];
    }

    private List<String> daoMontosPendientes(String caja) {
        return db.transferenciaEfectivoDao().listarMontosPendientes(caja.trim());
    }

    @Override public List<ArqueoCaja> listarPorCaja(String caja, int limite) {
        if (caja == null || caja.trim().isEmpty() || limite <= 0 || limite > LIMITE_MAXIMO) {
            throw new IllegalArgumentException("La caja y el límite deben ser válidos");
        }
        List<ArqueoCajaEntity> filas = dao.listarPorCaja(caja.trim(), limite);
        List<ArqueoCaja> arqueos = new ArrayList<>(filas.size());
        for (ArqueoCajaEntity fila : filas) arqueos.add(ArqueoCajaMapper.aDominio(fila));
        return arqueos;
    }
}
