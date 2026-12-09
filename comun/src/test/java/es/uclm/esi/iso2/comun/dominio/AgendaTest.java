package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class AgendaTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 9);
    private static final LocalTime OCHO = LocalTime.of(8, 0);
    private static final LocalTime VEINTE = LocalTime.of(20, 0);

    private static FranjaAgenda franja(long id, int horaInicio, int horaFin, EstadoFranja estado, String motivo) {
        return new FranjaAgenda(id, LocalTime.of(horaInicio, 0), LocalTime.of(horaFin, 0), estado, motivo);
    }

    private static Agenda agenda(List<FranjaAgenda> franjas) {
        return new Agenda(1, 2, DIA, OCHO, VEINTE, EstadoAgenda.ABIERTA, "Notas", franjas);
    }

    @Test
    void unaAgendaSinObservacionesNiFranjasUsaValoresVacios() {
        Agenda a = new Agenda(1, 2, DIA, OCHO, VEINTE, EstadoAgenda.ABIERTA, null, null);
        assertEquals("", a.observaciones());
        assertEquals(List.of(), a.franjas());
        assertFalse(a.cerrada());
    }

    @Test
    void lasFranjasSeCopianDeFormaInmutable() {
        List<FranjaAgenda> originales = new ArrayList<>();
        originales.add(franja(1, 9, 10, EstadoFranja.DISPONIBLE, ""));
        Agenda a = agenda(originales);
        originales.clear();
        assertEquals(1, a.franjas().size());
        assertThrows(UnsupportedOperationException.class,
                () -> a.franjas().add(franja(2, 10, 11, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void cerradaSoloConEstadoCerrada() {
        assertTrue(new Agenda(1, 2, DIA, OCHO, VEINTE, EstadoAgenda.CERRADA, "", List.of()).cerrada());
        assertFalse(agenda(List.of()).cerrada());
    }

    @Test
    void franjaQueContieneSoloMiraLasDisponibles() {
        Agenda a = agenda(List.of(
                franja(1, 8, 9, EstadoFranja.BLOQUEADA, "Mantenimiento"),
                franja(2, 9, 11, EstadoFranja.DISPONIBLE, "")));
        assertTrue(a.franjaQueContiene(LocalTime.of(9, 30), LocalTime.of(10, 30)).isPresent());
        assertFalse(a.franjaQueContiene(LocalTime.of(8, 30), LocalTime.of(8, 45)).isPresent());
    }

    @Test
    void franjaQueContieneExigeCaberEnUnaSolaFranja() {
        Agenda a = agenda(List.of(
                franja(1, 9, 10, EstadoFranja.DISPONIBLE, ""),
                franja(2, 10, 11, EstadoFranja.DISPONIBLE, "")));
        assertFalse(a.franjaQueContiene(LocalTime.of(9, 30), LocalTime.of(10, 30)).isPresent());
        assertTrue(a.franjaQueContiene(LocalTime.of(9, 0), LocalTime.of(10, 0)).isPresent());
    }

    @Test
    void conFranjasConservaElRestoDeCampos() {
        Agenda a = agenda(List.of(franja(1, 9, 10, EstadoFranja.DISPONIBLE, "")));
        Agenda b = a.conFranjas(List.of());
        assertEquals(a.id(), b.id());
        assertEquals(a.idRecurso(), b.idRecurso());
        assertEquals(a.fecha(), b.fecha());
        assertEquals(a.apertura(), b.apertura());
        assertEquals(a.cierre(), b.cierre());
        assertEquals(a.estado(), b.estado());
        assertEquals(a.observaciones(), b.observaciones());
        assertEquals(List.of(), b.franjas());
    }

    @Test
    void unaFranjaSinMotivoUsaCadenaVacia() {
        FranjaAgenda f = new FranjaAgenda(1, OCHO, LocalTime.of(9, 0), EstadoFranja.BLOQUEADA, null);
        assertEquals("", f.motivoBloqueo());
    }

    @Test
    void disponibleSoloConEstadoDisponible() {
        assertTrue(franja(1, 9, 10, EstadoFranja.DISPONIBLE, "").disponible());
        assertFalse(franja(1, 9, 10, EstadoFranja.BLOQUEADA, "Motivo").disponible());
    }

    @Test
    void dosFranjasSeSolapanSiCadaUnaEmpiezaAntesDeQueAcabeLaOtra() {
        FranjaAgenda manana = franja(1, 9, 11, EstadoFranja.DISPONIBLE, "");
        assertTrue(manana.solapaCon(franja(2, 10, 12, EstadoFranja.DISPONIBLE, "")));
        assertTrue(manana.solapaCon(franja(2, 8, 10, EstadoFranja.DISPONIBLE, "")));
        assertFalse(manana.solapaCon(franja(2, 11, 12, EstadoFranja.DISPONIBLE, "")));
        assertFalse(manana.solapaCon(franja(2, 8, 9, EstadoFranja.DISPONIBLE, "")));
    }

    @Test
    void conEstadoCambiaEstadoYMotivo() {
        FranjaAgenda f = franja(1, 9, 10, EstadoFranja.DISPONIBLE, "");
        FranjaAgenda bloqueada = f.conEstado(EstadoFranja.BLOQUEADA, "Fiesta local");
        assertEquals(1, bloqueada.id());
        assertEquals(f.inicio(), bloqueada.inicio());
        assertEquals(f.fin(), bloqueada.fin());
        assertEquals(EstadoFranja.BLOQUEADA, bloqueada.estado());
        assertEquals("Fiesta local", bloqueada.motivoBloqueo());
    }
}
