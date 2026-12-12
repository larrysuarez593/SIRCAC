package com.larrysuarez.sirca.domain.repository;

import com.larrysuarez.sirca.domain.model.DatosCaja;

import java.util.Optional;

/** Puerto cifrado para leer y fijar los datos institucionales locales. */
public interface RepositorioDatosCaja {
    Optional<DatosCaja> obtener();

    boolean guardarSiNoExiste(DatosCaja datos);
}
