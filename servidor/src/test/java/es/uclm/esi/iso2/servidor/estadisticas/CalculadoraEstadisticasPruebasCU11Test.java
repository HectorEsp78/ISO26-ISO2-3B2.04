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

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link CalculadoraEstadisticas}, sin base de
 * datos: orden de las líneas, grupos de espera que no se mezclan (RN-03), esperas nunca negativas y
 * uso de recursos (RN-04). Complementan a {@code CalculadoraEstadisticasTest} (CP-CU11-22 a 30).
 */
class CalculadoraEstadisticasPruebasCU11Test {

    private static final TipoPrueba TAC = new TipoPrueba(1, "TAC de abdomen", 30);
    private static final TipoPrueba ECO = new TipoPrueba(2, "Ecografía abdominal", 15);
    private static final TipoPrueba RM = new TipoPrueba(3, "Resonancia", 45);
    private static final Recurso SALA_TAC = new Recurso(1, "TAC 1");
    private static final Recurso ECOGRAFO = new Recurso(2, "Ecógrafo 1");
    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final DatosEspera NINGUNA = new DatosEspera(0, 0, 0);

    private static DatoSolicitudMedico dato(int tipo, Prioridad prioridad, EstadoSolicitud estado, LocalDate solicitud,
                                            LocalDate cita, Integer recurso, int minutos, LocalDate realizacion) {
        return new DatoSolicitudMedico(tipo, prioridad, estado, solicitud, cita, recurso, minutos, realizacion);
    }

    /** Solicitud de TAC urgente del 01/12/2026 sin cita, en el estado indicado. */
    private static DatoSolicitudMedico sinCita(EstadoSolicitud estado) {
        return dato(1, Prioridad.URGENTE, estado, DIA, null, null, 0, null);
    }

    @Test
    @DisplayName("CP-CU11-95: una línea por tipo con solicitudes, en el orden de los tipos recibidos")
    void cp95OrdenDeLosTiposYTiposSinSolicitudes() {
        List<TipoPrueba> tipos = List.of(ECO, TAC, RM);
        List<DatoSolicitudMedico> datos = List.of(sinCita(EstadoSolicitud.PENDIENTE_DE_CITAR),
                dato(2, Prioridad.ORDINARIO, EstadoSolicitud.CITADA, DIA, DIA.plusDays(2), 2, 15, null));

        List<LineaSolicitudesMedico> lineas = CalculadoraEstadisticas.solicitudes(tipos, datos);

        assertEquals(List.of(new LineaSolicitudesMedico(2, "Ecografía abdominal", 0, 1, 0, 0),
                new LineaSolicitudesMedico(1, "TAC de abdomen", 1, 0, 0, 0)), lineas);
    }

    @Test
    @DisplayName("CP-CU11-96: las prioridades salen de más a menos urgente y las que no tienen solicitudes no salen")
    void cp96OrdenDeLasPrioridades() {
        List<DatoSolicitudMedico> datos = List.of(
                dato(1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR, DIA, null, null, 0, null),
                dato(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR, DIA, null, null, 0, null),
                dato(1, Prioridad.PREFERENTE, EstadoSolicitud.PENDIENTE_DE_CITAR, DIA, null, null, 0, null),
                dato(2, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR, DIA, null, null, 0, null));

        List<LineaEsperasMedico> lineas = CalculadoraEstadisticas.esperas(List.of(TAC, ECO), datos, HOY);

        assertEquals(List.of(Prioridad.URGENTE, Prioridad.PREFERENTE, Prioridad.ORDINARIO, Prioridad.ORDINARIO),
                lineas.stream().map(LineaEsperasMedico::prioridad).toList());
        assertEquals(List.of(1, 1, 1, 2), lineas.stream().map(LineaEsperasMedico::idTipoPrueba).toList());
    }

    @Test
    @DisplayName("CP-CU11-97: los tres grupos de espera no se mezclan (RN-03): realizada, pendiente, citada y cancelada")
    void cp97LosGruposDeEsperaNoSeMezclan() {
        List<DatoSolicitudMedico> datos = List.of(
                // Realizada: cuenta en «hasta la cita» (3 días) y en «hasta la prueba» (5 días), no en «sin cita»
                dato(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA, DIA, DIA.plusDays(3), 1, 30, DIA.plusDays(5)),
                // Pendiente sin cita: solo «sin cita», hasta hoy (13 días)
                sinCita(EstadoSolicitud.PENDIENTE_DE_CITAR),
                // Citada: solo «hasta la cita» (2 días)
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA.plusDays(2), 1, 30, null),
                // Cancelada sin cita: en ningún grupo
                sinCita(EstadoSolicitud.CANCELADA));

        List<LineaEsperasMedico> lineas = CalculadoraEstadisticas.esperas(List.of(TAC), datos, HOY);

        assertEquals(1, lineas.size());
        LineaEsperasMedico linea = lineas.get(0);
        assertEquals(new DatosEspera(2, 5, 3), linea.hastaCita());
        assertEquals(new DatosEspera(1, 5, 5), linea.hastaRealizacion());
        assertEquals(new DatosEspera(1, 13, 13), linea.sinCitar());
    }

    @Test
    @DisplayName("CP-CU11-98: pendiente cuya cita se canceló (sin día de cita) → cuenta «sin cita» y no usa ningún recurso")
    void cp98PendienteConCitaCanceladaVaASinCita() {
        List<DatoSolicitudMedico> datos = List.of(sinCita(EstadoSolicitud.PENDIENTE_DE_CITAR));

        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(List.of(TAC), datos, HOY).get(0);

        assertEquals(NINGUNA, linea.hastaCita());
        assertEquals(new DatosEspera(1, 13, 13), linea.sinCitar());
        assertTrue(CalculadoraEstadisticas.recursos(List.of(SALA_TAC, ECOGRAFO), datos).isEmpty());
    }

    @Test
    @DisplayName("CP-CU11-99: pendientes solicitadas hoy o en una fecha posterior a hoy → 0 días, nunca negativo")
    void cp99EsperaNuncaNegativaEnLasPendientes() {
        List<DatoSolicitudMedico> datos = List.of(
                dato(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR, HOY, null, null, 0, null),
                dato(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR, HOY.plusDays(6), null, null, 0, null));

        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(List.of(TAC), datos, HOY).get(0);

        assertEquals(new DatosEspera(2, 0, 0), linea.sinCitar());
    }

    @Test
    @DisplayName("CP-CU11-100: tres citas a 0, 1 y 5 días → número 3, total 6 y máxima 5")
    void cp100MediaYMaximaDeVariasCitas() {
        List<DatoSolicitudMedico> datos = List.of(
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA, 1, 30, null),
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA.plusDays(1), 1, 30, null),
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA.plusDays(5), 1, 30, null));

        LineaEsperasMedico linea = CalculadoraEstadisticas.esperas(List.of(TAC), datos, HOY).get(0);

        assertEquals(new DatosEspera(3, 6, 5), linea.hastaCita());
        assertEquals(2.0, linea.hastaCita().media().getAsDouble(), 1e-9);
    }

    @Test
    @DisplayName("CP-CU11-101: recursos: suma citas y minutos; ignora el recurso que no está en la lista y el que no tiene citas")
    void cp101UsoDeRecursos() {
        List<DatoSolicitudMedico> datos = List.of(
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA.plusDays(1), 1, 30, null),
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA.plusDays(2), 1, 45, null),
                dato(1, Prioridad.URGENTE, EstadoSolicitud.CITADA, DIA, DIA.plusDays(3), 9, 20, null),
                sinCita(EstadoSolicitud.PENDIENTE_DE_CITAR));

        List<LineaUsoRecurso> lineas = CalculadoraEstadisticas.recursos(List.of(SALA_TAC, ECOGRAFO), datos);

        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 2, 75)), lineas);
    }

    @Test
    @DisplayName("CP-CU11-102: sin solicitudes → las tres estadísticas salen vacías")
    void cp102SinDatos() {
        assertTrue(CalculadoraEstadisticas.solicitudes(List.of(TAC, ECO), List.of()).isEmpty());
        assertTrue(CalculadoraEstadisticas.esperas(List.of(TAC, ECO), List.of(), HOY).isEmpty());
        assertTrue(CalculadoraEstadisticas.recursos(List.of(SALA_TAC, ECOGRAFO), List.of()).isEmpty());
    }
}
