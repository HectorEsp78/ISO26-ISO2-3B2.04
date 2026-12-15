package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Optional;

public final class FormatosAuditoria {

    public static final DateTimeFormatter FECHA_HORA_PANTALLA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    private FormatosAuditoria() {
    }

    public static Optional<LocalDate> fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(texto.strip(), Formatos.FECHA_PANTALLA));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    public static String fecha(LocalDate fecha) {
        return fecha == null ? "" : fecha.format(Formatos.FECHA_PANTALLA);
    }

    public static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? "—" : fechaHora.format(FECHA_HORA_PANTALLA);
    }

    public static String resultado(ResultadoEvento resultado) {
        if (resultado == null) {
            return "—";
        }
        return switch (resultado) {
            case EXITO -> "Éxito";
            case FALLO -> "Fallo";
            case DENEGADO -> "Denegado";
        };
    }

    public static String modulo(String modulo) {
        if (modulo == null || modulo.isBlank()) {
            return "—";
        }
        return switch (modulo) {
            case "CU01" -> "CU01 · Mis citas";
            case "CU02" -> "CU02 · Notificaciones";
            case "CU03" -> "CU03 · Historial";
            case "CU04" -> "CU04 · Incidencias y encuestas";
            case "CU05" -> "CU05 · Seguimientos del paciente";
            case "CU06" -> "CU06 · Solicitudes";
            case "CU07" -> "CU07 · Seguimientos";
            case "CU08" -> "CU08 · Gestión de solicitudes";
            case "CU09" -> "CU09 · Informes";
            case "CU10" -> "CU10 · Pruebas";
            case "CU11" -> "CU11 · Estadísticas";
            case "CU12" -> "CU12 · Pacientes";
            case "CU13" -> "CU13 · Citas";
            case "CU14" -> "CU14 · Agendas";
            case "CU15" -> "CU15 · Listas de espera";
            case "CU16" -> "CU16 · Informes operativos";
            case "CU17" -> "CU17 · Configuración";
            case "CU18" -> "CU18 · Permisos";
            case "CU19" -> "CU19 · Auditoría";
            case "CU20" -> "CU20 · Sistemas externos";
            case "CU21" -> "CU21 · Estadísticas globales";
            case "CU22" -> "CU22 · Operaciones";
            case "CU23" -> "CU23 · Acceso";
            case "CU24" -> "CU24 · Copias de seguridad";
            default -> modulo;
        };
    }

    public static String accesoClinico(boolean accesoClinico) {
        return accesoClinico ? "Sí" : "No";
    }

    public static String textoOGuion(String texto) {
        return texto == null || texto.isBlank() ? "—" : texto;
    }
}
