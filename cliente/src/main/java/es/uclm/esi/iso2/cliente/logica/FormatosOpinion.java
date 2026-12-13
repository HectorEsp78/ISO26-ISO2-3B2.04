package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/** Conversión entre lo que ve el paciente en la pantalla de incidencias y encuestas y los valores del protocolo. */
public final class FormatosOpinion {

    public static final DateTimeFormatter FECHA_HORA_PANTALLA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private FormatosOpinion() {
    }

    public static String aPantalla(LocalDateTime fechaHora) {
        return fechaHora == null ? "—" : fechaHora.format(FECHA_HORA_PANTALLA);
    }

    /** Texto de la columna «Encuesta». */
    public static String estadoEncuesta(PruebaValorable prueba) {
        return prueba.valorada() ? "Enviada" : "Pendiente";
    }

    /** Nombre de la categoría para mostrarlo en la lista. */
    public static String categoria(CategoriaIncidencia categoria) {
        if (categoria == null) {
            return "";
        }
        return switch (categoria) {
            case ATENCION -> "Atención recibida";
            case ESPERA -> "Tiempo de espera";
            case INSTALACIONES -> "Instalaciones";
            case ADMINISTRATIVA -> "Gestiones administrativas";
            case OTRA -> "Otra";
        };
    }

    /** Texto con el que se elige una prueba en las listas: «#2 · Ecografía abdominal · 15/11/2026 10:30». */
    public static String prueba(PruebaValorable prueba) {
        return "#" + prueba.idPrueba() + " · " + prueba.tipoPrueba() + " · " + aPantalla(prueba.fechaHoraRealizacion());
    }
}
