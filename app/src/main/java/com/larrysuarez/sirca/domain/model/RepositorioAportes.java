package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;

import java.util.List;

public interface RepositorioAportes {
    Aporte registrar(Aporte aporte);
    List<Aporte> listarPorCaja(String caja, int limite);
    Dinero totalPorSocio(String socioId, String caja);
    Dinero totalPorCaja(String caja);
}
