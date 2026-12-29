package com.larrysuarez.sirca.prestamos.datos.locales;

import com.larrysuarez.sirca.caja.datos.locales.MovimientoCajaEntity;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo;
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.VotoAprobacionPrestamo;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;

import java.util.ArrayList;
import java.util.List;

/** Convierte entidades Room de préstamos y votos a objetos de dominio y viceversa. */
public final class PrestamoMapper {

    private PrestamoMapper() {
    }

    static Prestamo aDominio(PrestamoEntity entity, List<VotoAprobacionEntity> entidadesVotos) {
        if (entity == null || entidadesVotos == null) {
            throw new IllegalArgumentException("La entidad y los votos son obligatorios");
        }
        try {
            List<VotoAprobacionPrestamo> votos = convertirVotos(entidadesVotos);
            return Prestamo.restaurarPersistido(
                    entity.id, entity.socioId, entity.nombreCaja, entity.fechaSolicitud,
                    Dinero.de(entity.montoSolicitado), Dinero.de(entity.montoBase),
                    entity.plazoMeses, EstadoPrestamo.valueOf(entity.estado),
                    Dinero.de(entity.saldoPendiente), entity.proximoVencimiento,
                    Dinero.de(entity.moraPendiente), Dinero.de(entity.interesPendiente), votos
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new IllegalStateException("El préstamo almacenado contiene datos inválidos", exception);
        }
    }

    private static List<VotoAprobacionPrestamo> convertirVotos(List<VotoAprobacionEntity> entidadesVotos) {
        List<VotoAprobacionPrestamo> votos = new ArrayList<>();
        for (VotoAprobacionEntity voto : entidadesVotos) {
            votos.add(VotoAprobacionPrestamo.restaurarPersistido(
                    voto.prestamoId,
                    voto.miembroId,
                    Cargo.valueOf(voto.cargo),
                    Dinero.de(voto.montoPropuesto)
            ));
        }
        return votos;
    }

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

    static VotoAprobacionEntity votoDeDominio(VotoAprobacionPrestamo voto) {
        VotoAprobacionEntity entity = new VotoAprobacionEntity();
        entity.prestamoId = voto.getPrestamoId();
        entity.miembroId = voto.getMiembroId();
        entity.cargo = voto.getCargo().name();
        entity.montoPropuesto = voto.getMontoPropuesto().toString();
        return entity;
    }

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
