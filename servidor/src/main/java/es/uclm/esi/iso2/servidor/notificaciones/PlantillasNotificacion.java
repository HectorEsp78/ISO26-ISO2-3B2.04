package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Textos de las notificaciones (DEC-103). El usuario no escribe ninguno: el servidor los genera con
 * plantillas fijas. El aviso de informe no incluye ningún dato clínico (RN-08). Si un texto supera
 * el límite de la notificación, se corta.
 */
public final class PlantillasNotificacion {

    /** Texto del catálogo de CU06 que significa «sin preparación»; no genera aviso (DEC-105). */
    public static final String SIN_PREPARACION = "No requiere preparación";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private PlantillasNotificacion() {
    }

    /** RN-02: aviso de que un informe está disponible, sin datos clínicos (RN-08). */
    public static Notificacion informeDisponible(String dni, long idInforme, LocalDateTime ahora) {
        return Notificacion.nueva(dni, TipoNotificacion.INFORME_DISPONIBLE, idInforme, "Informe disponible",
                recortar("Ya tiene disponible un nuevo informe de su prueba de radiodiagnóstico. "
                        + "Consúltelo en su historial de pruebas.", Notificacion.MAX_MENSAJE), ahora);
    }

    /** RN-04: recordatorio de una cita que empieza en las próximas 24 horas. */
    public static Notificacion recordatorioCita(Cita cita, String nombrePrueba, LocalDateTime ahora) {
        return Notificacion.nueva(cita.dniPaciente(), TipoNotificacion.RECORDATORIO_CITA, cita.id(),
                "Recordatorio de cita",
                recortar("Tiene una cita para «" + nombrePrueba + "» el " + cita.inicio().format(FECHA) + " a las "
                        + cita.inicio().format(HORA) + ".", Notificacion.MAX_MENSAJE), ahora);
    }

    /** RN-05: instrucciones de preparación de una prueba que empieza en las próximas 48 horas. */
    public static Notificacion preparacionPrueba(Cita cita, String nombrePrueba, String preparacion,
            LocalDateTime ahora) {
        return Notificacion.nueva(cita.dniPaciente(), TipoNotificacion.PREPARACION_PRUEBA, cita.id(),
                "Preparación de su prueba",
                recortar("Para su prueba «" + nombrePrueba + "» del " + cita.inicio().format(FECHA) + " a las "
                        + cita.inicio().format(HORA) + ": " + preparacion.strip(), Notificacion.MAX_MENSAJE), ahora);
    }

    /**
     * ¿Hay una preparación que avisar? Sí si el texto, sin espacios, no está vacío y no es «No requiere
     * preparación» (sin distinguir mayúsculas), que es lo que guarda el catálogo de ejemplo (DEC-105).
     */
    public static boolean preparacionNotificable(String preparacion) {
        if (preparacion == null) {
            return false;
        }
        String texto = preparacion.strip();
        return !texto.isEmpty() && !texto.equalsIgnoreCase(SIN_PREPARACION);
    }

    private static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
