package com.larrysuarez.sirca.domain.sincronizacion.casosdeuso;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.ClienteSincronizacionRemota;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.ClienteSincronizacionRemota.AcuseCambio;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.RepositorioSincronizacion;
import com.larrysuarez.sirca.domain.acceso.seguridad.AlmacenTokenDispositivo;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Orquesta el envío de un lote de cambios pendientes hacia Supabase y procesa sus acuses.
 */
public class SincronizarPendientesUseCase {

    private static final int LIMITE_LOTE_DEFECTO = 50;

    private final RepositorioSincronizacion repositorio;
    private final AlmacenTokenDispositivo almacenToken;
    private final ClienteSincronizacionRemota clienteRemoto;
    private final ProcesarAcuseSyncUseCase procesarAcuse;

    public SincronizarPendientesUseCase(
            RepositorioSincronizacion repositorio,
            AlmacenTokenDispositivo almacenToken,
            ClienteSincronizacionRemota clienteRemoto,
            ProcesarAcuseSyncUseCase procesarAcuse
    ) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio es obligatorio");
        this.almacenToken = Objects.requireNonNull(almacenToken, "almacenToken es obligatorio");
        this.clienteRemoto = Objects.requireNonNull(clienteRemoto, "clienteRemoto es obligatorio");
        this.procesarAcuse = Objects.requireNonNull(procesarAcuse, "procesarAcuse es obligatorio");
    }

    public int ejecutar() {
        Optional<String> token = almacenToken.obtenerToken();
        if (token.isEmpty()) {
            return 0;
        }
        List<CambioPendiente> pendientes = repositorio.obtenerPendientes(LIMITE_LOTE_DEFECTO);
        if (pendientes.isEmpty()) {
            return 0;
        }
        List<AcuseCambio> acuses = clienteRemoto.enviarCambios(token.get(), pendientes);
        int aceptados = 0;
        for (AcuseCambio acuse : acuses) {
            procesarAcuse.ejecutar(acuse.getCambioId(), acuse.isAceptado(), acuse.getCodigoConflicto());
            if (acuse.isAceptado()) {
                aceptados++;
            }
        }
        return aceptados;
    }
}
