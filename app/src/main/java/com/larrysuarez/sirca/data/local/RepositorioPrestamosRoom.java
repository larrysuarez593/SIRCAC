package com.larrysuarez.sirca.data.local;

import android.database.sqlite.SQLiteConstraintException;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.EstadoPrestamo;
import com.larrysuarez.sirca.domain.model.MovimientoCaja;
import com.larrysuarez.sirca.domain.model.Prestamo;
import com.larrysuarez.sirca.domain.repository.RepositorioPrestamos;
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Repositorio cifrado de préstamos; guarda cada saldo y sus votos en una transacción. */
public final class RepositorioPrestamosRoom implements RepositorioPrestamos {

    private final AppDatabase baseDatos;
    private final PrestamoDao prestamoDao;
    private final SocioDao socioDao;

    /** Crea el repositorio con la base Room cifrada. */
    public RepositorioPrestamosRoom(AppDatabase baseDatos) {
        if (baseDatos == null) {
            throw new IllegalArgumentException("baseDatos no puede ser null");
        }
        this.baseDatos = baseDatos;
        this.prestamoDao = baseDatos.prestamoDao();
        this.socioDao = baseDatos.socioDao();
    }

    @Override
    public Optional<Prestamo> obtenerPorId(String prestamoId) {
        PrestamoEntity entity = prestamoDao.obtenerPorId(validarTexto(prestamoId, "prestamoId"));
        return entity == null ? Optional.empty() : Optional.of(aDominio(entity));
    }

    @Override
    public List<Prestamo> listarPorSocio(String socioId) {
        return convertir(prestamoDao.listarPorSocio(validarTexto(socioId, "socioId")));
    }

    @Override
    public Optional<Prestamo> obtenerProximoVencimientoPorSocio(String socioId) {
        Prestamo proximo = null;
        for (Prestamo prestamo : listarPorSocio(socioId)) {
            if (prestamo.getEstado() != EstadoPrestamo.DESEMBOLSADO
                    || !prestamo.getSaldoPendiente().esPositivo()
                    || prestamo.getProximoVencimiento() <= 0L) {
                continue;
            }
            if (proximo == null || prestamo.getProximoVencimiento()
                    < proximo.getProximoVencimiento()) {
                proximo = prestamo;
            }
        }
        return Optional.ofNullable(proximo);
    }

    @Override
    public List<Prestamo> listarPorCaja(String nombreCaja) {
        return convertir(prestamoDao.listarPorCaja(validarTexto(nombreCaja, "nombreCaja")));
    }

    @Override
    public Dinero calcularCarteraActivaCaja(String nombreCaja) {
        Dinero total = Dinero.de("0.00");
        for (Prestamo prestamo : listarPorCaja(nombreCaja)) {
            if (prestamo.getEstado() == EstadoPrestamo.DESEMBOLSADO) {
                total = total.sumar(prestamo.getSaldoPendiente());
            }
        }
        return total;
    }

    @Override
    public synchronized void guardar(Prestamo prestamo) {
        if (prestamo == null) {
            throw new IllegalArgumentException("prestamo no puede ser null");
        }
        String socioId = validarTexto(prestamo.getSocioId(), "socioId");
        String nombreCaja = validarTexto(prestamo.getNombreCaja(), "nombreCaja");

        try {
            baseDatos.runInTransaction(() -> {
                PrestamoEntity filaExistente = prestamoDao.buscarFilaPorId(prestamo.getId());
                SocioEntity socio = socioDao.buscarFilaPorId(socioId);
                if (socio == null || !socio.nombreCaja.equalsIgnoreCase(nombreCaja)) {
                    throw new IllegalStateException(
                            "El socio titular no pertenece a la caja rural del préstamo"
                    );
                }
                if (filaExistente == null && (!socio.activo || socio.eliminado)) {
                    throw new IllegalStateException("Solo un socio activo puede solicitar un préstamo");
                }
                if (filaExistente != null && filaExistente.eliminado) {
                    throw new IllegalStateException("No se puede modificar un préstamo eliminado");
                }
                if (filaExistente != null
                        && (!filaExistente.socioId.equals(socioId)
                        || !filaExistente.nombreCaja.equalsIgnoreCase(nombreCaja))) {
                    throw new IllegalStateException("No se puede cambiar el titular de un préstamo existente");
                }

                PrestamoEntity entity = PrestamoMapper.deDominio(
                        prestamo,
                        System.currentTimeMillis()
                );
                if (filaExistente == null) {
                    prestamoDao.insertar(entity);
                } else if (prestamoDao.actualizar(entity) != 1) {
                    throw new IllegalStateException("No se encontró el préstamo que debía actualizarse");
                }

                prestamoDao.eliminarVotos(prestamo.getId());
                List<VotoAprobacionEntity> votos = new ArrayList<>();
                for (VotoAprobacionPrestamo voto : prestamo.getAprobaciones()) {
                    if (!prestamo.getId().equals(voto.getPrestamoId())) {
                        throw new IllegalArgumentException("Un voto pertenece a otro préstamo");
                    }
                    votos.add(PrestamoMapper.votoDeDominio(voto));
                }
                if (!votos.isEmpty()) {
                    prestamoDao.insertarVotos(votos);
                }
            });
        } catch (SQLiteConstraintException exception) {
            throw new IllegalStateException(
                    "No se pudo guardar el préstamo por un conflicto de integridad",
                    exception
            );
        }
    }

    @Override
    public synchronized void guardarDesembolso(Prestamo prestamo, MovimientoCaja movimiento) {
        if (prestamo == null || movimiento == null) {
            throw new IllegalArgumentException("El préstamo y el movimiento son obligatorios");
        }
        if (!prestamo.getId().equals(movimiento.getReferenciaId())
                || !prestamo.getId().equals(movimiento.getPrestamoId())
                || !MovimientoCaja.TIPO_DESEMBOLSO.equals(movimiento.getTipo())
                || !prestamo.getSocioId().equals(movimiento.getSocioId())
                || !prestamo.getNombreCaja().equalsIgnoreCase(movimiento.getNombreCaja())
                || !Dinero.de("0.00").restar(prestamo.getMontoBase()).equals(movimiento.getMonto())
                || prestamo.getEstado() != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalArgumentException("El asiento no coincide con el préstamo desembolsado");
        }
        baseDatos.runInTransaction(() -> {
            PrestamoEntity existente = prestamoDao.buscarFilaPorId(prestamo.getId());
            if (existente == null || existente.eliminado
                    || !EstadoPrestamo.EN_PAPELEO.name().equals(existente.estado)) {
                throw new IllegalStateException("Solo se puede desembolsar un préstamo en papeleo");
            }
            Dinero saldoCustodio = SaldoCustodiaEfectivo.disponible(
                    movimiento.getNombreCaja(), movimiento.getRegistradoPor(),
                    baseDatos.movimientoCajaDao(), baseDatos.transferenciaEfectivoDao(),
                    baseDatos.aperturaCustodiaDao());
            if (saldoCustodio.restar(prestamo.getMontoBase()).esNegativo()) {
                throw new IllegalStateException("El custodio no tiene saldo suficiente para desembolsar este préstamo");
            }
            if (prestamoDao.actualizar(PrestamoMapper.deDominio(prestamo, System.currentTimeMillis())) != 1) {
                throw new IllegalStateException("No se encontró el préstamo que debía desembolsarse");
            }
            prestamoDao.insertarMovimiento(
                    PrestamoMapper.movimientoDeDominio(movimiento, System.currentTimeMillis())
            );
        });
    }

    @Override
    public synchronized void guardarPago(Prestamo prestamo, MovimientoCaja movimiento) {
        if (prestamo == null || movimiento == null) {
            throw new IllegalArgumentException("El préstamo y el movimiento son obligatorios");
        }
        if (!prestamo.getId().equals(movimiento.getPrestamoId())
                || !MovimientoCaja.TIPO_PAGO_CUOTA.equals(movimiento.getTipo())
                || !prestamo.getSocioId().equals(movimiento.getSocioId())
                || !prestamo.getNombreCaja().equalsIgnoreCase(movimiento.getNombreCaja())
                || !movimiento.getMonto().esPositivo()
                || (prestamo.getEstado() != EstadoPrestamo.DESEMBOLSADO
                && prestamo.getEstado() != EstadoPrestamo.CANCELADO)) {
            throw new IllegalArgumentException("El movimiento no coincide con el pago registrado");
        }
        baseDatos.runInTransaction(() -> {
            PrestamoEntity existente = prestamoDao.buscarFilaPorId(prestamo.getId());
            if (existente == null || existente.eliminado
                    || !EstadoPrestamo.DESEMBOLSADO.name().equals(existente.estado)) {
                throw new IllegalStateException("Solo se puede registrar un pago de préstamo desembolsado");
            }
            if (prestamoDao.actualizar(PrestamoMapper.deDominio(prestamo, System.currentTimeMillis())) != 1) {
                throw new IllegalStateException("No se encontró el préstamo que debía actualizarse");
            }
            prestamoDao.insertarMovimiento(
                    PrestamoMapper.movimientoDeDominio(movimiento, System.currentTimeMillis())
            );
        });
    }

    private List<Prestamo> convertir(List<PrestamoEntity> entidades) {
        List<Prestamo> prestamos = new ArrayList<>(entidades.size());
        for (PrestamoEntity entity : entidades) {
            prestamos.add(aDominio(entity));
        }
        return prestamos;
    }

    private Prestamo aDominio(PrestamoEntity entity) {
        return PrestamoMapper.aDominio(entity, prestamoDao.obtenerVotos(entity.id));
    }

    private static String validarTexto(String valor, String nombreCampo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(nombreCampo + " no puede estar vacío");
        }
        return valor.trim();
    }
}
