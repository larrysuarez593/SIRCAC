package com.larrysuarez.sirca.domain.caja.modelo;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import java.util.Objects;
import java.util.UUID;

/** Registro inmutable de una comparación entre efectivo contado y saldo digital. */
public final class ArqueoCaja {
    private final String id;
    private final String nombreCaja;
    private final String realizadoPor;
    private final Dinero saldoEsperado;
    private final Dinero efectivoContado;
    private final Dinero diferencia;
    private final String observaciones;
    private final long fechaMillis;

    private ArqueoCaja(String id, String caja, String operador, Dinero esperado,
                       Dinero contado, String observaciones, long fechaMillis) {
        this.id = texto(id, "id");
        this.nombreCaja = texto(caja, "nombreCaja");
        this.realizadoPor = texto(operador, "realizadoPor");
        this.saldoEsperado = Objects.requireNonNull(esperado, "saldoEsperado");
        this.efectivoContado = Objects.requireNonNull(contado, "efectivoContado");
        this.diferencia = contado.restar(esperado);
        this.observaciones = observaciones == null ? "" : observaciones.trim();
        if (esperado.esNegativo() || contado.esNegativo() || fechaMillis <= 0L) {
            throw new IllegalArgumentException("Los montos y la fecha del arqueo no son válidos");
        }
        if (!diferencia.equals(Dinero.de("0.00")) && this.observaciones.isEmpty()) {
            throw new IllegalArgumentException("Describe la diferencia antes de guardar el arqueo");
        }
        this.fechaMillis = fechaMillis;
    }

    public static ArqueoCaja crear(String caja, String operador, Dinero esperado,
                                   Dinero contado, String observaciones, long fechaMillis) {
        return new ArqueoCaja(UUID.randomUUID().toString(), caja, operador, esperado,
                contado, observaciones, fechaMillis);
    }

    public static ArqueoCaja restaurar(String id, String caja, String operador,
                                       Dinero esperado, Dinero contado, String observaciones,
                                       long fechaMillis) {
        return new ArqueoCaja(id, caja, operador, esperado, contado, observaciones, fechaMillis);
    }

    private static String texto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException(campo + " es obligatorio");
        return valor.trim();
    }

    public String getId() { return id; }
    public String getNombreCaja() { return nombreCaja; }
    public String getRealizadoPor() { return realizadoPor; }
    public Dinero getSaldoEsperado() { return saldoEsperado; }
    public Dinero getEfectivoContado() { return efectivoContado; }
    public Dinero getDiferencia() { return diferencia; }
    public String getObservaciones() { return observaciones; }
    public long getFechaMillis() { return fechaMillis; }
}
