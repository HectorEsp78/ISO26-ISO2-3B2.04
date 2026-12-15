package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.dominio.ValidadorAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Reglas de negocio de CU19 (DEC-169). */
public class AuditoriaService implements IAuditoriaService {

    private static final System.Logger LOG = System.getLogger(AuditoriaService.class.getName());

    /** Máximo de eventos por página (RN-11). */
    public static final int TAMANO_MAXIMO = 50;

    private final IAuditoriaDAO dao;
    private final IPacienteService pacientes;
    private final Clock reloj;

    public AuditoriaService(IAuditoriaDAO dao, IPacienteService pacientes, Clock reloj) {
        this.dao = dao;
        this.pacientes = pacientes;
        this.reloj = reloj;
    }

    @Override
    public long registrar(DatosEventoAuditoria datos) {
        Rol rol = datos.rol() == null ? Rol.DESCONOCIDO : datos.rol();
        ResultadoEvento resultado = datos.resultado() == null ? ResultadoEvento.FALLO : datos.resultado();
        EventoAuditoria evento = new EventoAuditoria(0, LocalDateTime.now(reloj),
                texto(datos.idUsuario()), rol, texto(datos.operacion()),
                texto(datos.descripcionOperacion()), texto(datos.modulo()), texto(datos.entidad()),
                texto(datos.idEntidad()), texto(datos.paciente()), resultado, texto(datos.motivo()),
                texto(datos.detalle()), datos.accesoClinico());
        try {
            return dao.insertar(evento);
        } catch (ErrorPersistencia e) {
            throw new AuditoriaException(CodigoError.ERROR_INTERNO);
        }
    }

    @Override
    public PaginaEventos consultar(Sesion sesion, FiltroAuditoria filtro, int pagina, int tamano) {
        if (!AutorizacionAuditoria.esAdministrador(sesion == null ? null : sesion.rol())) {
            String operacion = filtro != null && filtro.tipo() == TipoAuditoria.ACCESOS_CLINICOS
                    ? ProtocoloAuditoria.CONSULTAR_ACCESOS_CLINICOS
                    : ProtocoloAuditoria.CONSULTAR_ACTIVIDADES;
            registrarDenegado(sesion, operacion, "Consulta de auditoría denegada", "CU19");
            throw new AuditoriaException(CodigoError.ACCESO_DENEGADO);
        }
        FiltroAuditoria normalizado = normalizar(filtro);
        Optional<ErrorCampo> error = ValidadorAuditoria.validarFiltros(normalizado);
        if (error.isPresent()) {
            throw new AuditoriaException(error.get().codigo(), error.get().campo());
        }
        if (pagina < 1) {
            throw new AuditoriaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_PAGINA);
        }
        if (tamano < 1) {
            throw new AuditoriaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_TAMANO);
        }
        if (!normalizado.usuario().isEmpty() && !dao.existeUsuario(normalizado.usuario())) {
            throw new AuditoriaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_USUARIO);
        }
        comprobarPaciente(normalizado.paciente());
        int limite = Math.min(tamano, TAMANO_MAXIMO);
        long total = dao.contar(normalizado);
        long desplazamiento = (pagina - 1L) * limite;
        if (desplazamiento >= total) {
            return new PaginaEventos(List.of(), total, pagina, limite);
        }
        List<EventoAuditoria> eventos = dao.buscar(normalizado, limite, Math.toIntExact(desplazamiento));
        return new PaginaEventos(eventos, total, pagina, limite);
    }

    @Override
    public EventoAuditoria obtener(Sesion sesion, long idEvento) {
        if (!AutorizacionAuditoria.esAdministrador(sesion == null ? null : sesion.rol())) {
            registrarDenegado(sesion, ProtocoloAuditoria.OBTENER_EVENTO, "Detalle de auditoría denegado", "CU19");
            throw new AuditoriaException(CodigoError.ACCESO_DENEGADO);
        }
        return dao.buscarPorId(idEvento)
                .orElseThrow(() -> new AuditoriaException(CodigoError.EVENTO_NO_ENCONTRADO));
    }

    private void comprobarPaciente(String paciente) {
        if (paciente.isEmpty()) {
            return;
        }
        try {
            pacientes.comprobar(paciente);
        } catch (PacienteException e) {
            throw new AuditoriaException(e.codigo());
        }
    }

    private void registrarDenegado(Sesion sesion, String operacion, String descripcion, String modulo) {
        try {
            registrar(AuditoriaEventos.denegado(sesion, operacion, descripcion, modulo));
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "No se pudo registrar el intento denegado de auditoría", e);
        }
    }

    private static FiltroAuditoria normalizar(FiltroAuditoria filtro) {
        if (filtro == null) {
            throw new AuditoriaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAuditoria.CAMPO_DESDE);
        }
        return filtro.tipo() == null
                ? new FiltroAuditoria(filtro.desde(), filtro.hasta(), filtro.usuario(), filtro.operacion(),
                        filtro.modulo(), filtro.paciente(), filtro.resultado(), TipoAuditoria.ACTIVIDADES)
                : filtro;
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
