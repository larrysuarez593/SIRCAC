package com.larrysuarez.sirca.data.local;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.MovimientoCaja;

/** Convierte filas del libro de caja en movimientos de dominio validados. */
final class MovimientoCajaMapper {

    private MovimientoCajaMapper() { }

    static MovimientoCaja aDominio(MovimientoCajaEntity entity) {
        if (entity == null || entity.prestamoId == null) {
            throw new IllegalStateException("El movimiento no tiene un préstamo asociado");
        }
        try {
            return MovimientoCaja.restaurarPersistido(
                    entity.id,
                    entity.socioId,
                    entity.nombreCaja,
                    Dinero.de(entity.monto),
                    entity.referenciaId,
                    entity.prestamoId,
                    entity.tipo,
                    entity.registradoPor,
                    entity.fecha
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new IllegalStateException("El movimiento almacenado contiene datos inválidos", exception);
        }
    }
}
