package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;
import java.util.List;

public interface RepositorioArqueosCaja {
    ArqueoCaja registrar(String nombreCaja, String realizadoPor, Dinero efectivoContado,
                         String observaciones, long fechaMillis);
    List<ArqueoCaja> listarPorCaja(String nombreCaja, int limite);
}
