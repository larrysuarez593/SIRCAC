package com.larrysuarez.sirca.aportes.datos.locales;

import com.larrysuarez.sirca.data.local.AppDatabase;
import com.larrysuarez.sirca.data.local.movimientos.MovimientoCajaEntity;
import com.larrysuarez.sirca.socios.datos.locales.SocioEntity;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.aportes.modelo.Aporte;
import com.larrysuarez.sirca.domain.aportes.contratos.RepositorioAportes;
import com.larrysuarez.sirca.domain.sincronizacion.casosdeuso.EncolarCambioSyncUseCase;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Persiste aportes y su ingreso de efectivo en una sola transacción local. */
public final class RepositorioAportesRoom implements RepositorioAportes {
    private final AppDatabase db;
    private final AporteDao dao;
    private final EncolarCambioSyncUseCase encolarSync;

    public RepositorioAportesRoom(AppDatabase db) {
        this(db, null);
    }

    public RepositorioAportesRoom(AppDatabase db, EncolarCambioSyncUseCase encolarSync) {
        if (db == null) throw new IllegalArgumentException("db no puede ser null");
        this.db = db;
        this.dao = db.aporteDao();
        this.encolarSync = encolarSync;
    }

    @Override public Aporte registrar(Aporte aporte) {
        if (aporte == null) throw new IllegalArgumentException("aporte es obligatorio");
        db.runInTransaction(() -> {
            validarSocio(aporte.getSocioId(), aporte.getNombreCaja());
            validarSocio(aporte.getRegistradoPor(), aporte.getNombreCaja());
            dao.insertar(crearAporteEntity(aporte));
            db.movimientoCajaDao().insertar(crearMovimientoCajaEntity(aporte));
            if (encolarSync != null) {
                long ahora = System.currentTimeMillis();
                encolarSync.ejecutar(
                        "aporte",
                        aporte.getId(),
                        ahora,
                        ahora,
                        false,
                        serializarAporte(aporte)
                );
            }
        });
        return aporte;
    }

    private static String serializarAporte(Aporte aporte) {
        try {
            return new JSONObject()
                    .put("id", aporte.getId())
                    .put("socio_id", aporte.getSocioId())
                    .put("nombre_caja", aporte.getNombreCaja())
                    .put("monto", aporte.getMonto().toString())
                    .put("tipo", aporte.getTipo())
                    .put("observaciones", aporte.getObservaciones())
                    .put("registrado_por", aporte.getRegistradoPor())
                    .put("fecha", aporte.getFechaMillis())
                    .toString();
        } catch (Exception e) {
            throw new IllegalStateException("Error serializando aporte para sync", e);
        }
    }

    private static AporteEntity crearAporteEntity(Aporte aporte) {
        AporteEntity fila = new AporteEntity();
        fila.id = aporte.getId();
        fila.socioId = aporte.getSocioId();
        fila.nombreCaja = aporte.getNombreCaja();
        fila.monto = aporte.getMonto().toString();
        fila.tipo = aporte.getTipo();
        fila.observaciones = aporte.getObservaciones();
        fila.registradoPor = aporte.getRegistradoPor();
        fila.fecha = aporte.getFechaMillis();
        fila.actualizadoEn = aporte.getFechaMillis();
        fila.eliminado = false;
        fila.estadoSync = "PENDIENTE";
        return fila;
    }

    private static MovimientoCajaEntity crearMovimientoCajaEntity(Aporte aporte) {
        MovimientoCajaEntity ingreso = new MovimientoCajaEntity();
        ingreso.id = UUID.randomUUID().toString();
        ingreso.socioId = aporte.getSocioId();
        ingreso.nombreCaja = aporte.getNombreCaja();
        ingreso.monto = aporte.getMonto().toString();
        ingreso.tipo = aporte.getTipo();
        ingreso.referenciaId = aporte.getId();
        ingreso.prestamoId = null;
        ingreso.registradoPor = aporte.getRegistradoPor();
        ingreso.fecha = aporte.getFechaMillis();
        ingreso.actualizadoEn = aporte.getFechaMillis();
        ingreso.eliminado = false;
        ingreso.estadoSync = "PENDIENTE";
        return ingreso;
    }

    @Override public List<Aporte> listarPorCaja(String caja, int limite) {
        if (caja == null || caja.trim().isEmpty() || limite <= 0 || limite > 200) {
            throw new IllegalArgumentException("La caja y el límite deben ser válidos");
        }
        List<Aporte> salida = new ArrayList<>();
        for (AporteEntity fila : dao.listarPorCaja(caja.trim(), limite)) salida.add(aDominio(fila));
        return salida;
    }

    @Override public Dinero totalPorCaja(String caja) {
        return sumar(dao.listarMontosPorCaja(texto(caja)));
    }

    private void validarSocio(String id, String caja) {
        SocioEntity socio = db.socioDao().obtenerPorId(id);
        if (socio == null || !socio.activo || socio.eliminado
                || !socio.nombreCaja.equalsIgnoreCase(caja)) {
            throw new IllegalStateException("El socio no está activo en esta caja");
        }
    }

    private static Aporte aDominio(AporteEntity fila) {
        return Aporte.restaurar(fila.id, fila.socioId, fila.nombreCaja, Dinero.de(fila.monto),
                fila.tipo, fila.observaciones, fila.registradoPor, fila.fecha);
    }

    private static Dinero sumar(List<String> montos) {
        Dinero total = Dinero.de("0.00");
        for (String monto : montos) total = total.sumar(Dinero.de(monto));
        return total;
    }

    private static String texto(String valor) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException("El dato es obligatorio");
        return valor.trim();
    }
}
