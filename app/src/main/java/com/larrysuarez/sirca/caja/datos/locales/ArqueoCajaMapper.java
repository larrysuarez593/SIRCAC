package com.larrysuarez.sirca.caja.datos.locales;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja;

final class ArqueoCajaMapper {
    private ArqueoCajaMapper() {}

    static ArqueoCajaEntity deDominio(ArqueoCaja arqueo) {
        ArqueoCajaEntity fila = new ArqueoCajaEntity();
        fila.id = arqueo.getId();
        fila.nombreCaja = arqueo.getNombreCaja();
        fila.realizadoPor = arqueo.getRealizadoPor();
        fila.saldoEsperado = arqueo.getSaldoEsperado().toString();
        fila.efectivoContado = arqueo.getEfectivoContado().toString();
        fila.diferencia = arqueo.getDiferencia().toString();
        fila.observaciones = arqueo.getObservaciones();
        fila.fechaMillis = arqueo.getFechaMillis();
        return fila;
    }

    static ArqueoCaja aDominio(ArqueoCajaEntity fila) {
        ArqueoCaja arqueo = ArqueoCaja.restaurar(fila.id, fila.nombreCaja, fila.realizadoPor,
                Dinero.de(fila.saldoEsperado), Dinero.de(fila.efectivoContado),
                fila.observaciones, fila.fechaMillis);
        if (!arqueo.getDiferencia().equals(Dinero.de(fila.diferencia))) {
            throw new IllegalStateException("El arqueo almacenado tiene una diferencia inconsistente");
        }
        return arqueo;
    }
}
