package com.larrysuarez.sirca.domain.usecase.sync;

import com.larrysuarez.sirca.domain.repository.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.security.AlmacenTokenDispositivo;
import java.util.Objects;

/**
 * Empareja el dispositivo actual con Supabase y persiste el token cifrado resultante.
 */
public class EmparejarDispositivoUseCase {

    private final ClienteSincronizacionRemota clienteRemoto;
    private final AlmacenTokenDispositivo almacenToken;

    public EmparejarDispositivoUseCase(
            ClienteSincronizacionRemota clienteRemoto,
            AlmacenTokenDispositivo almacenToken
    ) {
        this.clienteRemoto = Objects.requireNonNull(clienteRemoto, "clienteRemoto es obligatorio");
        this.almacenToken = Objects.requireNonNull(almacenToken, "almacenToken es obligatorio");
    }

    public void ejecutar(String codigoEmparejamiento, String idInstalacion) {
        if (codigoEmparejamiento == null || codigoEmparejamiento.isBlank()) {
            throw new IllegalArgumentException("codigoEmparejamiento es obligatorio");
        }
        if (idInstalacion == null || idInstalacion.isBlank()) {
            throw new IllegalArgumentException("idInstalacion es obligatorio");
        }
        String codigo = codigoEmparejamiento.replaceAll("[\\s-]", "").toUpperCase(java.util.Locale.ROOT);
        if (!codigo.matches("[A-Z0-9]{8}")) {
            throw new IllegalArgumentException("El código debe tener 8 letras o números");
        }
        String token = clienteRemoto.emparejarDispositivo(codigo, idInstalacion.trim());
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("El servidor no devolvió un token válido");
        }
        almacenToken.guardarToken(token);
    }
}
