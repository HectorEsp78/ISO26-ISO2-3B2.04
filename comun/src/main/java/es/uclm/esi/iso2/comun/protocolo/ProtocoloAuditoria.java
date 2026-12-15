package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Protocolo de CU19 «Auditar actividades» (DEC-057 y DEC-169).
 *
 * <ul>
 *   <li>{@code CONSULTAR_ACTIVIDADES;desde;hasta;usuario;operacion;paciente;resultado;pagina;tamano}</li>
 *   <li>{@code CONSULTAR_ACCESOS_CLINICOS;desde;hasta;usuario;operacion;paciente;resultado;pagina;tamano}</li>
 *   <li>{@code OBTENER_EVENTO;idEvento}</li>
 * </ul>
 *
 * <p>Las respuestas de consulta son {@code OK;total;pagina;tamano;<evento>*n} y el detalle
 * {@code OK;<evento>}. Un evento tiene 14 campos.</p>
 */
public final class ProtocoloAuditoria {

    public static final String CONSULTAR_ACTIVIDADES = "CONSULTAR_ACTIVIDADES";
    public static final String CONSULTAR_ACCESOS_CLINICOS = "CONSULTAR_ACCESOS_CLINICOS";
    public static final String OBTENER_EVENTO = "OBTENER_EVENTO";

    public static final int CAMPOS_EVENTO = 14;
    public static final int CAMPOS_CONSULTA = 8;

    public static final String CAMPO_DESDE = "desde";
    public static final String CAMPO_HASTA = "hasta";
    public static final String CAMPO_USUARIO = "usuario";
    public static final String CAMPO_OPERACION = "operacion";
    public static final String CAMPO_PACIENTE = "paciente";
    public static final String CAMPO_RESULTADO = "resultado";
    public static final String CAMPO_PAGINA = "pagina";
    public static final String CAMPO_TAMANO = "tamano";
    public static final String CAMPO_ID_EVENTO = "idEvento";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private ProtocoloAuditoria() {
    }

    /** Un argumento de la consulta no tiene el formato esperado; {@link #campo()} dice cuál (FA-01 y CA-08). */
    public static class CampoNoValidoException extends IllegalArgumentException {

        private final String campo;

        CampoNoValidoException(String campo, Throwable causa) {
            super("Campo no válido: " + campo, causa);
            this.campo = campo;
        }

        public String campo() {
            return campo;
        }
    }

    /** Consulta ya separada en filtro y paginación. */
    public record Consulta(FiltroAuditoria filtro, int pagina, int tamano) {
    }

    // ---- Eventos ----

    public static List<String> camposEvento(EventoAuditoria evento) {
        return List.of(
                String.valueOf(evento.id()),
                evento.fechaHora() == null ? "" : evento.fechaHora().format(FECHA_HORA),
                texto(evento.idUsuario()),
                evento.rol() == null ? "" : evento.rol().name(),
                texto(evento.operacion()),
                texto(evento.descripcionOperacion()),
                texto(evento.modulo()),
                texto(evento.entidad()),
                texto(evento.idEntidad()),
                texto(evento.paciente()),
                evento.resultado() == null ? "" : evento.resultado().name(),
                texto(evento.motivo()),
                texto(evento.detalle()),
                String.valueOf(evento.accesoClinico()));
    }

    /**
     * Lee un evento a partir de los 14 campos que empiezan en {@code desde}.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no tiene el formato esperado
     */
    public static EventoAuditoria eventoDesdeCampos(List<String> campos, int desde) {
        if (campos.size() - desde != CAMPOS_EVENTO) {
            throw new IllegalArgumentException(
                    "Se esperaban " + CAMPOS_EVENTO + " campos y hay " + (campos.size() - desde));
        }
        try {
            return new EventoAuditoria(
                    Long.parseLong(campos.get(desde)),
                    fechaHora(campos.get(desde + 1)),
                    campos.get(desde + 2),
                    Rol.valueOf(campos.get(desde + 3)),
                    campos.get(desde + 4),
                    campos.get(desde + 5),
                    campos.get(desde + 6),
                    campos.get(desde + 7),
                    campos.get(desde + 8),
                    campos.get(desde + 9),
                    ResultadoEvento.valueOf(campos.get(desde + 10)),
                    campos.get(desde + 11),
                    campos.get(desde + 12),
                    booleano(campos.get(desde + 13)));
        } catch (DateTimeParseException | IllegalArgumentException e) {
            if (e instanceof IllegalArgumentException && !(e instanceof DateTimeParseException)) {
                throw e;
            }
            throw new IllegalArgumentException("Evento de auditoría no válido", e);
        }
    }

    // ---- Peticiones ----

    public static String peticionConsultarActividades(FiltroAuditoria filtro, int pagina, int tamano) {
        return peticionConsultar(CONSULTAR_ACTIVIDADES, filtro, pagina, tamano);
    }

    public static String peticionConsultarAccesosClinicos(FiltroAuditoria filtro, int pagina, int tamano) {
        return peticionConsultar(CONSULTAR_ACCESOS_CLINICOS, filtro, pagina, tamano);
    }

    public static String peticionObtener(long idEvento) {
        return Protocolo.componer(OBTENER_EVENTO, String.valueOf(idEvento));
    }

    private static String peticionConsultar(String operacion, FiltroAuditoria filtro, int pagina, int tamano) {
        String operacionOModulo = filtro.operacion().isEmpty() ? filtro.modulo() : filtro.operacion();
        return Protocolo.componer(operacion,
                filtro.desde() == null ? "" : filtro.desde().format(FECHA),
                filtro.hasta() == null ? "" : filtro.hasta().format(FECHA),
                filtro.usuario(),
                operacionOModulo,
                filtro.paciente(),
                filtro.resultado() == null ? "" : filtro.resultado().name(),
                String.valueOf(pagina),
                String.valueOf(tamano));
    }

    /**
     * Lee los argumentos de una consulta (sin la operación).
     *
     * @throws CampoNoValidoException   si algún argumento no tiene el formato esperado
     * @throws IllegalArgumentException si el número de argumentos no es el esperado
     */
    public static Consulta consultaDesdeArgumentos(List<String> argumentos) {
        if (argumentos.size() != CAMPOS_CONSULTA) {
            throw new IllegalArgumentException(
                    "Se esperaban " + CAMPOS_CONSULTA + " argumentos y hay " + argumentos.size());
        }
        LocalDate desde = fechaOpcional(argumentos.get(0), CAMPO_DESDE);
        LocalDate hasta = fechaOpcional(argumentos.get(1), CAMPO_HASTA);
        String operacionOModulo = argumentos.get(3).strip();
        boolean esModulo = operacionOModulo.startsWith("CU");
        FiltroAuditoria filtro = new FiltroAuditoria(desde, hasta, argumentos.get(2),
                esModulo ? "" : operacionOModulo, esModulo ? operacionOModulo : "",
                argumentos.get(4), resultadoOpcional(argumentos.get(5)), TipoAuditoria.ACTIVIDADES);
        return new Consulta(filtro, entero(argumentos.get(6), CAMPO_PAGINA),
                entero(argumentos.get(7), CAMPO_TAMANO));
    }

    // ---- Respuestas ----

    public static String respuestaPagina(PaginaEventos pagina) {
        List<String> campos = new ArrayList<>(4 + pagina.eventos().size() * CAMPOS_EVENTO);
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(pagina.total()));
        campos.add(String.valueOf(pagina.pagina()));
        campos.add(String.valueOf(pagina.tamano()));
        pagina.eventos().forEach(evento -> campos.addAll(camposEvento(evento)));
        return Protocolo.componer(campos);
    }

    public static String respuestaEvento(EventoAuditoria evento) {
        List<String> campos = new ArrayList<>(1 + CAMPOS_EVENTO);
        campos.add(Protocolo.OK);
        campos.addAll(camposEvento(evento));
        return Protocolo.componer(campos);
    }

    /**
     * Lee una respuesta {@code total;pagina;tamano;<evento>*n} (sin el {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos o su formato no son válidos
     */
    public static PaginaEventos paginaDesdeCampos(List<String> campos) {
        if (campos.size() < 3) {
            throw new IllegalArgumentException("Faltan la cabecera de la página");
        }
        int resto = campos.size() - 3;
        if (resto % CAMPOS_EVENTO != 0) {
            throw new IllegalArgumentException("El número de campos no cuadra con los eventos");
        }
        long total;
        int pagina;
        int tamano;
        try {
            total = Long.parseLong(campos.get(0));
            pagina = Integer.parseInt(campos.get(1));
            tamano = Integer.parseInt(campos.get(2));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Cabecera de página no válida", e);
        }
        if (total < 0 || pagina < 1 || tamano < 1) {
            throw new IllegalArgumentException("Cabecera de página no válida");
        }
        List<EventoAuditoria> eventos = new ArrayList<>(resto / CAMPOS_EVENTO);
        for (int i = 3; i < campos.size(); i += CAMPOS_EVENTO) {
            eventos.add(eventoDesdeCampos(campos.subList(i, i + CAMPOS_EVENTO), 0));
        }
        return new PaginaEventos(eventos, total, pagina, tamano);
    }

    // ---- Auxiliares ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static LocalDate fechaOpcional(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.strip(), FECHA);
        } catch (DateTimeParseException e) {
            throw new CampoNoValidoException(campo, e);
        }
    }

    private static LocalDateTime fechaHora(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return LocalDateTime.parse(valor, FECHA_HORA);
    }

    private static ResultadoEvento resultadoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return ResultadoEvento.valueOf(valor.strip());
        } catch (IllegalArgumentException e) {
            throw new CampoNoValidoException(CAMPO_RESULTADO, e);
        }
    }

    private static int entero(String valor, String campo) {
        try {
            return Integer.parseInt(valor.strip());
        } catch (RuntimeException e) {
            throw new CampoNoValidoException(campo, e);
        }
    }

    private static boolean booleano(String valor) {
        if ("true".equals(valor)) {
            return true;
        }
        if ("false".equals(valor)) {
            return false;
        }
        throw new IllegalArgumentException("Valor booleano no válido: " + valor);
    }
}
