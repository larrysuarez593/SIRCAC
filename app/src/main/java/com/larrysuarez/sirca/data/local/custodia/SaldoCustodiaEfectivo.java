package com.larrysuarez.sirca.data.local.custodia;

import com.larrysuarez.sirca.data.local.movimientos.MovimientoCajaDao;
import com.larrysuarez.sirca.domain.comun.util.Dinero;

public final class SaldoCustodiaEfectivo {
    private SaldoCustodiaEfectivo() {}

    public static Dinero disponible(String caja, String socioId, MovimientoCajaDao movimientos,
                             TransferenciaEfectivoDao transferencias, AperturaCustodiaDao aperturas) {
        AperturaCustodiaEntity apertura = aperturas.obtener(caja, socioId);
        Dinero saldo = apertura == null
                ? sumar(movimientos.listarMontosRegistradosPorCustodio(caja, socioId))
                : Dinero.de(apertura.monto).sumar(sumar(movimientos.listarMontosRegistradosDesde(
                        caja, socioId, apertura.fechaMillis)));
        saldo = saldo.restar(sumar(transferencias.listarMontosEnviados(caja, socioId)));
        return saldo.sumar(sumar(transferencias.listarMontosRecibidos(caja, socioId)));
    }

    public static Dinero sumar(Iterable<String> montos) {
        Dinero total = Dinero.de("0.00");
        for (String monto : montos) {
            try {
                total = total.sumar(Dinero.de(monto));
            } catch (IllegalArgumentException | NullPointerException error) {
                throw new IllegalStateException("La caja contiene un monto almacenado inválido", error);
            }
        }
        return total;
    }
}
