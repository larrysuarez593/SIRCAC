package com.larrysuarez.sirca.caja.datos.locales;

import com.larrysuarez.sirca.data.local.AppDatabase;
import com.larrysuarez.sirca.caja.datos.locales.MovimientoCajaDao;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioCustodiaEfectivo;
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class RepositorioCustodiaEfectivoRoom implements RepositorioCustodiaEfectivo {
    private final AppDatabase db;
    private final MovimientoCajaDao movimientos;
    private final TransferenciaEfectivoDao dao;
    private final AperturaCustodiaDao aperturas;

    public RepositorioCustodiaEfectivoRoom(AppDatabase db) {
        if (db == null) throw new IllegalArgumentException("db no puede ser null");
        this.db = db;
        this.movimientos = db.movimientoCajaDao();
        this.dao = db.transferenciaEfectivoDao();
        this.aperturas = db.aperturaCustodiaDao();
    }

    @Override public Dinero calcularSaldoDisponible(String caja, String socioId) {
        return SaldoCustodiaEfectivo.disponible(texto(caja), texto(socioId), movimientos, dao, aperturas);
    }

    @Override public Dinero calcularEfectivoEnTransito(String caja) {
        return SaldoCustodiaEfectivo.sumar(dao.listarMontosPendientes(texto(caja)));
    }

    @Override public boolean tieneTransferenciasPendientes(String caja, String socioId) {
        return dao.contarPendientesPorCustodio(texto(caja), texto(socioId)) > 0;
    }

    @Override public boolean tieneSaldoApertura(String caja, String socioId) {
        return aperturas.obtener(texto(caja), texto(socioId)) != null;
    }

    @Override public void registrarSaldoApertura(String caja, String socioId, Dinero monto, long fechaMillis) {
        if (monto == null || monto.esNegativo() || fechaMillis <= 0L) {
            throw new IllegalArgumentException("El saldo de apertura y la fecha no son válidos");
        }
        db.runInTransaction(() -> {
            validarCustodio(texto(caja), texto(socioId));
            AperturaCustodiaEntity fila = new AperturaCustodiaEntity();
            fila.id = UUID.randomUUID().toString();
            fila.nombreCaja = texto(caja);
            fila.socioId = texto(socioId);
            fila.monto = monto.toString();
            fila.fechaMillis = fechaMillis;
            aperturas.insertar(fila);
        });
    }

    @Override public List<TransferenciaEfectivo> listarPorCustodio(String caja, String socioId) {
        List<TransferenciaEfectivoEntity> filas = dao.listarPorCustodio(texto(caja), texto(socioId));
        List<TransferenciaEfectivo> resultado = new ArrayList<>(filas.size());
        for (TransferenciaEfectivoEntity fila : filas) resultado.add(TransferenciaEfectivoMapper.aDominio(fila));
        return resultado;
    }

    @Override public Optional<TransferenciaEfectivo> obtenerPorId(String id) {
        TransferenciaEfectivoEntity fila = dao.obtenerPorId(texto(id));
        return fila == null ? Optional.empty() : Optional.of(TransferenciaEfectivoMapper.aDominio(fila));
    }

    @Override public void iniciar(TransferenciaEfectivo transferencia) {
        if (transferencia == null) throw new IllegalArgumentException("transferencia es obligatoria");
        db.runInTransaction(() -> {
            validarCustodio(transferencia.getNombreCaja(), transferencia.getRemitenteId());
            validarCustodio(transferencia.getNombreCaja(), transferencia.getDestinatarioId());
            Dinero disponible = SaldoCustodiaEfectivo.disponible(transferencia.getNombreCaja(),
                    transferencia.getRemitenteId(), movimientos, dao, aperturas);
            if (disponible.restar(transferencia.getMonto()).esNegativo()) {
                throw new IllegalStateException("El custodio no tiene saldo suficiente para transferir ese monto");
            }
            dao.insertar(TransferenciaEfectivoMapper.deDominio(transferencia));
        });
    }

    @Override public TransferenciaEfectivo confirmarRecepcion(String id, String socioId, long ahora) {
        return resolver(id, socioId, ahora, true);
    }

    @Override public TransferenciaEfectivo cancelar(String id, String socioId, long ahora) {
        return resolver(id, socioId, ahora, false);
    }

    private TransferenciaEfectivo resolver(String id, String socioId, long ahora, boolean confirmar) {
        final TransferenciaEfectivo[] resultado = new TransferenciaEfectivo[1];
        db.runInTransaction(() -> {
            TransferenciaEfectivoEntity fila = dao.obtenerPorId(texto(id));
            if (fila == null) throw new IllegalStateException("No se encontró la transferencia");
            validarCustodio(fila.nombreCaja, texto(socioId));
            TransferenciaEfectivo actual = TransferenciaEfectivoMapper.aDominio(fila);
            TransferenciaEfectivo resuelta = confirmar
                    ? actual.confirmar(texto(socioId), ahora)
                    : actual.cancelar(texto(socioId), ahora);
            if (dao.actualizar(TransferenciaEfectivoMapper.deDominio(resuelta)) != 1) {
                throw new IllegalStateException("No se pudo actualizar la transferencia");
            }
            resultado[0] = resuelta;
        });
        return resultado[0];
    }

    private void validarCustodio(String caja, String socioId) {
        SocioEntity socio = db.socioDao().obtenerPorId(texto(socioId));
        if (socio == null || !socio.activo || socio.eliminado
                || !socio.nombreCaja.equalsIgnoreCase(texto(caja))
                || !("PRESIDENTE".equals(socio.cargo) || "VICEPRESIDENTE".equals(socio.cargo)
                || "TESORERO".equals(socio.cargo))) {
            throw new IllegalStateException("El custodio no está activo en esta caja");
        }
    }

    private static String texto(String valor) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException("El dato es obligatorio");
        return valor.trim();
    }
}
