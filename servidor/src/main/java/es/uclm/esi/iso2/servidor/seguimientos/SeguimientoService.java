package es.uclm.esi.iso2.servidor.seguimientos;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorSeguimiento;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de negocio de CU07 «Prescribir prueba de seguimiento» (RN-01 a RN-11).
 */
public class SeguimientoService implements ISeguimientoService {

    private static final System.Logger LOG = System.getLogger(SeguimientoService.class.getName());

    public static final int ANTELACION_DEFECTO_DIAS = 15;
    public static final String MOTIVO_BAJA_PACIENTE = "Baja del paciente";
    public static final String MOTIVO_LIMITE_ALCANZADO = "Límite de seguimiento alcanzado";

    private final ISeguimientoDAO dao;
    private final IPacienteService pacientes;
    private final ICatalogoPruebas catalogo;
    private final ISolicitudService solicitudes;
    private final ValidadorSeguimiento validador;
    private final Clock reloj;
    private final int antelacionDias;

    public SeguimientoService(ISeguimientoDAO dao, IPacienteService pacientes,
            ICatalogoPruebas catalogo, ISolicitudService solicitudes, Clock reloj) {
        this(dao, pacientes, catalogo, solicitudes, new ValidadorSeguimiento(), reloj, ANTELACION_DEFECTO_DIAS);
    }

    public SeguimientoService(ISeguimientoDAO dao, IPacienteService pacientes,
            ICatalogoPruebas catalogo, ISolicitudService solicitudes,
            ValidadorSeguimiento validador, Clock reloj, int antelacionDias) {
        if (antelacionDias < 0) {
            throw new IllegalArgumentException("La antelación en días no puede ser negativa");
        }
        this.dao = dao;
        this.pacientes = pacientes;
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
        this.validador = validador;
        this.reloj = reloj;
        this.antelacionDias = antelacionDias;
    }

    @Override
    public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
        LocalDate hoy = LocalDate.now(reloj);
        Optional<ErrorCampo> err = validador.validarPrescripcion(req, hoy);
        if (err.isPresent()) {
            throw new SeguimientoException(err.get().codigo(), err.get().campo());
        }

        String dni = Paciente.normalizarDni(req.dniPaciente());
        comprobarPacienteActivo(dni);
        comprobarTipoPruebaActivo(req.idTipoPrueba());

        LocalDateTime ahora = ahora();
        PrescripcionSeguimiento nueva = new PrescripcionSeguimiento(
                0L,
                dni,
                req.idMedico().strip(),
                req.idTipoPrueba(),
                req.indicacionClinica().strip(),
                req.justificacion().strip(),
                req.prioridad(),
                req.intervaloPeriodicidad(),
                req.unidadPeriodicidad(),
                req.fechaPrimeraRevision(),
                req.fechaPrimeraRevision(),
                req.fechaFin(),
                req.maxRevisiones(),
                0,
                ahora,
                EstadoSeguimiento.ACTIVO,
                null,
                null);

        PrescripcionSeguimiento guardada = dao.crear(nueva);
        try {
            if (procesarCicloSiProcede(guardada, hoy)) {
                return dao.buscarPorId(guardada.id()).orElse(guardada);
            }
        } catch (RuntimeException e) {
            // Si falla la generación de la primera solicitud no debe quedar registrado el seguimiento.
            dao.eliminar(guardada.id());
            throw e;
        }
        return guardada;
    }

    @Override
    public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro) {
        validarMedico(idMedico);
        return dao.buscarPorMedico(idMedico.strip(), filtro);
    }

    @Override
    public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
        PrescripcionSeguimiento s = obtenerPropio(idMedico, idSeguimiento);
        return new DetalleSeguimientoDTO(s, dao.listarCiclos(s.id()));
    }

    @Override
    public synchronized PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
        if (req == null) {
            throw new SeguimientoException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_ID);
        }
        PrescripcionSeguimiento actual = obtenerPropio(req.idMedico(), req.idSeguimiento());
        if (!actual.estaActivo()) {
            throw new SeguimientoException(CodigoError.SEGUIMIENTO_NO_MODIFICABLE, ProtocoloSeguimientos.CAMPO_ID);
        }
        Optional<ErrorCampo> errMotivo = validador.validarMotivoFinalizacion(req.motivo());
        if (errMotivo.isPresent()) {
            throw new SeguimientoException(errMotivo.get().codigo(), errMotivo.get().campo());
        }
        String motivo = req.motivo().strip();
        LocalDateTime ahora = ahora();
        if (!dao.marcarFinalizado(actual.id(), motivo, ahora)) {
            throw new SeguimientoException(CodigoError.SEGUIMIENTO_NO_MODIFICABLE, ProtocoloSeguimientos.CAMPO_ID);
        }
        return dao.buscarPorId(actual.id()).orElseThrow(
                () -> new SeguimientoException(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_ID));
    }

    @Override
    public synchronized int revisarSeguimientos() {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate limite = hoy.plusDays(antelacionDias);
        List<PrescripcionSeguimiento> elegibles = dao.buscarActivosHasta(limite);
        int generadas = 0;
        for (PrescripcionSeguimiento seg : elegibles) {
            if (procesarCicloSiProcede(seg, hoy)) {
                generadas++;
            }
        }
        return generadas;
    }

    @Override
    public List<PrescripcionSeguimiento> listarSeguimientosPaciente(String dniPaciente) {
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new SeguimientoException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_DNI);
        }
        return dao.buscarPorPaciente(Paciente.normalizarDni(dniPaciente));
    }

    // ---- Auxiliares privados ----

    private boolean procesarCicloSiProcede(PrescripcionSeguimiento seg, LocalDate hoy) {
        if (!seg.estaActivo() || seg.fechaProximaRevision() == null) {
            return false;
        }
        if (seg.fechaProximaRevision().isAfter(hoy.plusDays(antelacionDias))) {
            return false;
        }
        EstadoPaciente estadoPaciente = estadoPacienteSeguro(seg.dniPaciente());
        if (estadoPaciente == EstadoPaciente.BAJA) {
            dao.marcarFinalizado(seg.id(), MOTIVO_BAJA_PACIENTE, ahora());
            LOG.log(System.Logger.Level.INFO,
                    "Seguimiento {0} finalizado automáticamente por baja del paciente", seg.id());
            return false;
        }
        if (estadoPaciente == null) {
            LOG.log(System.Logger.Level.WARNING,
                    "Seguimiento {0} omitido: paciente no encontrado en CU12", seg.id());
            return false;
        }
        if (!tipoPruebaActivoSeguro(seg.idTipoPrueba())) {
            LOG.log(System.Logger.Level.WARNING,
                    "Seguimiento {0} omitido: tipo de prueba {1} inactivo o inexistente",
                    seg.id(), seg.idTipoPrueba());
            return false;
        }

        int numeroCiclo = seg.revisionesGeneradas() + 1;
        if (dao.existeCiclo(seg.id(), numeroCiclo)) {
            return false;
        }

        DatosSolicitud datosSolicitud = new DatosSolicitud(
                seg.dniPaciente(),
                seg.idTipoPrueba(),
                seg.indicacionClinica(),
                seg.justificacion(),
                seg.prioridad());
        Solicitud creada = solicitudes.crearSolicitud(seg.idMedico(), datosSolicitud);

        LocalDateTime ahora = ahora();
        dao.registrarCiclo(new CicloSeguimiento(seg.id(), numeroCiclo, seg.fechaProximaRevision(), creada.id(), ahora));

        LocalDate siguiente = validador.calcularSiguienteFecha(
                seg.fechaProximaRevision(), seg.intervaloPeriodicidad(), seg.unidadPeriodicidad());
        boolean alcanzaMax = seg.maxRevisiones() != null && numeroCiclo >= seg.maxRevisiones();
        boolean superaFechaFin = seg.fechaFin() != null && siguiente.isAfter(seg.fechaFin());

        if (alcanzaMax || superaFechaFin) {
            dao.actualizarAvance(seg.id(), numeroCiclo, null,
                    EstadoSeguimiento.FINALIZADO, MOTIVO_LIMITE_ALCANZADO, ahora);
        } else {
            dao.actualizarAvance(seg.id(), numeroCiclo, siguiente, EstadoSeguimiento.ACTIVO, null, null);
        }
        return true;
    }

    private void validarMedico(String idMedico) {
        Optional<ErrorCampo> err = validador.validarMedico(idMedico);
        if (err.isPresent()) {
            throw new SeguimientoException(err.get().codigo(), err.get().campo());
        }
    }

    private PrescripcionSeguimiento obtenerPropio(String idMedico, long idSeguimiento) {
        validarMedico(idMedico);
        PrescripcionSeguimiento s = dao.buscarPorId(idSeguimiento).orElseThrow(
                () -> new SeguimientoException(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_ID));
        if (!s.idMedico().equals(idMedico.strip())) {
            throw new SeguimientoException(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_ID);
        }
        return s;
    }

    private void comprobarPacienteActivo(String dni) {
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(dni);
        } catch (PacienteException e) {
            throw new SeguimientoException(e.codigo(), ProtocoloSeguimientos.CAMPO_DNI);
        }
        if (estado == EstadoPaciente.BAJA) {
            throw new SeguimientoException(CodigoError.PACIENTE_DE_BAJA, ProtocoloSeguimientos.CAMPO_DNI);
        }
    }

    private EstadoPaciente estadoPacienteSeguro(String dni) {
        try {
            return pacientes.comprobar(dni);
        } catch (PacienteException e) {
            return null;
        }
    }

    private void comprobarTipoPruebaActivo(int idTipoPrueba) {
        TipoPrueba tipo;
        try {
            tipo = catalogo.obtenerTipoPrueba(idTipoPrueba);
        } catch (SolicitudException e) {
            throw new SeguimientoException(e.codigo(), ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA);
        }
        if (!tipo.activo()) {
            throw new SeguimientoException(CodigoError.TIPO_PRUEBA_INACTIVO, ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA);
        }
    }

    private boolean tipoPruebaActivoSeguro(int idTipoPrueba) {
        try {
            return catalogo.obtenerTipoPrueba(idTipoPrueba).activo();
        } catch (SolicitudException e) {
            return false;
        }
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).withSecond(0).withNano(0);
    }
}
