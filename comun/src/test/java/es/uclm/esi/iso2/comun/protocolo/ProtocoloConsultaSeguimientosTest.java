package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.CitaProximaRevision;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProtocoloConsultaSeguimientosTest {

    private static final PrescripcionSeguimiento PRESCRIPCION = new PrescripcionSeguimiento(
            1L, "12345678Z", "medico1", 1, "Indicación", "Justificación", Prioridad.PREFERENTE, 6,
            UnidadPeriodicidad.MESES, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 7, 1), null, 4, 2,
            LocalDateTime.of(2026, 1, 1, 10, 0), EstadoSeguimiento.ACTIVO, null, null);
    private static final Cita CITA = new Cita(5L, "12345678Z", 1, 2,
            LocalDateTime.of(2026, 7, 1, 9, 0), 30, EstadoCita.PROGRAMADA, "");
    private static final CicloSeguimiento CICLO = new CicloSeguimiento(1L, 2, LocalDate.of(2026, 7, 1),
            10L, LocalDateTime.of(2026, 1, 1, 10, 0));
    private static final RevisionSeguimiento REVISION = new RevisionSeguimiento(CICLO,
            EstadoSolicitud.CITADA, CITA, "Sala 1");
    private static final SeguimientoPaciente SEGUIMIENTO = new SeguimientoPaciente(PRESCRIPCION,
            "TAC craneal", LocalDate.of(2026, 7, 1), LocalDate.of(2026, 6, 15),
            EstadoRevisionSeguimiento.CON_CITA,
            new CitaProximaRevision(5L, LocalDateTime.of(2026, 7, 1, 9, 0), 2, "Sala 1"));

    @Test
    @DisplayName("CP-CU05-31: ida y vuelta del listado con 0, 1 y 2 seguimientos")
    void listadoIdaYVuelta() {
        for (List<SeguimientoPaciente> original : List.of(List.<SeguimientoPaciente>of(),
                List.of(SEGUIMIENTO), List.of(SEGUIMIENTO, SEGUIMIENTO))) {
            List<String> campos = Protocolo.descomponer(
                    ProtocoloConsultaSeguimientos.respuestaListado(original));
            assertEquals(Protocolo.OK, campos.get(0));
            List<SeguimientoPaciente> leidos = ProtocoloConsultaSeguimientos
                    .seguimientosDesdeCampos(campos.subList(1, campos.size()));
            assertEquals(original.size(), leidos.size());
        }
        List<String> campos = Protocolo.descomponer(
                ProtocoloConsultaSeguimientos.respuestaListado(List.of(SEGUIMIENTO)));
        SeguimientoPaciente s = ProtocoloConsultaSeguimientos
                .seguimientosDesdeCampos(campos.subList(1, campos.size())).get(0);
        assertEquals(1L, s.prescripcion().id());
        assertEquals("TAC craneal", s.tipoPrueba());
        assertEquals(LocalDate.of(2026, 7, 1), s.fechaProximaRevisionMostrada());
        assertEquals(LocalDate.of(2026, 6, 15), s.fechaUltimaRealizacion());
        assertEquals(EstadoRevisionSeguimiento.CON_CITA, s.estadoRevision());
        assertEquals("Sala 1", s.citaProximaRevision().recurso());
        assertEquals(Prioridad.PREFERENTE, s.prescripcion().prioridad());
    }

    @Test
    @DisplayName("CP-CU05-32: ida y vuelta del detalle con 0, 1 y 2 revisiones")
    void detalleIdaYVuelta() {
        for (List<RevisionSeguimiento> revisiones : List.of(List.<RevisionSeguimiento>of(),
                List.of(REVISION), List.of(REVISION, REVISION))) {
            List<String> campos = Protocolo.descomponer(ProtocoloConsultaSeguimientos
                    .respuestaDetalle(new DetalleSeguimientoPaciente(SEGUIMIENTO, revisiones)));
            DetalleSeguimientoPaciente detalle = ProtocoloConsultaSeguimientos
                    .detalleDesdeCampos(campos.subList(1, campos.size()));
            assertEquals(revisiones.size(), detalle.revisiones().size());
        }
        List<String> campos = Protocolo.descomponer(ProtocoloConsultaSeguimientos
                .respuestaDetalle(new DetalleSeguimientoPaciente(SEGUIMIENTO, List.of(REVISION))));
        RevisionSeguimiento r = ProtocoloConsultaSeguimientos
                .detalleDesdeCampos(campos.subList(1, campos.size())).revisiones().get(0);
        assertEquals(2, r.ciclo().numeroCiclo());
        assertEquals(EstadoSolicitud.CITADA, r.estadoSolicitud());
        assertEquals(5L, r.cita().id());
        assertEquals(2, r.cita().idRecurso());
        assertEquals(EstadoCita.PROGRAMADA, r.cita().estado());
        assertEquals("Sala 1", r.recurso());
    }

    @Test
    @DisplayName("CP-CU05-33: campos opcionales vacíos -> se conservan vacíos")
    void camposOpcionalesVacios() {
        PrescripcionSeguimiento sinOpcionales = new PrescripcionSeguimiento(2L, "", "", 1, "", "",
                Prioridad.ORDINARIO, 1, UnidadPeriodicidad.DIAS, LocalDate.of(2026, 1, 1), null, null,
                null, 0, null, EstadoSeguimiento.ACTIVO, null, null);
        SeguimientoPaciente original = new SeguimientoPaciente(sinOpcionales, "", null, null,
                EstadoRevisionSeguimiento.NO_GENERADA, null);
        List<String> campos = Protocolo.descomponer(
                ProtocoloConsultaSeguimientos.respuestaListado(List.of(original)));
        SeguimientoPaciente leido = ProtocoloConsultaSeguimientos
                .seguimientosDesdeCampos(campos.subList(1, campos.size())).get(0);
        assertNull(leido.fechaProximaRevisionMostrada());
        assertNull(leido.fechaUltimaRealizacion());
        assertNull(leido.citaProximaRevision());
        assertEquals(EstadoRevisionSeguimiento.NO_GENERADA, leido.estadoRevision());
    }

    @Test
    @DisplayName("CP-CU05-34: un texto con «;» se conserva")
    void textoConPuntoYComa() {
        PrescripcionSeguimiento conPuntoYComa = new PrescripcionSeguimiento(3L, "", "", 1,
                "Corte; control", "Justificación; con punto y coma", Prioridad.ORDINARIO, 1,
                UnidadPeriodicidad.DIAS, LocalDate.of(2026, 1, 1), null, null, null, 0, null,
                EstadoSeguimiento.ACTIVO, null, null);
        SeguimientoPaciente original = new SeguimientoPaciente(conPuntoYComa, "", null, null,
                EstadoRevisionSeguimiento.NO_GENERADA, null);
        List<String> campos = Protocolo.descomponer(
                ProtocoloConsultaSeguimientos.respuestaListado(List.of(original)));
        SeguimientoPaciente leido = ProtocoloConsultaSeguimientos
                .seguimientosDesdeCampos(campos.subList(1, campos.size())).get(0);
        assertEquals("Corte; control", leido.prescripcion().indicacionClinica());
        assertEquals("Justificación; con punto y coma", leido.prescripcion().justificacion());
    }

    @Test
    @DisplayName("CP-CU05-35/36: número de campos incorrecto o valor mal escrito -> IllegalArgumentException")
    void respuestasMalFormadas() {
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloConsultaSeguimientos.seguimientosDesdeCampos(List.of("1")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloConsultaSeguimientos.seguimientoDesdeCampos(List.of("1", "2")));

        List<String> campos = new ArrayList<>(ProtocoloConsultaSeguimientos
                .camposSeguimiento(SEGUIMIENTO));
        campos.set(10, "NO_EXISTE");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloConsultaSeguimientos.seguimientoDesdeCampos(campos));

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloConsultaSeguimientos.detalleDesdeCampos(List.of("1", "2")));
        assertTrue(Protocolo.componer(ProtocoloConsultaSeguimientos.respuestaListado(List.of()))
                .startsWith(Protocolo.OK));
    }
}
