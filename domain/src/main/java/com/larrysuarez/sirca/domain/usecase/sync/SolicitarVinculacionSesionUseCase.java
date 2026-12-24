package com.larrysuarez.sirca.domain.usecase.sync;

import com.larrysuarez.sirca.domain.model.EstadoDispositivo;
import com.larrysuarez.sirca.domain.model.ResultadoEmparejamiento;
import com.larrysuarez.sirca.domain.repository.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.security.AlmacenTokenDispositivo;
import com.larrysuarez.sirca.domain.security.Cargo;
import com.larrysuarez.sirca.domain.security.Permiso;
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Solicita vincular una instalación usando la sesión autenticada de un cargo autorizado
 * (Presidente o Tesorero) y el token de un dispositivo aprobado (encabezado X-Device-Token).
 */
public class SolicitarVinculacionSesionUseCase {

    private static final Pattern FORMATO_CAJA_ID = Pattern.compile("^[a-zA-Z0-9._:-]{1,128}$");

    private final ClienteSincronizacionRemota clienteRemoto;
    private final AlmacenTokenDispositivo almacenToken;

    public SolicitarVinculacionSesionUseCase(
            ClienteSincronizacionRemota clienteRemoto,
            AlmacenTokenDispositivo almacenToken
    ) {
        this.clienteRemoto = Objects.requireNonNull(clienteRemoto, "clienteRemoto es obligatorio");
        this.almacenToken = Objects.requireNonNull(almacenToken, "almacenToken es obligatorio");
    }

    public ResultadoEmparejamiento ejecutar(
            Cargo cargo,
            String jwtSesion,
            String tokenDispositivoAutorizante,
            String cajaId,
            String idInstalacion
    ) {
        if (!PoliticaDeAcceso.puede(cargo, Permiso.VINCULAR_DISPOSITIVO)) {
            throw new SecurityException("El cargo no tiene permiso para vincular dispositivos");
        }
        String jwtLimpio = validarJwt(jwtSesion);
        String tokenAutorizanteLimpio = validarTokenAutorizante(tokenDispositivoAutorizante);
        String cajaLimpia = validarCajaId(cajaId);
        String idLimpio = EmparejarDispositivoUseCase.validarIdInstalacion(idInstalacion);

        ResultadoEmparejamiento resultado = clienteRemoto.solicitarVinculacionPorSesion(
                jwtLimpio,
                tokenAutorizanteLimpio,
                cajaLimpia,
                idLimpio
        );
        if (resultado == null) {
            throw new IllegalStateException("El servidor no devolvió una respuesta de vinculación válida");
        }
        if (resultado.getEstado() != EstadoDispositivo.PENDIENTE) {
            throw new IllegalStateException("Estado de dispositivo inesperado tras solicitar vinculación");
        }
        almacenToken.guardarToken(resultado.getToken());
        return resultado;
    }

    private static String validarJwt(String jwtSesion) {
        if (jwtSesion == null || jwtSesion.isBlank()) {
            throw new IllegalArgumentException("jwtSesion es obligatorio");
        }
        String limpio = jwtSesion.trim();
        if (contieneSaltoLinea(limpio)) {
            throw new IllegalArgumentException("jwtSesion inválido");
        }
        return limpio;
    }

    private static String validarTokenAutorizante(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("tokenDispositivoAutorizante es obligatorio");
        }
        String limpio = token.trim();
        if (limpio.length() < ResultadoEmparejamiento.MIN_TOKEN_LENGTH
                || limpio.length() > ResultadoEmparejamiento.MAX_TOKEN_LENGTH
                || contieneSaltoLinea(limpio)) {
            throw new IllegalArgumentException("tokenDispositivoAutorizante inválido");
        }
        return limpio;
    }

    private static String validarCajaId(String cajaId) {
        if (cajaId == null || cajaId.isBlank()) {
            throw new IllegalArgumentException("cajaId es obligatorio");
        }
        String limpio = cajaId.trim();
        if (!FORMATO_CAJA_ID.matcher(limpio).matches()) {
            throw new IllegalArgumentException("cajaId inválido");
        }
        return limpio;
    }

    private static boolean contieneSaltoLinea(String texto) {
        return texto.indexOf('\r') >= 0 || texto.indexOf('\n') >= 0;
    }
}
