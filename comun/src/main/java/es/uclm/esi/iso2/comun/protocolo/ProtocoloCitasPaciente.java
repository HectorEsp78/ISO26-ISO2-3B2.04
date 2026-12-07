package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y formato del protocolo de sockets para CU01 (Gestionar citas del paciente).
 * Reutiliza el mismo formato y escape que {@link Protocolo} (DEC-039 y DEC-057).
 *
 * <ul>
 *   <li>{@code <cita>}: 6 campos {@code idCita;dniPaciente;fechaHora;especialidad;facultativo;estado}.</li>
 *   <li>Fecha y hora en ISO ({@code aaaa-mm-ddThh:mm}).</li>
 * </ul>
 */
public final class ProtocoloCitasPaciente {

    public static final String LISTAR_MIS_CITAS = "LISTAR_MIS_CITAS";
    public static final String CONFIRMAR_CITA = "CONFIRMAR_CITA";
    public static final String SOLICITAR_CAMBIO_CITA = "SOLICITAR_CAMBIO_CITA";
    public static final String CANCELAR_CITA_PACIENTE = "CANCELAR_CITA_PACIENTE";

    /** Número de campos de una {@link CitaPacienteDTO} en el protocolo. */
    public static final int CAMPOS_CITA = 6;

    public static final String CAMPO_ID_CITA = "idCita";
    public static final String CAMPO_DNI = "dniPaciente";
    public static final String CAMPO_NUEVA_FECHA_HORA = "nuevaFechaHora";
    public static final String CAMPO_MOTIVO = "motivoCambio";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private ProtocoloCitasPaciente() {
    }

    /** Fecha y hora en formato ISO {@code aaaa-mm-ddThh:mm}, o cadena vacía si es {@code null}. */
    public static String texto(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    /** Los 6 campos de una {@link CitaPacienteDTO}. */
    public static List<String> camposCita(CitaPacienteDTO cita) {
        return List.of(
                String.valueOf(cita.idCita()),
                cita.dniPaciente(),
                texto(cita.fechaHora()),
                cita.especialidad(),
                cita.facultativo(),
                cita.estado().name());
    }

    /**
     * Construye una {@link CitaPacienteDTO} a partir de los 6 campos que empiezan en {@code desde}.
     *
     * @throws IllegalArgumentException si faltan campos o alguno tiene formato incorrecto
     */
    public static CitaPacienteDTO citaDesdeCampos(List<String> campos, int desde) {
        if (campos.size() - desde < CAMPOS_CITA) {
            throw new IllegalArgumentException("Faltan campos de la cita");
        }
        try {
            return new CitaPacienteDTO(
                    Long.parseLong(campos.get(desde)),
                    campos.get(desde + 1),
                    LocalDateTime.parse(campos.get(desde + 2)),
                    campos.get(desde + 3),
                    campos.get(desde + 4),
                    EstadoCitaPaciente.valueOf(campos.get(desde + 5)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Cita de paciente no válida", e);
        }
    }

    /**
     * Lee una lista de citas de una respuesta {@code OK;<n>;<cita1>;...} (campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no coincide con {@code n}
     */
    public static List<CitaPacienteDTO> citasDesdeCampos(List<String> campos) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de citas");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de citas no válido", e);
        }
        if (n < 0 || campos.size() != 1 + n * CAMPOS_CITA) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " citas");
        }
        List<CitaPacienteDTO> citas = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            citas.add(citaDesdeCampos(campos, 1 + i * CAMPOS_CITA));
        }
        return citas;
    }

    // ---- Peticiones ----

    public static String peticionListar(String dni) {
        return Protocolo.componer(LISTAR_MIS_CITAS, texto(dni));
    }

    public static String peticionConfirmar(ConfirmarCitaRequestDTO req) {
        return Protocolo.componer(CONFIRMAR_CITA, String.valueOf(req.idCita()), req.dniPaciente());
    }

    public static String peticionSolicitarCambio(SolicitudCambioRequestDTO req) {
        return Protocolo.componer(SOLICITAR_CAMBIO_CITA, String.valueOf(req.idCita()), req.dniPaciente(),
                texto(req.nuevaFechaHora()), req.motivoCambio());
    }

    public static String peticionCancelar(CancelarCitaRequestDTO req) {
        return Protocolo.componer(CANCELAR_CITA_PACIENTE, String.valueOf(req.idCita()), req.dniPaciente());
    }

    // ---- Respuestas ----

    public static String respuestaCitas(List<CitaPacienteDTO> citas) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(citas.size()));
        citas.forEach(c -> campos.addAll(camposCita(c)));
        return Protocolo.componer(campos);
    }

    public static String respuestaOk(CitaPacienteDTO cita) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposCita(cita));
        return Protocolo.componer(campos);
    }

    public static String respuestaError(CodigoError codigo, String detalle) {
        return detalle == null || detalle.isEmpty()
                ? Protocolo.componer(Protocolo.ERROR, codigo.name())
                : Protocolo.componer(Protocolo.ERROR, codigo.name(), detalle);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
