package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Conversión entre lo que ve el administrador en la pantalla de configuración y los valores del protocolo. */
public final class FormatosConfiguracion {

    private static final String[] DIAS = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
    private static final String CERRADO = "Cerrado";

    private FormatosConfiguracion() {
    }

    /** Nombre del día: 1 es lunes y 7 domingo. */
    public static String nombreDia(int dia) {
        return dia >= 1 && dia <= DIAS.length ? DIAS[dia - 1] : "";
    }

    public static String si(boolean valor) {
        return valor ? "Sí" : "No";
    }

    public static String estado(TipoPrueba tipo) {
        return tipo.activo() ? "Activo" : "Inactivo";
    }

    public static String duracion(TipoPrueba tipo) {
        return tipo.duracionMinutos() + " min";
    }

    /** Texto de la acción que se ofrece para un tipo: «Desactivar» si está activo y «Activar» si no. */
    public static String accionEstado(TipoPrueba tipo) {
        return tipo.activo() ? "Desactivar" : "Activar";
    }

    /** Escribe los tramos como {@code 08:00-14:00, 16:00-20:00}; sin tramos devuelve una cadena vacía. */
    public static String tramosATexto(List<TramoHorario> tramos) {
        List<String> partes = new ArrayList<>();
        for (TramoHorario t : tramos) {
            partes.add(ProtocoloConfiguracion.hora(t.apertura()) + "-" + ProtocoloConfiguracion.hora(t.cierre()));
        }
        return String.join(", ", partes);
    }

    /** Los tramos de un día del horario, listos para mostrar o editar. */
    public static List<TramoHorario> tramosDelDia(List<TramoSemanal> horario, int dia) {
        return horario.stream().filter(t -> t.dia() == dia).map(TramoSemanal::tramo).toList();
    }

    /** Horario de un día para la tabla: los tramos o «Cerrado». */
    public static String horarioDelDia(List<TramoSemanal> horario, int dia) {
        List<TramoHorario> tramos = tramosDelDia(horario, dia);
        return tramos.isEmpty() ? CERRADO : tramosATexto(tramos);
    }

    /**
     * Lee los tramos escritos como {@code 08:00-14:00, 16:00-20:00} (separados por comas o punto y coma, con
     * guion o raya). Vacío o «cerrado» es un día sin tramos.
     *
     * @throws IllegalArgumentException si algún tramo no tiene la forma {@code HH:mm-HH:mm}
     */
    public static List<TramoHorario> textoATramos(String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.isEmpty() || CERRADO.equalsIgnoreCase(limpio)) {
            return List.of();
        }
        List<TramoHorario> tramos = new ArrayList<>();
        for (String parte : limpio.split("[,;]", -1)) {
            String[] horas = parte.strip().split("[-–]", -1);
            if (horas.length != 2) {
                throw new IllegalArgumentException("Tramo no válido: «" + parte.strip() + "»");
            }
            try {
                tramos.add(new TramoHorario(ProtocoloConfiguracion.horaDesdeTexto(horas[0].strip()),
                        ProtocoloConfiguracion.horaDesdeTexto(horas[1].strip())));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Hora no válida en «" + parte.strip() + "»", e);
            }
        }
        return tramos;
    }
}
