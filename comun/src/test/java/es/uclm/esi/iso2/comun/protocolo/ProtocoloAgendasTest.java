package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ProtocoloAgendasTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 9);
    private static final Agenda AGENDA = new Agenda(3, 1, DIA, LocalTime.of(8, 0), LocalTime.of(20, 0),
            EstadoAgenda.ABIERTA, "Jornada; normal", List.of(
                    new FranjaAgenda(10, LocalTime.of(8, 0), LocalTime.of(10, 0), EstadoFranja.DISPONIBLE, ""),
                    new FranjaAgenda(11, LocalTime.of(10, 0), LocalTime.of(11, 0), EstadoFranja.BLOQUEADA,
                            "Mantenimiento; revisión")));

    @Test
    void unaAgendaSonOchoCamposFijosMasCincoPorFranja() {
        List<String> campos = ProtocoloAgendas.camposAgenda(AGENDA);
        assertEquals(8 + 2 * 5, campos.size());
        assertEquals(List.of("3", "1", "2026-12-09", "08:00", "20:00", "ABIERTA", "Jornada; normal", "2",
                "10", "08:00", "10:00", "DISPONIBLE", "",
                "11", "10:00", "11:00", "BLOQUEADA", "Mantenimiento; revisión"), campos);
    }

    @Test
    void respuestaOkConAgendaSeLeeIgual() {
        Respuesta r = Respuesta.leer(ProtocoloAgendas.respuestaOk(AGENDA));
        assertTrue(r.correcta());
        assertEquals(AGENDA, ProtocoloAgendas.agendaDesdeCampos(r.datos(), 0));
    }

    @Test
    void listaDeAgendasIdaYVuelta() {
        Agenda otra = new Agenda(4, 2, DIA.plusDays(1), LocalTime.of(9, 0), LocalTime.of(14, 0),
                EstadoAgenda.CERRADA, "", List.of());
        List<String> datos = Respuesta.leer(ProtocoloAgendas.respuestaAgendas(List.of(AGENDA, otra))).datos();
        assertEquals("2", datos.get(0));
        assertEquals(List.of(AGENDA, otra), ProtocoloAgendas.agendasDesdeCampos(datos));
        assertEquals(List.of(), ProtocoloAgendas.agendasDesdeCampos(List.of("0")));
    }

    @Test
    void agendaMalFormada() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAgendas.agendaDesdeCampos(List.of("1"), 0));

        List<String> pocasFranjas = new ArrayList<>(ProtocoloAgendas.camposAgenda(AGENDA));
        pocasFranjas.set(7, "1");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAgendas.agendaDesdeCampos(pocasFranjas, 0));

        List<String> franjasNegativas = new ArrayList<>(ProtocoloAgendas.camposAgenda(AGENDA));
        franjasNegativas.set(7, "-1");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAgendas.agendaDesdeCampos(franjasNegativas, 0));

        List<String> estadoInvalido = new ArrayList<>(ProtocoloAgendas.camposAgenda(AGENDA));
        estadoInvalido.set(5, "INVENTADO");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAgendas.agendaDesdeCampos(estadoInvalido, 0));

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloAgendas.agendaDesdeCampos(ProtocoloAgendas.camposAgenda(AGENDA), 1));
    }

    @Test
    void listasMalFormadas() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAgendas.agendasDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAgendas.agendasDesdeCampos(List.of("uno")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAgendas.agendasDesdeCampos(List.of("-1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloAgendas.agendasDesdeCampos(List.of("0", "extra")));
    }

    @Test
    void textosDeFechaYHora() {
        assertEquals("2026-12-09", ProtocoloAgendas.texto(DIA));
        assertEquals("08:05", ProtocoloAgendas.texto(LocalTime.of(8, 5)));
        assertEquals("", ProtocoloAgendas.texto((LocalDate) null));
        assertEquals("", ProtocoloAgendas.texto((LocalTime) null));
    }

    @Test
    void peticiones() {
        assertEquals("CREAR_AGENDA;1;2026-12-09;08:00;20:00;Hola\\; mundo",
                ProtocoloAgendas.peticionCrear(new DatosAgenda(1, DIA, LocalTime.of(8, 0), LocalTime.of(20, 0),
                        "Hola; mundo")));
        assertEquals("CREAR_AGENDA;;;;;",
                ProtocoloAgendas.peticionCrear(new DatosAgenda(null, null, null, null, null)));
        assertEquals("BUSCAR_AGENDA;1;2026-12-09", ProtocoloAgendas.peticionBuscar(1, DIA));
        assertEquals("BUSCAR_AGENDA;;", ProtocoloAgendas.peticionBuscar(null, null));
        assertEquals("BUSCAR_AGENDAS;1;2026-12-01;2026-12-31",
                ProtocoloAgendas.peticionBuscarRango(1, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
        assertEquals("CERRAR_AGENDA;7", ProtocoloAgendas.peticionCerrar(7));
        assertEquals("ELIMINAR_AGENDA;7", ProtocoloAgendas.peticionEliminar(7));
        assertEquals("ANADIR_FRANJA;3;08:00;10:00;DISPONIBLE;",
                ProtocoloAgendas.peticionAnadirFranja(3, new DatosFranja(LocalTime.of(8, 0), LocalTime.of(10, 0),
                        EstadoFranja.DISPONIBLE, null)));
        assertEquals("MODIFICAR_FRANJA;3;10;09:00;11:00;BLOQUEADA;Fiesta\\; local",
                ProtocoloAgendas.peticionModificarFranja(3, 10, new DatosFranja(LocalTime.of(9, 0),
                        LocalTime.of(11, 0), EstadoFranja.BLOQUEADA, "Fiesta; local")));
        assertEquals("BLOQUEAR_FRANJA;3;10;Fiesta\\; local",
                ProtocoloAgendas.peticionBloquearFranja(3, 10, "Fiesta; local"));
        assertEquals("DESBLOQUEAR_FRANJA;3;10", ProtocoloAgendas.peticionDesbloquearFranja(3, 10));
        assertEquals("CONSULTAR_DISPONIBILIDAD;1;2026-12-01;2026-12-31",
                ProtocoloAgendas.peticionConsultarDisponibilidad(1, LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 31)));
    }

    @Test
    void respuestaOkSinDatos() {
        assertEquals("OK", ProtocoloAgendas.respuestaOk());
    }

    @Test
    void errorConYSinDetalle() {
        assertEquals("ERROR;AGENDA_YA_EXISTE", ProtocoloAgendas.respuestaError(CodigoError.AGENDA_YA_EXISTE, null));
        assertEquals("ERROR;AGENDA_YA_EXISTE", ProtocoloAgendas.respuestaError(CodigoError.AGENDA_YA_EXISTE, ""));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso",
                ProtocoloAgendas.respuestaError(CodigoError.CAMPO_NO_VALIDO, "idRecurso"));
    }
}
