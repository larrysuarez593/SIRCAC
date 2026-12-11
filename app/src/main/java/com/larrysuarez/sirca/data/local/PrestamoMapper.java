package com.larrysuarez.sirca.data.local;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.EstadoPrestamo;
import com.larrysuarez.sirca.domain.model.Prestamo;
import com.larrysuarez.sirca.domain.model.MovimientoCaja;
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo;
import com.larrysuarez.sirca.domain.security.Cargo;

import java.util.ArrayList;
import java.util.List;

/** Convierte importes decimales y votos entre Room y el dominio. */
final class PrestamoMapper {

    private PrestamoMapper() {
    }

    /** Convierte una fila local y sus votos en un préstamo validado. */
    static Prestamo aDominio(PrestamoEntity entity, List<VotoAprobacionEntity> entidadesVotos) {
        if (entity == null || entidadesVotos == null) {
            throw new IllegalArgumentException("La entidad y los votos son obligatorios");
        }

        try {
            List<VotoAprobacionPrestamo> votos = new ArrayList<>();
            for (VotoAprobacionEntity voto : entidadesVotos) {
                votos.add(VotoAprobacionPrestamo.restaurarPersistido(
                        voto.prestamoId,
                        voto.miembroId,
                        Cargo.valueOf(voto.cargo),
                        Dinero.de(voto.montoPropuesto)
                ));
            }

            return Prestamo.restaurarPersistido(
                    entity.id,
                    entity.socioId,
                    entity.nombreCaja,
                    entity.fechaSolicitud,
                    Dinero.de(entity.montoSolicitado),
                    Dinero.de(entity.montoBase),
                    entity.plazoMeses,
                    EstadoPrestamo.valueOf(entity.estado),
                    Dinero.de(entity.saldoPendiente),
                    entity.proximoVencimiento,
                    Dinero.de(entity.moraPendiente),
                    Dinero.de(entity.interesPendiente),
                    votos
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new IllegalStateException("El préstamo almacenado contiene datos inválidos", exception);
        }
    }

    /** Convierte un préstamo en una fila con sello de actualización pendiente. */
    static PrestamoEntity deDominio(Prestamo prestamo, long actualizadoEn) {
        if (prestamo == null) {
            throw new IllegalArgumentException("El préstamo no puede ser null");
        }
        PrestamoEntity entity = new PrestamoEntity();
        entity.id = prestamo.getId();
        entity.socioId = prestamo.getSocioId();
        entity.nombreCaja = prestamo.getNombreCaja();
        entity.montoSolicitado = prestamo.getMontoSolicitado().toString();
        entity.montoBase = prestamo.getMontoBase().toString();
        entity.plazoMeses = prestamo.getPlazoMeses();
        entity.fechaSolicitud = prestamo.getFechaSolicitudMillis();
        entity.estado = prestamo.getEstado().name();
        entity.saldoPendiente = prestamo.getSaldoPendiente().toString();
        entity.proximoVencimiento = prestamo.getProximoVencimiento();
        entity.moraPendiente = prestamo.getMoraPendiente().toString();
        entity.interesPendiente = prestamo.getInteresPendiente().toString();
        entity.actualizadoEn = actualizadoEn;
        entity.eliminado = false;
        entity.estadoSync = "PENDIENTE";
        return entity;
    }

    /** Convierte un voto de dominio en su fila relacional. */
    static VotoAprobacionEntity votoDeDominio(VotoAprobacionPrestamo voto) {
        VotoAprobacionEntity entity = new VotoAprobacionEntity();
        entity.prestamoId = voto.getPrestamoId();
        entity.miembroId = voto.getMiembroId();
        entity.cargo = voto.getCargo().name();
        entity.montoPropuesto = voto.getMontoPropuesto().toString();
        return entity;
    }

    /** Convierte el egreso de dominio en una fila pendiente de sincronización. */
    static MovimientoCajaEntity movimientoDeDominio(MovimientoCaja movimiento, long actualizadoEn) {
        MovimientoCajaEntity entity = new MovimientoCajaEntity();
        entity.id = movimiento.getId();
        entity.socioId = movimiento.getSocioId();
        entity.nombreCaja = movimiento.getNombreCaja();
        entity.monto = movimiento.getMonto().toString();
        entity.tipo = movimiento.getTipo();
        entity.referenciaId = movimiento.getReferenciaId();
        entity.prestamoId = movimiento.getPrestamoId();
        entity.registradoPor = movimiento.getRegistradoPor();
        entity.fecha = movimiento.getFechaMillis();
        entity.actualizadoEn = actualizadoEn;
        entity.eliminado = false;
        entity.estadoSync = "PENDIENTE";
        return entity;
    }
}
