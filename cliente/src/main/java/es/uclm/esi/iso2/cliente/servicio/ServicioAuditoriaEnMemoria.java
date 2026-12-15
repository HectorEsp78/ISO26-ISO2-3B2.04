package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ServicioAuditoriaEnMemoria implements IServicioAuditoria {

    private final List<EventoAuditoria> eventos;

    public ServicioAuditoriaEnMemoria(List<EventoAuditoria> eventos) {
        this.eventos = new ArrayList<>(eventos);
        this.eventos.sort(orden());
    }

    public static ServicioAuditoriaEnMemoria conDatosDeEjemplo() {
        List<EventoAuditoria> datos = List.of(
                new EventoAuditoria(1, LocalDateTime.of(2026, 12, 14, 9, 0), "admin1", Rol.ADMINISTRADOR,
                        "ALTA_PACIENTE", "Alta de paciente", "CU12", "PACIENTE", "1", "12345678Z",
                        ResultadoEvento.EXITO, "", "", false),
                new EventoAuditoria(2, LocalDateTime.of(2026, 12, 14, 10, 0), "medico1", Rol.MEDICO,
                        "CONSULTAR_HISTORIAL", "Consulta de historial", "CU03", "HISTORIAL", "", "12345678Z",
                        ResultadoEvento.EXITO, "", "", true),
                new EventoAuditoria(3, LocalDateTime.of(2026, 12, 15, 8, 30), "administrativo1", Rol.ADMINISTRATIVO,
                        "ASIGNAR_CITA", "Asignación de cita", "CU13", "CITA", "7", "12345678Z",
                        ResultadoEvento.FALLO, "FECHA_PASADA", "cita", true),
                new EventoAuditoria(4, LocalDateTime.of(2026, 12, 15, 11, 0), "admin1", Rol.ADMINISTRADOR,
                        "CONSULTAR_ACTIVIDADES", "Consulta de auditoría", "CU19", "AUDITORIA", "", "",
                        ResultadoEvento.DENEGADO, "ACCESO_DENEGADO", "", false));
        return new ServicioAuditoriaEnMemoria(datos);
    }

    @Override
    public PaginaEventos consultar(FiltroAuditoria filtros, int pagina, int tamano) {
        if (pagina < 1) {
            throw new ExcepcionServicioAuditoria(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_PAGINA, null);
        }
        if (tamano < 1) {
            throw new ExcepcionServicioAuditoria(CodigoError.CAMPO_NO_VALIDO, ProtocoloAuditoria.CAMPO_TAMANO, null);
        }
        FiltroAuditoria filtro = filtros == null
                ? new FiltroAuditoria(null, null, "", "", "", "", null, TipoAuditoria.ACTIVIDADES)
                : filtros;
        List<EventoAuditoria> filtrados = eventos.stream().filter(e -> cumple(e, filtro)).toList();
        long total = filtrados.size();
        if (total == 0) {
            return PaginaEventos.vacia(pagina, tamano);
        }
        long desde = (long) (pagina - 1) * tamano;
        if (desde >= total) {
            return new PaginaEventos(List.of(), total, pagina, tamano);
        }
        int hasta = (int) Math.min(desde + tamano, total);
        return new PaginaEventos(filtrados.subList((int) desde, hasta), total, pagina, tamano);
    }

    @Override
    public EventoAuditoria obtener(long idEvento) {
        return eventos.stream()
                .filter(e -> e.id() == idEvento)
                .findFirst()
                .orElseThrow(() -> new ExcepcionServicioAuditoria(CodigoError.EVENTO_NO_ENCONTRADO));
    }

    private static boolean cumple(EventoAuditoria evento, FiltroAuditoria filtro) {
        LocalDate dia = evento.fechaHora() == null ? null : evento.fechaHora().toLocalDate();
        if (filtro.desde() != null && (dia == null || dia.isBefore(filtro.desde()))) {
            return false;
        }
        if (filtro.hasta() != null && (dia == null || dia.isAfter(filtro.hasta()))) {
            return false;
        }
        return coincide(evento.idUsuario(), filtro.usuario())
                && coincide(evento.operacion(), filtro.operacion())
                && coincide(evento.modulo(), filtro.modulo())
                && coincide(evento.paciente(), filtro.paciente())
                && (filtro.resultado() == null || filtro.resultado() == evento.resultado())
                && (filtro.tipo() != TipoAuditoria.ACCESOS_CLINICOS || evento.accesoClinico());
    }

    private static boolean coincide(String valor, String filtro) {
        return filtro == null || filtro.isBlank() || filtro.strip().equals(valor);
    }

    private static Comparator<EventoAuditoria> orden() {
        return Comparator.comparing(EventoAuditoria::fechaHora,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Comparator.comparingLong(EventoAuditoria::id).reversed());
    }
}
