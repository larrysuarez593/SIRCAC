package com.larrysuarez.sirca.domain.caja.contratos;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja;

import java.util.List;

public interface RepositorioArqueosCaja {
    ArqueoCaja registrar(String nombreCaja, String realizadoPor, Dinero efectivoContado,
                         String observaciones, long fechaMillis);

    List<ArqueoCaja> listarPorCaja(String nombreCaja, int limite);
}
