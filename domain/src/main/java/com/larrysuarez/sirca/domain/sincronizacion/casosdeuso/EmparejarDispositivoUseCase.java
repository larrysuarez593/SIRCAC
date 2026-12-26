package com.larrysuarez.sirca.domain.sincronizacion.casosdeuso;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CodigoEmparejamiento;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoDispositivo;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.ResultadoEmparejamiento;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.acceso.seguridad.AlmacenTokenDispositivo;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Empareja el dispositivo actual con Supabase mediante un código de un solo uso
 * y persiste el token cifrado resultante en estado PENDIENTE.
 */
public class EmparejarDispositivoUseCase {

    static final Pattern FORMATO_ID_INSTALACION = Pattern.compile("^[a-zA-Z0-9._:-]{8,128}$");

    private final ClienteSincronizacionRemota clienteRemoto;
    private final AlmacenTokenDispositivo almacenToken;

    public EmparejarDispositivoUseCase(
            ClienteSincronizacionRemota clienteRemoto,
            AlmacenTokenDispositivo almacenToken
    ) {
        this.clienteRemoto = Objects.requireNonNull(clienteRemoto, "clienteRemoto es obligatorio");
        this.almacenToken = Objects.requireNonNull(almacenToken, "almacenToken es obligatorio");
    }

    public ResultadoEmparejamiento ejecutar(String codigoEmparejamiento, String idInstalacion) {
        CodigoEmparejamiento codigo = CodigoEmparejamiento.de(codigoEmparejamiento);
        String idLimpio = validarIdInstalacion(idInstalacion);

        ResultadoEmparejamiento resultado = clienteRemoto.canjearCodigoEmparejamiento(
                codigo.getValor(),
                idLimpio
        );
        if (resultado == null) {
            throw new IllegalStateException("El servidor no devolvió una respuesta de emparejamiento válida");
        }
        if (resultado.getEstado() != EstadoDispositivo.PENDIENTE) {
            throw new IllegalStateException("Estado de dispositivo inesperado tras canjear el código");
        }
        almacenToken.guardarToken(resultado.getToken());
        return resultado;
    }

    static String validarIdInstalacion(String idInstalacion) {
        if (idInstalacion == null || idInstalacion.isBlank()) {
            throw new IllegalArgumentException("idInstalacion es obligatorio");
        }
        String limpio = idInstalacion.trim();
        if (!FORMATO_ID_INSTALACION.matcher(limpio).matches()) {
            throw new IllegalArgumentException("idInstalacion inválido");
        }
        return limpio;
    }
}
