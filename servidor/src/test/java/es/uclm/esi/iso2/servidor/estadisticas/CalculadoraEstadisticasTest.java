package es.uclm.esi.iso2.servidor.estadisticas;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de los cálculos de CU11 (DEC-129), sin base de datos. */
class CalculadoraEstadisticasTest {

    private static final TipoPrueba TAC = new TipoPrueba(1, "TAC de abdomen", 30);
    private static final TipoPrueba ECO = new TipoPrueba(2, "Ecografía abdominal", 15);
    private static final List<TipoPrueba> TIPOS = List.of(TAC, ECO);
    private static final Recurso SALA_TAC = new Recurso(1, "TAC 1");
    private static final Recurso ECOGRAFO = new Recurso(2, "Ecógrafo 1");
    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    /** Solicitud de TAC urgente del 01/12/2026 sin cita. */
    private static DatoSolicitudMedico pendiente() {
        return new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR, DIA, null, null, 0,
                null);
    }

    private static DatoSolicitudMedico conCita(int tipo, Prioridad prioridad, EstadoSolicitud estado, LocalDate cita,
                                               int recurso, int minutos, LocalDate realizacion) {
        return new DatoSolicitudMedico(tipo, prioridad, estado, DIA, cita, recurso, minutos, realizacion);
    }

    @Test
    @DisplayName("CP-CU11-22: cuenta las solicitudes de cada tipo por estado, en el orden de los tipos y sin tipos vacíos")
    void solicitudesPorEstado() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(2, Prioridad.ORDINARIO, EstadoSolicitud.REALIZADA, DIA, 2, 15, DIA),
                pendiente(),
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA.plusDays(3), 1, 30, null),
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA, DIA.plusDays(3), 1, 30, DIA.plusDays(3)),
                new DatoSolicitudMedico(1, Prioridad.ORDINARIO, EstadoSolicitud.CANCELADA, DIA, null, null, 0, null));
        List<TipoPrueba> tres = List.of(TAC, ECO, new TipoPrueba(3, "Resonancia", 45));

        // Ejecutar
        List<LineaSolicitudesMedico> lineas = CalculadoraEstadisticas.solicitudes(tres, datos);

        // Comprobar
        assertEquals(List.of(new LineaSolicitudesMedico(1, "TAC de abdomen", 1, 1, 1, 1),
                new LineaSolicitudesMedico(2, "Ecografía abdominal", 0, 0, 1, 0)), lineas);
    }

    @Test
    @DisplayName("CP-CU11-23: solicitud del 01/12 con cita el 04/12 → 3 días hasta la cita")
    void esperaHastaLaCita() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA.plusDays(3), 1, 30, null));

        // Ejecutar
        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(TIPOS, datos, HOY).get(0);

        // Comprobar
        assertEquals(new DatosEspera(1, 3, 3), linea.hastaCita());
        assertEquals(new DatosEspera(0, 0, 0), linea.hastaRealizacion());
        assertEquals(new DatosEspera(0, 0, 0), linea.sinCitar());
    }

    @Test
    @DisplayName("CP-CU11-24: dos realizadas a los 2 y 5 días → 2 realizadas, 7 días en total, máxima 5")
    void esperaHastaLaRealizacion() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA, DIA.plusDays(2), 1, 30, DIA.plusDays(2)),
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA, DIA.plusDays(5), 1, 30, DIA.plusDays(5)));

        // Ejecutar
        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(TIPOS, datos, HOY).get(0);

        // Comprobar
        assertEquals(new DatosEspera(2, 7, 5), linea.hastaRealizacion());
        assertEquals(3.5, linea.hastaRealizacion().media().getAsDouble(), 0.001);
    }

    @Test
    @DisplayName("CP-CU11-25: pendiente de citar desde el 01/12 y hoy es 14/12 → 13 días sin cita")
    void esperaSinCitar() {
        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(TIPOS, List.of(pendiente()), HOY).get(0);

        assertEquals(new DatosEspera(1, 13, 13), linea.sinCitar());
        assertEquals(new DatosEspera(0, 0, 0), linea.hastaCita());
    }

    @Test
    @DisplayName("CP-CU11-26: cita el mismo día de la solicitud → 0 días, y cuenta en la media")
    void mismoDia() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, 1, 30, null),
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA.plusDays(4), 1, 30, null));

        // Ejecutar
        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(TIPOS, datos, HOY).get(0);

        // Comprobar
        assertEquals(new DatosEspera(2, 4, 4), linea.hastaCita());
        assertEquals(2.0, linea.hastaCita().media().getAsDouble(), 0.001);
    }

    @Test
    @DisplayName("CP-CU11-27: cita anterior a la solicitud (datos incoherentes) → 0 días, nunca negativo")
    void nuncaNegativo() {
        List<DatoSolicitudMedico> datos = List.of(
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA.minusDays(2), 1, 30, null));

        assertEquals(new DatosEspera(1, 0, 0), CalculadoraEstadisticas.esperas(TIPOS, datos, HOY).get(0).hastaCita());
        assertEquals(0, CalculadoraEstadisticas.diasEntre(DIA, DIA.minusDays(2)));
    }

    @Test
    @DisplayName("CP-CU11-28: cada tipo y prioridad va en su línea, de más a menos prioridad")
    void lineasPorPrioridad() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(2, Prioridad.ORDINARIO, EstadoSolicitud.CITADA, DIA.plusDays(10), 2, 15, null),
                conCita(1, Prioridad.ORDINARIO, EstadoSolicitud.CITADA, DIA.plusDays(8), 1, 30, null),
                pendiente());

        // Ejecutar
        List<LineaEsperasMedico> lineas = CalculadoraEstadisticas.esperas(TIPOS, datos, HOY);

        // Comprobar
        assertEquals(3, lineas.size());
        assertEquals(List.of(Prioridad.URGENTE, Prioridad.ORDINARIO, Prioridad.ORDINARIO),
                lineas.stream().map(LineaEsperasMedico::prioridad).toList());
        assertEquals(List.of(1, 1, 2), lineas.stream().map(LineaEsperasMedico::idTipoPrueba).toList());
    }

    @Test
    @DisplayName("CP-CU11-29: suma citas y minutos por recurso; las solicitudes sin cita no cuentan")
    void usoDeRecursos() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, 1, 30, null),
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA, DIA, 1, 45, DIA),
                pendiente());

        // Ejecutar
        List<LineaUsoRecurso> lineas = CalculadoraEstadisticas.recursos(List.of(SALA_TAC, ECOGRAFO), datos);

        // Comprobar
        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 2, 75)), lineas);
    }

    @Test
    @DisplayName("CP-CU11-30: dos recursos con citas → una línea cada uno, en el orden de los recursos")
    void dosRecursos() {
        // Preparar
        List<DatoSolicitudMedico> datos = List.of(
                conCita(2, Prioridad.ORDINARIO, EstadoSolicitud.CITADA, DIA, 2, 15, null),
                conCita(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, 1, 30, null));

        // Ejecutar
        List<LineaUsoRecurso> lineas = CalculadoraEstadisticas.recursos(List.of(SALA_TAC, ECOGRAFO), datos);

        // Comprobar
        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 1, 30), new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)),
                lineas);
    }
}
