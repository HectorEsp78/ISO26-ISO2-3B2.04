package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.IServicioSeguimientos;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.dominio.ValidadorSeguimiento;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU07 «Prescribir prueba de seguimiento» (DEC-059).
 */
public class GestorSeguimientosCliente {

    private final IServicioSeguimientos servicio;
    private final ValidadorSeguimiento validador;
    private final Clock reloj;

    public GestorSeguimientosCliente(IServicioSeguimientos servicio) {
        this(servicio, new ValidadorSeguimiento(), Clock.systemDefaultZone());
    }

    public GestorSeguimientosCliente(IServicioSeguimientos servicio, ValidadorSeguimiento validador, Clock reloj) {
        this.servicio = servicio;
        this.validador = validador;
        this.reloj = reloj;
    }

    public ResultadoSeguimiento<List<TipoPrueba>> cargarTiposPruebaActivos() {
        return ejecutar(servicio::listarTiposPruebaActivos, "");
    }

    public ResultadoSeguimiento<List<PrescripcionSeguimiento>> buscar(String idMedico, FiltroSeguimientosDTO filtro) {
        Optional<ErrorCampo> errMed = validador.validarMedico(idMedico);
        if (errMed.isPresent()) {
            return falloValidacion(errMed.get());
        }
        ResultadoSeguimiento<List<PrescripcionSeguimiento>> res =
                ejecutar(() -> servicio.buscarSeguimientos(idMedico.strip(), filtro), "");
        if (res.exito() && res.valor().isEmpty()) {
            return ResultadoSeguimiento.correcto(res.valor(), MensajesSeguimientos.SIN_RESULTADOS);
        }
        return res;
    }

    public ResultadoSeguimiento<DetalleSeguimientoDTO> obtenerDetalle(String idMedico, long idSeguimiento) {
        Optional<ErrorCampo> errMed = validador.validarMedico(idMedico);
        if (errMed.isPresent()) {
            return falloValidacion(errMed.get());
        }
        return ejecutar(() -> servicio.obtenerDetalle(idMedico.strip(), idSeguimiento), "");
    }

    public ResultadoSeguimiento<PrescripcionSeguimiento> prescribir(PrescribirSeguimientoRequestDTO req) {
        Optional<ErrorCampo> error = validador.validarPrescripcion(req, LocalDate.now(reloj));
        if (error.isPresent()) {
            return falloValidacion(error.get());
        }
        return ejecutar(() -> servicio.prescribirSeguimiento(req), "Prescripción de seguimiento registrada.");
    }

    /**
     * Sobrecarga para recoger texto directo del formulario JavaFX, parseando enteros y fechas antes
     * de prevalidar con {@link ValidadorSeguimiento}.
     */
    public ResultadoSeguimiento<PrescripcionSeguimiento> prescribirDesdeFormulario(
            String idMedico,
            String dniPaciente,
            Integer idTipoPrueba,
            String indicacion,
            String justificacion,
            Prioridad prioridad,
            String intervaloTexto,
            UnidadPeriodicidad unidad,
            String primeraRevisionTexto,
            String fechaFinTexto,
            String maxRevisionesTexto) {

        int intervalo;
        if (intervaloTexto == null || intervaloTexto.isBlank()) {
            return ResultadoSeguimiento.error(
                    MensajesSeguimientos.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_INTERVALO),
                    ProtocoloSeguimientos.CAMPO_INTERVALO);
        }
        Optional<Integer> intervaloOpt = FormatosSeguimientos.parsearEntero(intervaloTexto);
        if (intervaloOpt.isEmpty()) {
            return ResultadoSeguimiento.error(
                    MensajesSeguimientos.mensaje(CodigoError.PERIODICIDAD_NO_VALIDA, ProtocoloSeguimientos.CAMPO_INTERVALO),
                    ProtocoloSeguimientos.CAMPO_INTERVALO);
        }
        intervalo = intervaloOpt.get();

        LocalDate primeraRevision = null;
        if (primeraRevisionTexto != null && !primeraRevisionTexto.isBlank()) {
            Optional<LocalDate> f1 = FormatosSeguimientos.parsearFecha(primeraRevisionTexto);
            if (f1.isEmpty()) {
                return ResultadoSeguimiento.error(
                        MensajesSeguimientos.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION),
                        ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION);
            }
            primeraRevision = f1.get();
        }

        LocalDate fechaFin = null;
        if (fechaFinTexto != null && !fechaFinTexto.isBlank()) {
            Optional<LocalDate> ff = FormatosSeguimientos.parsearFecha(fechaFinTexto);
            if (ff.isEmpty()) {
                return ResultadoSeguimiento.error(
                        MensajesSeguimientos.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloSeguimientos.CAMPO_FECHA_FIN),
                        ProtocoloSeguimientos.CAMPO_FECHA_FIN);
            }
            fechaFin = ff.get();
        }

        Integer maxRevisiones = null;
        if (maxRevisionesTexto != null && !maxRevisionesTexto.isBlank()) {
            Optional<Integer> mr = FormatosSeguimientos.parsearEntero(maxRevisionesTexto);
            if (mr.isEmpty()) {
                return ResultadoSeguimiento.error(
                        MensajesSeguimientos.mensaje(CodigoError.VIGENCIA_NO_VALIDA, ProtocoloSeguimientos.CAMPO_MAX_REVISIONES),
                        ProtocoloSeguimientos.CAMPO_MAX_REVISIONES);
            }
            maxRevisiones = mr.get();
        }

        PrescribirSeguimientoRequestDTO req = new PrescribirSeguimientoRequestDTO(
                idMedico, dniPaciente, idTipoPrueba == null ? 0 : idTipoPrueba,
                indicacion, justificacion, prioridad,
                intervalo, unidad, primeraRevision, fechaFin, maxRevisiones);
        return prescribir(req);
    }

    public ResultadoSeguimiento<PrescripcionSeguimiento> finalizar(
            String idMedico, long idSeguimiento, String motivo) {
        Optional<ErrorCampo> errMed = validador.validarMedico(idMedico);
        if (errMed.isPresent()) {
            return falloValidacion(errMed.get());
        }
        Optional<ErrorCampo> errMotivo = validador.validarMotivoFinalizacion(motivo);
        if (errMotivo.isPresent()) {
            return falloValidacion(errMotivo.get());
        }
        FinalizarSeguimientoRequestDTO req = new FinalizarSeguimientoRequestDTO(
                idMedico.strip(), idSeguimiento, motivo.strip());
        return ejecutar(() -> servicio.finalizarSeguimiento(req), "Seguimiento finalizado correctamente.");
    }

    private <T> ResultadoSeguimiento<T> ejecutar(Supplier<T> accion, String mensajeOk) {
        try {
            return ResultadoSeguimiento.correcto(accion.get(), mensajeOk);
        } catch (ExcepcionServicioSeguimientos e) {
            return ResultadoSeguimiento.error(
                    MensajesSeguimientos.mensaje(e.codigo(), e.detalle()), e.detalle());
        }
    }

    private <T> ResultadoSeguimiento<T> falloValidacion(ErrorCampo error) {
        return ResultadoSeguimiento.error(
                MensajesSeguimientos.mensaje(error.codigo(), error.campo()), error.campo());
    }
}
