package com.larrysuarez.sirca.domain.caja.contratos;

import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja;

import java.util.Optional;

/** Puerto cifrado para leer y fijar los datos institucionales locales. */
public interface RepositorioDatosCaja {
    Optional<DatosCaja> obtener();

    boolean guardarSiNoExiste(DatosCaja datos);
}
