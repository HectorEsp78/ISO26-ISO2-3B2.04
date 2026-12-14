package es.uclm.esi.iso2.servidor.informesoperativos;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.servidor.citaspaciente.CitaPacienteServiceImpl;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Reglas de cálculo de los informes operativos (DEC-125). No accede a la base de datos: recibe las
 * filas que lee {@link IInformeOperativoDAO}.
 */
public final class CalculadoraInformes {

    private CalculadoraInformes() {
    }

    /** Una línea por cada recurso, en el mismo orden, aunque no tenga agendas ni citas (RN-03 a RN-05). */
    public static List<LineaOcupacion> ocupacion(List<Recurso> recursos, List<DatoFranja> franjas,
                                                 List<DatoCita> citas) {
        List<LineaOcupacion> lineas = new ArrayList<>();
        for (Recurso recurso : recursos) {
            lineas.add(ocupacionDe(recurso,
                    franjas.stream().filter(f -> f.idRecurso() == recurso.id()).toList(),
                    citas.stream().filter(c -> c.idRecurso() == recurso.id()).toList()));
        }
        return lineas;
    }

    private static LineaOcupacion ocupacionDe(Recurso recurso, List<DatoFranja> franjas, List<DatoCita> citas) {
        int agendas = (int) franjas.stream().mapToLong(DatoFranja::idAgenda).distinct().count();
        List<DatoFranja> disponibles = franjas.stream().filter(DatoFranja::disponible).toList();
        long minutosDisponibles = disponibles.stream()
                .mapToLong(f -> Duration.between(f.inicio(), f.fin()).toMinutes()).sum();
        long minutosOcupados = 0;
        int fueraDeAgenda = 0;
        for (DatoCita cita : citas) {
            if (disponibles.stream().anyMatch(f -> cabe(cita, f))) {
                minutosOcupados += Duration.between(cita.inicio(), cita.fin()).toMinutes();
            } else {
                fueraDeAgenda++;
            }
        }
        return new LineaOcupacion(recurso.id(), recurso.nombre(), agendas, minutosDisponibles, minutosOcupados,
                fueraDeAgenda);
    }

    /** RN-04: la cita tiene que caber entera en la franja; puede empezar o terminar a la vez que ella. */
    private static boolean cabe(DatoCita cita, DatoFranja franja) {
        return !cita.inicio().isBefore(franja.inicio()) && !cita.fin().isAfter(franja.fin());
    }

    /**
     * Una línea por cada tipo de prueba y prioridad con entradas, en el orden de {@code tipos} y de
     * más a menos prioridad (RN-08).
     *
     * @param hoy día hasta el que esperan las entradas que siguen en espera
     */
    public static List<LineaEsperas> esperas(List<TipoPrueba> tipos, List<DatoEspera> entradas, LocalDate hoy) {
        List<LineaEsperas> lineas = new ArrayList<>();
        for (TipoPrueba tipo : tipos) {
            for (Prioridad prioridad : Prioridad.values()) {
                List<DatoEspera> grupo = entradas.stream()
                        .filter(e -> e.idTipoPrueba() == tipo.id() && e.prioridad() == prioridad).toList();
                if (!grupo.isEmpty()) {
                    lineas.add(new LineaEsperas(tipo.id(), tipo.nombre(), prioridad,
                            totales(grupo.stream().filter(e -> e.resolucion() != null).toList(), hoy),
                            totales(grupo.stream().filter(e -> e.resolucion() == null).toList(), hoy)));
                }
            }
        }
        return lineas;
    }

    private static DatosEspera totales(List<DatoEspera> entradas, LocalDate hoy) {
        long total = 0;
        long maximo = 0;
        for (DatoEspera entrada : entradas) {
            long dias = diasDeEspera(entrada, hoy);
            total += dias;
            maximo = Math.max(maximo, dias);
        }
        return new DatosEspera(entradas.size(), total, maximo);
    }

    /** Días naturales de espera; nunca negativos, aunque la entrada se cree justo al cambiar el día. */
    private static long diasDeEspera(DatoEspera entrada, LocalDate hoy) {
        LocalDate fin = entrada.resolucion() == null ? hoy : entrada.resolucion();
        return Math.max(0, ChronoUnit.DAYS.between(entrada.entrada(), fin));
    }

    /** Una línea por cada tipo de prueba con citas, en el orden de {@code tipos} (RN-09 y RN-10). */
    public static List<LineaCancelaciones> cancelaciones(List<TipoPrueba> tipos, List<DatoCancelacion> citas) {
        List<LineaCancelaciones> lineas = new ArrayList<>();
        for (TipoPrueba tipo : tipos) {
            int total = 0;
            Map<GrupoMotivo, Integer> porMotivo = new EnumMap<>(GrupoMotivo.class);
            for (DatoCancelacion cita : citas) {
                if (cita.idTipoPrueba() == tipo.id()) {
                    total++;
                    if (cita.cancelada()) {
                        porMotivo.merge(grupo(cita.motivo()), 1, Integer::sum);
                    }
                }
            }
            if (total > 0) {
                lineas.add(new LineaCancelaciones(tipo.id(), tipo.nombre(), total, porMotivo));
            }
        }
        return lineas;
    }

    /**
     * Grupo de un motivo de cancelación, según los textos fijos de CU01, CU08 y CU12 (RN-10).
     *
     * @param motivo texto guardado en la cita; {@code null}, vacío o cualquier otro texto es {@code OTROS}
     */
    public static GrupoMotivo grupo(String motivo) {
        return switch (motivo) {
            case null -> GrupoMotivo.OTROS;
            case CitaPacienteServiceImpl.MOTIVO_CANCELACION_PACIENTE -> GrupoMotivo.PACIENTE;
            case ProtocoloGestionSolicitudes.MOTIVO_CANCELACION -> GrupoMotivo.MEDICO;
            case CancelacionCitas.MOTIVO_BAJA -> GrupoMotivo.BAJA_PACIENTE;
            default -> GrupoMotivo.OTROS;
        };
    }
}
