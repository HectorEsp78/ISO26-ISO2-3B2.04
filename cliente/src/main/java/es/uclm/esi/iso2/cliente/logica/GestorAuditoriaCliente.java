package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAuditoria;
import es.uclm.esi.iso2.cliente.servicio.IServicioAuditoria;
import es.uclm.esi.iso2.cliente.servicio.SesionCliente;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.ValidadorAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class GestorAuditoriaCliente {

    public static final int TAMANO_PAGINA = 50;

    private final IServicioAuditoria servicio;
    private final String usuario;
    private final Rol rol;

    public GestorAuditoriaCliente(IServicioAuditoria servicio) {
        this.servicio = servicio;
        Sesion sesion = SesionCliente.sesion().orElse(null);
        this.usuario = sesion == null ? "" : sesion.idUsuario();
        this.rol = sesion == null ? null : sesion.rol();
    }

    public String usuario() {
        return usuario;
    }

    public Rol rol() {
        return rol;
    }

    public FiltroAuditoria filtrosPorDefecto() {
        return filtrosPorDefecto(LocalDate.now());
    }

    public FiltroAuditoria filtrosPorDefecto(LocalDate hoy) {
        return ValidadorAuditoria.porDefecto(hoy);
    }

    public ResultadoAuditoria<PaginaEventos> consultar(FiltroAuditoria filtros, int pagina) {
        Optional<ErrorCampo> error = ValidadorAuditoria.validarFiltros(filtros);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        if (pagina < 1) {
            return errorDeValidacion(new ErrorCampo(ProtocoloAuditoria.CAMPO_PAGINA, CodigoError.CAMPO_NO_VALIDO));
        }
        return llamar(() -> servicio.consultar(filtros, pagina, TAMANO_PAGINA),
                p -> p.eventos().isEmpty() ? MensajesAuditoria.SIN_EVENTOS : MensajesAuditoria.recuento(p.total()));
    }

    public ResultadoAuditoria<EventoAuditoria> obtener(long idEvento) {
        if (idEvento < 1) {
            return errorDeValidacion(new ErrorCampo(ProtocoloAuditoria.CAMPO_ID_EVENTO, CodigoError.CAMPO_NO_VALIDO));
        }
        return llamar(() -> servicio.obtener(idEvento), e -> "");
    }

    private <T> ResultadoAuditoria<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoAuditoria.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioAuditoria e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoAuditoria.sinConexion(MensajesAuditoria.mensaje(e.codigo(), null));
            }
            String campo = switch (e.codigo()) {
                case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO -> e.detalle();
                case PACIENTE_NO_ENCONTRADO -> ProtocoloAuditoria.CAMPO_PACIENTE;
                default -> null;
            };
            return ResultadoAuditoria.error(MensajesAuditoria.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoAuditoria<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoAuditoria.error(MensajesAuditoria.mensaje(error.codigo(), error.campo()), error.campo());
    }
}
