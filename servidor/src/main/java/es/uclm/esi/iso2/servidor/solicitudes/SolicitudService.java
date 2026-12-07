package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorSolicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de negocio de CU06 (DEC-083).
 *
 * <p>Orden de las comprobaciones al crear: datos obligatorios y formato (DEC-081), paciente
 * activo (RN-02), tipo de prueba existente y activo (RN-03) y, por último, se guarda la solicitud
 * con la fecha del reloj y el estado {@code PENDIENTE_DE_CITAR} (RN-06).</p>
 */
public class SolicitudService implements ISolicitudService {

    private static final System.Logger LOG = System.getLogger(SolicitudService.class.getName());

    private final ISolicitudDAO dao;
    private final IPacienteService pacientes;
    private final ICatalogoPruebas catalogo;
    private final Clock reloj;
    private final ValidadorSolicitud validador = new ValidadorSolicitud();

    public SolicitudService(ISolicitudDAO dao, IPacienteService pacientes, ICatalogoPruebas catalogo) {
        this(dao, pacientes, catalogo, Clock.systemDefaultZone());
    }

    /** Permite fijar el momento actual en las pruebas. */
    public SolicitudService(ISolicitudDAO dao, IPacienteService pacientes, ICatalogoPruebas catalogo,
            Clock reloj) {
        this.dao = dao;
        this.pacientes = pacientes;
        this.catalogo = catalogo;
        this.reloj = reloj;
    }

    @Override
    public Solicitud crearSolicitud(String idMedico, DatosSolicitud datos) {
        Optional<ErrorCampo> error = validador.validar(idMedico, datos);
        if (error.isPresent()) {
            throw new SolicitudException(error.get().codigo(), error.get().campo());
        }
        DatosSolicitud d = validador.normalizar(datos);
        String medico = validador.normalizar(idMedico);
        comprobarPaciente(d.dniPaciente());
        TipoPrueba tipo = catalogo.obtenerTipoPrueba(d.idTipoPrueba());
        if (!tipo.activo()) {
            throw new SolicitudException(CodigoError.TIPO_PRUEBA_INACTIVO,
                    ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA);
        }
        Solicitud nueva = new Solicitud(0, d.dniPaciente(), medico, d.idTipoPrueba(),
                d.indicacionClinica(), d.justificacion(), d.prioridad(), LocalDateTime.now(reloj),
                EstadoSolicitud.PENDIENTE_DE_CITAR, null);
        return dao.insertar(nueva);
    }

    @Override
    public Solicitud obtenerSolicitud(long id) {
        return dao.buscarPorId(id)
                .orElseThrow(() -> new SolicitudException(CodigoError.SOLICITUD_NO_ENCONTRADA));
    }

    @Override
    public List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro) {
        String medico = medicoValido(idMedico);
        FiltroSolicitudes f = filtro == null ? FiltroSolicitudes.SIN_FILTROS : filtro;
        if (f.desde() != null && f.hasta() != null && f.hasta().isBefore(f.desde())) {
            throw new SolicitudException(CodigoError.CAMPO_NO_VALIDO, ProtocoloSolicitudes.CAMPO_HASTA);
        }
        String dni = Paciente.normalizarDni(f.dniPaciente());
        return dao.buscar(medico, new FiltroSolicitudes(dni.isEmpty() ? null : dni, f.estado(),
                f.desde(), f.hasta()));
    }

    @Override
    public List<Solicitud> solicitudesConCita(String idMedico, String dni) {
        String medico = medicoValido(idMedico);
        String normalizado = Paciente.normalizarDni(dni);
        return dao.conCita(medico, normalizado.isEmpty() ? null : normalizado);
    }

    @Override
    public Solicitud asignarCita(long idSolicitud, long idCita) {
        Solicitud actual = obtenerSolicitud(idSolicitud);
        if (actual.estado() != EstadoSolicitud.PENDIENTE_DE_CITAR || !dao.asignarCita(idSolicitud, idCita)) {
            throw new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);
        }
        return obtenerSolicitud(idSolicitud);
    }

    @Override
    public Solicitud marcarRealizada(long idSolicitud) {
        Solicitud actual = obtenerSolicitud(idSolicitud);
        if (actual.estado() != EstadoSolicitud.CITADA || !dao.marcarRealizada(idSolicitud)) {
            throw new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);
        }
        return obtenerSolicitud(idSolicitud);
    }

    @Override
    public Solicitud marcarCancelada(long idSolicitud) {
        Solicitud actual = obtenerSolicitud(idSolicitud);
        boolean cancelable = actual.estado() == EstadoSolicitud.PENDIENTE_DE_CITAR
                || actual.estado() == EstadoSolicitud.CITADA;
        if (!cancelable || !dao.marcarCancelada(idSolicitud)) {
            throw new SolicitudException(CodigoError.SOLICITUD_NO_MODIFICABLE);
        }
        return obtenerSolicitud(idSolicitud);
    }

    @Override
    public void desasignarCita(long idCita) {
        Optional<Solicitud> solicitud = dao.buscarPorCita(idCita);
        if (solicitud.isEmpty()) {
            return;
        }
        if (solicitud.get().estado() != EstadoSolicitud.CITADA) {
            LOG.log(System.Logger.Level.WARNING,
                    "La solicitud " + solicitud.get().id() + " no está CITADA; no se libera la cita " + idCita);
            return;
        }
        if (!dao.desasignarCita(idCita)) {
            LOG.log(System.Logger.Level.WARNING,
                    "No se ha podido liberar la solicitud de la cita " + idCita);
        }
    }

    private void comprobarPaciente(String dni) {
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(dni);
        } catch (PacienteException e) {
            throw new SolicitudException(e.codigo(),
                    e.campo() == null ? null : ProtocoloSolicitudes.CAMPO_DNI);
        }
        if (estado != EstadoPaciente.ACTIVO) {
            throw new SolicitudException(CodigoError.PACIENTE_DE_BAJA, ProtocoloSolicitudes.CAMPO_DNI);
        }
    }

    private String medicoValido(String idMedico) {
        Optional<ErrorCampo> error = validador.validarMedico(idMedico);
        if (error.isPresent()) {
            throw new SolicitudException(error.get().codigo(), error.get().campo());
        }
        return validador.normalizar(idMedico);
    }
}
