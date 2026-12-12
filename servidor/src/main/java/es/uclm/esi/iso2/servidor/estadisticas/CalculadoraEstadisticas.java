package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Cálculo de las estadísticas del médico de CU11 a partir de sus solicitudes (DEC-129). No accede
 * a la base de datos, así que se prueba con listas.
 */
public final class CalculadoraEstadisticas {

    private CalculadoraEstadisticas() {
    }

    /**
     * Una línea por tipo de prueba con solicitudes, en el orden de {@code tipos}, con las
     * solicitudes contadas por estado (RN-02 y RN-05).
     */
    public static List<LineaSolicitudesMedico> solicitudes(List<TipoPrueba> tipos, List<DatoSolicitudMedico> datos) {
        List<LineaSolicitudesMedico> lineas = new ArrayList<>();
        for (TipoPrueba tipo : tipos) {
            List<DatoSolicitudMedico> grupo = datos.stream().filter(d -> d.idTipoPrueba() == tipo.id()).toList();
            if (!grupo.isEmpty()) {
                lineas.add(new LineaSolicitudesMedico(tipo.id(), tipo.nombre(),
                        contar(grupo, EstadoSolicitud.PENDIENTE_DE_CITAR), contar(grupo, EstadoSolicitud.CITADA),
                        contar(grupo, EstadoSolicitud.REALIZADA), contar(grupo, EstadoSolicitud.CANCELADA)));
            }
        }
        return lineas;
    }

    /**
     * Una línea por tipo de prueba y prioridad con solicitudes, en el orden de {@code tipos} y de
     * más a menos prioridad (RN-03).
     *
     * @param hoy día hasta el que esperan las solicitudes que siguen sin cita
     */
    public static List<LineaEsperasMedico> esperas(List<TipoPrueba> tipos, List<DatoSolicitudMedico> datos,
                                                   LocalDate hoy) {
        List<LineaEsperasMedico> lineas = new ArrayList<>();
        for (TipoPrueba tipo : tipos) {
            for (Prioridad prioridad : Prioridad.values()) {
                List<DatoSolicitudMedico> grupo = datos.stream()
                        .filter(d -> d.idTipoPrueba() == tipo.id() && d.prioridad() == prioridad).toList();
                if (!grupo.isEmpty()) {
                    lineas.add(new LineaEsperasMedico(tipo.id(), tipo.nombre(), prioridad,
                            totales(grupo, DatoSolicitudMedico::diaCita),
                            totales(grupo, DatoSolicitudMedico::diaRealizacion),
                            totales(grupo, d -> d.estado() == EstadoSolicitud.PENDIENTE_DE_CITAR ? hoy : null)));
                }
            }
        }
        return lineas;
    }

    /**
     * Una línea por recurso con citas, en el orden de {@code recursos} (RN-04). Las solicitudes
     * sin cita, o con la cita cancelada, no cuentan.
     */
    public static List<LineaUsoRecurso> recursos(List<Recurso> recursos, List<DatoSolicitudMedico> datos) {
        List<LineaUsoRecurso> lineas = new ArrayList<>();
        for (Recurso recurso : recursos) {
            int citas = 0;
            long minutos = 0;
            for (DatoSolicitudMedico d : datos) {
                if (d.idRecurso() != null && d.idRecurso() == recurso.id()) {
                    citas++;
                    minutos += d.minutosCita();
                }
            }
            if (citas > 0) {
                lineas.add(new LineaUsoRecurso(recurso.id(), recurso.nombre(), citas, minutos));
            }
        }
        return lineas;
    }

    private static int contar(List<DatoSolicitudMedico> grupo, EstadoSolicitud estado) {
        return (int) grupo.stream().filter(d -> d.estado() == estado).count();
    }

    /**
     * Totales de espera de las solicitudes del grupo que tienen día final.
     *
     * @param fin día en que termina la espera de cada solicitud, o {@code null} si no entra en el grupo
     */
    private static DatosEspera totales(List<DatoSolicitudMedico> grupo, Function<DatoSolicitudMedico, LocalDate> fin) {
        int numero = 0;
        long total = 0;
        long maximo = 0;
        for (DatoSolicitudMedico d : grupo) {
            LocalDate dia = fin.apply(d);
            if (dia != null) {
                long dias = diasEntre(d.fechaSolicitud(), dia);
                numero++;
                total += dias;
                maximo = Math.max(maximo, dias);
            }
        }
        return new DatosEspera(numero, total, maximo);
    }

    /** Días naturales; nunca negativos, aunque los datos sean incoherentes (RN-03). */
    static long diasEntre(LocalDate inicio, LocalDate fin) {
        return Math.max(0, ChronoUnit.DAYS.between(inicio, fin));
    }
}
