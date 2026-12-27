package com.larrysuarez.sirca.caja.datos.locales;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja;

/** Convierte filas del libro de caja en movimientos de dominio validados. */
final class MovimientoCajaMapper {

    private MovimientoCajaMapper() { }

    static MovimientoCaja aDominio(MovimientoCajaEntity entity) {
        if (entity == null || (entity.prestamoId == null
                && !MovimientoCaja.TIPO_AHORRO.equals(entity.tipo)
                && !MovimientoCaja.TIPO_APORTACION_ORDINARIA.equals(entity.tipo))) {
            throw new IllegalStateException("El movimiento no tiene préstamo ni aporte asociado");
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
