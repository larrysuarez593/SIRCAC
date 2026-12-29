package com.larrysuarez.sirca.domain.caja.contratos;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo;

import java.util.List;
import java.util.Optional;

/** Consulta saldos individuales y registra traspasos de efectivo entre directivos. */
public interface RepositorioCustodiaEfectivo {

    Dinero calcularSaldoDisponible(String nombreCaja, String socioId);

    Dinero calcularEfectivoEnTransito(String nombreCaja);

    boolean tieneTransferenciasPendientes(String nombreCaja, String socioId);

    boolean tieneSaldoApertura(String nombreCaja, String socioId);

    void registrarSaldoApertura(String nombreCaja, String socioId, Dinero monto, long fechaMillis);

    List<TransferenciaEfectivo> listarPorCustodio(String nombreCaja, String socioId);

    Optional<TransferenciaEfectivo> obtenerPorId(String transferenciaId);

    void iniciar(TransferenciaEfectivo transferencia);

    TransferenciaEfectivo confirmarRecepcion(String transferenciaId, String socioId, long ahoraMillis);

    TransferenciaEfectivo cancelar(String transferenciaId, String socioId, long ahoraMillis);
}
