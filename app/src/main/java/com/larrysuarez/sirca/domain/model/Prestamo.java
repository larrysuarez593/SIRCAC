package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Representa los datos financieros principales de un préstamo.
 * Es inmutable: los cambios de saldo o devengo producen una instancia nueva.
 */
public final class Prestamo {

    /** Identificador estable del préstamo. */
    private final String id;

    /** Identificador del socio titular; vacío en préstamos financieros aislados. */
    private final String socioId;

    /** Caja rural propietaria del préstamo; vacío en préstamos financieros aislados. */
    private final String nombreCaja;

    /** Fecha de solicitud en milisegundos desde epoch. */
    private final long fechaSolicitudMillis;

    /** Principal vigente: solicitado antes de aprobarse y autorizado después. */
    private final Dinero montoBase;

    /** Importe que el socio pidió antes de la decisión del comité. */
    private final Dinero montoSolicitado;

    /** Cantidad de cuotas mensuales acordadas. */
    private final int plazoMeses;

    /** Situación actual del préstamo dentro de su ciclo de vida. */
    private final EstadoPrestamo estado;

    /** Capital que aún debe el socio. */
    private final Dinero saldoPendiente;

    /** Vencimiento pendiente más cercano, expresado en milisegundos. */
    private final long proximoVencimiento;

    /** Mora acumulada que todavía no se ha pagado. */
    private final Dinero moraPendiente;

    /** Interés acumulado que todavía no se ha pagado. */
    private final Dinero interesPendiente;

    /** Votos que justifican la aprobación del préstamo. */
    private final List<VotoAprobacionPrestamo> aprobaciones;

    /**
     * Crea una copia completa del estado financiero del préstamo.
     *
     * @param id identificador estable del préstamo
     * @param montoBase monto solicitado, que se usa también como principal inicial
     * @param plazoMeses cantidad de cuotas mensuales acordadas
     * @param estado estado actual del préstamo
     * @param saldoPendiente capital que aún debe el socio
     * @param proximoVencimiento próximo vencimiento en milisegundos
     * @param moraPendiente mora acumulada todavía no pagada
     * @param interesPendiente interés acumulado todavía no pagado
     */
    public Prestamo(
            String id,
            Dinero montoBase,
            int plazoMeses,
            EstadoPrestamo estado,
            Dinero saldoPendiente,
            long proximoVencimiento,
            Dinero moraPendiente,
            Dinero interesPendiente
    ) {
        this(
                id,
                montoBase,
                montoBase,
                plazoMeses,
                estado,
                saldoPendiente,
                proximoVencimiento,
                moraPendiente,
                interesPendiente
        );
    }

    /**
     * Crea un préstamo conservando tanto lo solicitado como el principal aprobado.
     *
     * @param id identificador estable del préstamo
     * @param montoSolicitado importe que pidió el socio
     * @param montoBase principal aprobado o financiado
     * @param plazoMeses cantidad de cuotas acordadas
     * @param estado estado actual del préstamo
     * @param saldoPendiente capital pendiente
     * @param proximoVencimiento próximo vencimiento en milisegundos
     * @param moraPendiente mora acumulada todavía no pagada
     * @param interesPendiente interés acumulado todavía no pagado
     */
    public Prestamo(
            String id,
            Dinero montoSolicitado,
            Dinero montoBase,
            int plazoMeses,
            EstadoPrestamo estado,
            Dinero saldoPendiente,
            long proximoVencimiento,
            Dinero moraPendiente,
            Dinero interesPendiente
    ) {
        this(
                id,
                "",
                "",
                0L,
                montoSolicitado,
                montoBase,
                plazoMeses,
                estado,
                saldoPendiente,
                proximoVencimiento,
                moraPendiente,
                interesPendiente,
                Collections.emptyList()
        );
    }

    /** Construye un estado completo incluyendo el historial inmutable de votos. */
    Prestamo(
            String id,
            Dinero montoSolicitado,
            Dinero montoBase,
            int plazoMeses,
            EstadoPrestamo estado,
            Dinero saldoPendiente,
            long proximoVencimiento,
            Dinero moraPendiente,
            Dinero interesPendiente,
            List<VotoAprobacionPrestamo> aprobaciones
    ) {
        this(id, "", "", 0L, montoSolicitado, montoBase, plazoMeses, estado,
                saldoPendiente, proximoVencimiento, moraPendiente, interesPendiente, aprobaciones);
    }

    /** Construye un préstamo completo asociado a un socio y una caja rural. */
    private Prestamo(
            String id,
            String socioId,
            String nombreCaja,
            long fechaSolicitudMillis,
            Dinero montoSolicitado,
            Dinero montoBase,
            int plazoMeses,
            EstadoPrestamo estado,
            Dinero saldoPendiente,
            long proximoVencimiento,
            Dinero moraPendiente,
            Dinero interesPendiente,
            List<VotoAprobacionPrestamo> aprobaciones
    ) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador no puede estar vacío");
        }
        if (plazoMeses <= 0) {
            throw new IllegalArgumentException("El plazo debe ser mayor que cero");
        }

        if (socioId == null || nombreCaja == null || fechaSolicitudMillis < 0L) {
            throw new IllegalArgumentException("Los datos de titular y fecha no son válidos");
        }
        this.id = id.trim();
        this.socioId = socioId.trim();
        this.nombreCaja = nombreCaja.trim();
        this.fechaSolicitudMillis = fechaSolicitudMillis;
        this.montoSolicitado = Objects.requireNonNull(
                montoSolicitado,
                "montoSolicitado no puede ser null"
        );
        this.montoBase = Objects.requireNonNull(montoBase, "montoBase no puede ser null");
        this.plazoMeses = plazoMeses;
        this.estado = Objects.requireNonNull(estado, "estado no puede ser null");
        this.saldoPendiente = Objects.requireNonNull(
                saldoPendiente,
                "saldoPendiente no puede ser null"
        );
        this.proximoVencimiento = proximoVencimiento;
        this.moraPendiente = Objects.requireNonNull(
                moraPendiente,
                "moraPendiente no puede ser null"
        );
        this.interesPendiente = Objects.requireNonNull(
                interesPendiente,
                "interesPendiente no puede ser null"
        );
        Objects.requireNonNull(aprobaciones, "aprobaciones no puede ser null");
        List<VotoAprobacionPrestamo> copiaAprobaciones = new ArrayList<>(aprobaciones);
        if (copiaAprobaciones.contains(null)) {
            throw new IllegalArgumentException("La lista de aprobaciones no puede contener null");
        }
        this.aprobaciones = Collections.unmodifiableList(copiaAprobaciones);

        if (this.montoSolicitado.esNegativo()
                || this.montoBase.esNegativo()
                || this.saldoPendiente.esNegativo()
                || this.moraPendiente.esNegativo()
                || this.interesPendiente.esNegativo()) {
            throw new IllegalArgumentException("Los importes del préstamo no pueden ser negativos");
        }
        if (!this.montoBase.minimo(this.montoSolicitado).equals(this.montoBase)) {
            throw new IllegalArgumentException("El principal no puede superar el monto solicitado");
        }
    }

    /** Crea una solicitud nueva lista para persistir y asociada a su titular. */
    public static Prestamo solicitar(
            String id,
            String socioId,
            String nombreCaja,
            Dinero montoSolicitado,
            int plazoMeses,
            long fechaSolicitudMillis
    ) {
        if (socioId == null || socioId.trim().isEmpty()) {
            throw new IllegalArgumentException("El socio titular no puede estar vacío");
        }
        if (nombreCaja == null || nombreCaja.trim().isEmpty()) {
            throw new IllegalArgumentException("La caja rural no puede estar vacía");
        }
        Objects.requireNonNull(montoSolicitado, "montoSolicitado no puede ser null");
        if (!montoSolicitado.esPositivo()) {
            throw new IllegalArgumentException("El monto solicitado debe ser mayor que cero");
        }
        if (fechaSolicitudMillis <= 0L) {
            throw new IllegalArgumentException("La fecha de solicitud debe ser válida");
        }
        Dinero cero = Dinero.de("0.00");
        return new Prestamo(
                id, socioId, nombreCaja, fechaSolicitudMillis, montoSolicitado, montoSolicitado,
                plazoMeses, EstadoPrestamo.SOLICITADO, cero, 0L, cero, cero,
                Collections.emptyList()
        );
    }

    /** Restaura un préstamo validado desde su almacenamiento local cifrado. */
    public static Prestamo restaurarPersistido(
            String id,
            String socioId,
            String nombreCaja,
            long fechaSolicitudMillis,
            Dinero montoSolicitado,
            Dinero montoBase,
            int plazoMeses,
            EstadoPrestamo estado,
            Dinero saldoPendiente,
            long proximoVencimiento,
            Dinero moraPendiente,
            Dinero interesPendiente,
            List<VotoAprobacionPrestamo> aprobaciones
    ) {
        return new Prestamo(id, socioId, nombreCaja, fechaSolicitudMillis, montoSolicitado,
                montoBase, plazoMeses, estado, saldoPendiente, proximoVencimiento,
                moraPendiente, interesPendiente, aprobaciones);
    }

    /** @return identificador estable del préstamo */
    public String getId() {
        return id;
    }

    /** @return identificador del socio titular, o vacío si aún no se asoció */
    public String getSocioId() {
        return socioId;
    }

    /** @return caja rural propietaria, o vacío si aún no se asoció */
    public String getNombreCaja() {
        return nombreCaja;
    }

    /** @return fecha de solicitud en milisegundos desde epoch, o cero si se omitió */
    public long getFechaSolicitudMillis() {
        return fechaSolicitudMillis;
    }

    /** @return principal solicitado o aprobado según el estado del préstamo */
    public Dinero getMontoBase() {
        return montoBase;
    }

    /** @return importe que pidió el socio antes de la decisión del comité */
    public Dinero getMontoSolicitado() {
        return montoSolicitado;
    }

    /** @return cantidad de cuotas mensuales acordadas */
    public int getPlazoMeses() {
        return plazoMeses;
    }

    /** @return estado actual del préstamo */
    public EstadoPrestamo getEstado() {
        return estado;
    }

    /** @return capital que aún debe el socio */
    public Dinero getSaldoPendiente() {
        return saldoPendiente;
    }

    /** @return próximo vencimiento en milisegundos */
    public long getProximoVencimiento() {
        return proximoVencimiento;
    }

    /** @return mora acumulada que todavía no se ha pagado */
    public Dinero getMoraPendiente() {
        return moraPendiente;
    }

    /** @return interés acumulado que todavía no se ha pagado */
    public Dinero getInteresPendiente() {
        return interesPendiente;
    }

    /** @return votos asociados a la aprobación, como lista inmutable */
    public List<VotoAprobacionPrestamo> getAprobaciones() {
        return aprobaciones;
    }

    /** Añade un voto autenticado y mantiene solicitada la operación hasta el quórum. */
    Prestamo conVoto(VotoAprobacionPrestamo voto) {
        if (estado != EstadoPrestamo.SOLICITADO) {
            throw new IllegalStateException("Solo se puede votar una solicitud pendiente");
        }
        Objects.requireNonNull(voto, "voto no puede ser null");
        if (!id.equals(voto.getPrestamoId())) {
            throw new IllegalArgumentException("El voto pertenece a otra solicitud de préstamo");
        }
        if (!voto.getMontoPropuesto().minimo(montoSolicitado).equals(voto.getMontoPropuesto())) {
            throw new IllegalArgumentException("El monto propuesto no puede superar el monto solicitado");
        }
        List<VotoAprobacionPrestamo> votos = new ArrayList<>(aprobaciones);
        for (VotoAprobacionPrestamo existente : votos) {
            if (existente.getMiembroId().equals(voto.getMiembroId())) {
                throw new IllegalArgumentException("El miembro ya votó en esta solicitud");
            }
        }
        votos.add(voto);
        return new Prestamo(id, socioId, nombreCaja, fechaSolicitudMillis, montoSolicitado,
                montoBase, plazoMeses, estado, saldoPendiente, proximoVencimiento,
                moraPendiente, interesPendiente, votos);
    }

    /**
     * Devuelve una nueva instancia con los importes y la fecha actualizados
     * por el proceso de devengo. Solo se permite para préstamos desembolsados.
     *
     * @param nuevaMora mora acumulada después del devengo
     * @param nuevoInteres interés acumulado después del devengo
     * @param nuevoProximoVencimiento siguiente fecha de vencimiento
     * @return copia del préstamo con el devengo aplicado
     */
    public Prestamo conDevengo(
            Dinero nuevaMora,
            Dinero nuevoInteres,
            long nuevoProximoVencimiento
    ) {
        if (estado != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalStateException("Solo se puede devengar un préstamo desembolsado");
        }

        return new Prestamo(
                id,
                socioId,
                nombreCaja,
                fechaSolicitudMillis,
                montoSolicitado,
                montoBase,
                plazoMeses,
                estado,
                saldoPendiente,
                nuevoProximoVencimiento,
                nuevaMora,
                nuevoInteres,
                aprobaciones
        );
    }

    /**
     * Devuelve una copia con el resultado de un pago aplicado.
     * El préstamo cambia a CANCELADO cuando ya no queda capital, mora ni interés.
     *
     * @param nuevoSaldo capital pendiente después del pago
     * @param nuevaMora mora pendiente después del pago
     * @param nuevoInteres interés pendiente después del pago
     * @return copia del préstamo con los saldos actualizados
     */
    public Prestamo conPago(Dinero nuevoSaldo, Dinero nuevaMora, Dinero nuevoInteres) {
        if (estado != EstadoPrestamo.DESEMBOLSADO) {
            throw new IllegalStateException("Solo se puede aplicar un pago a un préstamo desembolsado");
        }

        Objects.requireNonNull(nuevoSaldo, "nuevoSaldo no puede ser null");
        Objects.requireNonNull(nuevaMora, "nuevaMora no puede ser null");
        Objects.requireNonNull(nuevoInteres, "nuevoInteres no puede ser null");

        EstadoPrestamo nuevoEstado = EstadoPrestamo.DESEMBOLSADO;
        Dinero cero = Dinero.de("0.00");
        if (nuevoSaldo.equals(cero) && nuevaMora.equals(cero) && nuevoInteres.equals(cero)) {
            nuevoEstado = EstadoPrestamo.CANCELADO;
        }

        return new Prestamo(
                id,
                socioId,
                nombreCaja,
                fechaSolicitudMillis,
                montoSolicitado,
                montoBase,
                plazoMeses,
                nuevoEstado,
                nuevoSaldo,
                proximoVencimiento,
                nuevaMora,
                nuevoInteres,
                aprobaciones
        );
    }

    /**
     * Devuelve una copia aprobada con el principal elegido por el comité.
     * El monto solicitado se conserva para el historial.
     *
     * @param montoAprobado principal que se autorizó
     * @return préstamo aprobado con el principal seleccionado
     */
    Prestamo conAprobacion(
            Dinero montoAprobado,
            List<VotoAprobacionPrestamo> votos
    ) {
        if (estado != EstadoPrestamo.SOLICITADO) {
            throw new IllegalStateException("Solo se puede aprobar un préstamo solicitado");
        }
        Objects.requireNonNull(montoAprobado, "montoAprobado no puede ser null");
        if (!montoAprobado.esPositivo()) {
            throw new IllegalArgumentException("El monto aprobado debe ser mayor que cero");
        }
        if (!montoAprobado.minimo(montoSolicitado).equals(montoAprobado)) {
            throw new IllegalArgumentException("El monto aprobado no puede superar lo solicitado");
        }

        return new Prestamo(
                id,
                socioId,
                nombreCaja,
                fechaSolicitudMillis,
                montoSolicitado,
                montoAprobado,
                plazoMeses,
                EstadoPrestamo.APROBADO,
                saldoPendiente,
                proximoVencimiento,
                moraPendiente,
                interesPendiente,
                votos
        );
    }

    /** Devuelve una copia con estado nuevo y conserva el historial de votos. */
    Prestamo conEstado(EstadoPrestamo nuevoEstado) {
        return new Prestamo(
                id,
                socioId,
                nombreCaja,
                fechaSolicitudMillis,
                montoSolicitado,
                montoBase,
                plazoMeses,
                nuevoEstado,
                saldoPendiente,
                proximoVencimiento,
                moraPendiente,
                interesPendiente,
                aprobaciones
        );
    }

    /** Produce una copia desembolsada conservando titular, caja y votos. */
    Prestamo conDesembolso(long primerVencimientoMillis) {
        if (estado != EstadoPrestamo.EN_PAPELEO) {
            throw new IllegalStateException("Solo se puede desembolsar un préstamo en papeleo");
        }
        if (!montoBase.esPositivo() || primerVencimientoMillis <= 0L) {
            throw new IllegalArgumentException("El monto y el vencimiento deben ser válidos");
        }
        Dinero cero = Dinero.de("0.00");
        return new Prestamo(id, socioId, nombreCaja, fechaSolicitudMillis, montoSolicitado,
                montoBase, plazoMeses, EstadoPrestamo.DESEMBOLSADO, montoBase,
                primerVencimientoMillis, cero, cero, aprobaciones);
    }
}
