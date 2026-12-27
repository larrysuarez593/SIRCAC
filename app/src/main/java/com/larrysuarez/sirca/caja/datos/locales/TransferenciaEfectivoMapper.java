package com.larrysuarez.sirca.caja.datos.locales;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo;

final class TransferenciaEfectivoMapper {
    private TransferenciaEfectivoMapper() {}

    static TransferenciaEfectivoEntity deDominio(TransferenciaEfectivo transferencia) {
        TransferenciaEfectivoEntity fila = new TransferenciaEfectivoEntity();
        fila.id = transferencia.getId();
        fila.nombreCaja = transferencia.getNombreCaja();
        fila.remitenteId = transferencia.getRemitenteId();
        fila.destinatarioId = transferencia.getDestinatarioId();
        fila.monto = transferencia.getMonto().toString();
        fila.estado = transferencia.getEstado().name();
        fila.creadaEnMillis = transferencia.getCreadaEnMillis();
        fila.resueltaEnMillis = transferencia.getResueltaEnMillis();
        fila.resueltaPor = transferencia.getResueltaPor();
        return fila;
    }

    static TransferenciaEfectivo aDominio(TransferenciaEfectivoEntity fila) {
        return TransferenciaEfectivo.restaurar(fila.id, fila.nombreCaja, fila.remitenteId,
                fila.destinatarioId, Dinero.de(fila.monto),
                TransferenciaEfectivo.Estado.valueOf(fila.estado), fila.creadaEnMillis,
                fila.resueltaEnMillis, fila.resueltaPor);
    }
}
