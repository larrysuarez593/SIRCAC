package com.larrysuarez.sirca.domain.aportes.contratos;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.aportes.modelo.Aporte;

import java.util.List;

public interface RepositorioAportes {
    Aporte registrar(Aporte aporte);

    List<Aporte> listarPorCaja(String caja, int limite);

    Dinero totalPorCaja(String caja);
}
