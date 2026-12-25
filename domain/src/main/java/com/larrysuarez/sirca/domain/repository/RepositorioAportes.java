package com.larrysuarez.sirca.domain.repository;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.model.Aporte;

import java.util.List;

public interface RepositorioAportes {
    Aporte registrar(Aporte aporte);

    List<Aporte> listarPorCaja(String caja, int limite);

    Dinero totalPorCaja(String caja);
}
