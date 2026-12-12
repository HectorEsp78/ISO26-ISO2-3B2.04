package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Validaciones y cálculo de fechas de CU07 compartidos entre cliente y servidor (RN-01 a RN-05,
 * RN-07 y RN-10).
 */
public final class ValidadorSeguimiento {

    public static final int MAX_MOTIVO = 255;
    public static final int MAX_REVISIONES = 100;

    private final ValidadorSolicitud validadorSolicitud = new ValidadorSolicitud();

    /**
     * Valida una prescripción de seguimiento completa y devuelve el primer error encontrado.
     */
    public Optional<ErrorCampo> validarPrescripcion(PrescribirSeguimientoRequestDTO req, LocalDate hoy) {
        if (req == null) {
            return Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO));
        }
        DatosSolicitud datosBase = new DatosSolicitud(
                req.dniPaciente(), req.idTipoPrueba(), req.indicacionClinica(), req.justificacion(), req.prioridad());
        Optional<ErrorCampo> errorBase = validadorSolicitud.validar(req.idMedico(), datosBase);
        if (errorBase.isPresent()) {
            return errorBase;
        }
        if (req.unidadPeriodicidad() == null) {
            return Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_UNIDAD, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (!req.unidadPeriodicidad().intervaloValido(req.intervaloPeriodicidad())) {
            return Optional.of(new ErrorCampo(
                    ProtocoloSeguimientos.CAMPO_INTERVALO, CodigoError.PERIODICIDAD_NO_VALIDA));
        }
        if (req.fechaPrimeraRevision() == null) {
            return Optional.of(new ErrorCampo(
                    ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (hoy != null && req.fechaPrimeraRevision().isBefore(hoy)) {
            return Optional.of(new ErrorCampo(
                    ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION, CodigoError.VIGENCIA_NO_VALIDA));
        }
        if (req.fechaFin() != null && req.fechaFin().isBefore(req.fechaPrimeraRevision())) {
            return Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_FECHA_FIN, CodigoError.VIGENCIA_NO_VALIDA));
        }
        if (req.maxRevisiones() != null && (req.maxRevisiones() < 1 || req.maxRevisiones() > MAX_REVISIONES)) {
            return Optional.of(new ErrorCampo(
                    ProtocoloSeguimientos.CAMPO_MAX_REVISIONES, CodigoError.VIGENCIA_NO_VALIDA));
        }
        return Optional.empty();
    }

    /** Valida el identificador del médico (reutiliza CU06). */
    public Optional<ErrorCampo> validarMedico(String idMedico) {
        return validadorSolicitud.validarMedico(idMedico);
    }

    /** Valida el motivo obligatorio de finalización anticipada (RN-10). */
    public Optional<ErrorCampo> validarMotivoFinalizacion(String motivo) {
        String limpio = motivo == null ? "" : motivo.strip();
        if (limpio.isEmpty()) {
            return Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_MOTIVO, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (limpio.length() > MAX_MOTIVO) {
            return Optional.of(new ErrorCampo(ProtocoloSeguimientos.CAMPO_MOTIVO, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }

    /**
     * Calcula la fecha de la siguiente revisión usando aritmética de calendario {@link LocalDate}
     * (maneja meses de distinta duración y años bisiestos, CA-08).
     */
    public LocalDate calcularSiguienteFecha(LocalDate base, int intervalo, UnidadPeriodicidad unidad) {
        if (base == null || unidad == null || !unidad.intervaloValido(intervalo)) {
            throw new IllegalArgumentException("Periodicidad o fecha base no válida");
        }
        return switch (unidad) {
            case DIAS -> base.plusDays(intervalo);
            case SEMANAS -> base.plusWeeks(intervalo);
            case MESES -> base.plusMonths(intervalo);
            case ANOS -> base.plusYears(intervalo);
        };
    }
}
