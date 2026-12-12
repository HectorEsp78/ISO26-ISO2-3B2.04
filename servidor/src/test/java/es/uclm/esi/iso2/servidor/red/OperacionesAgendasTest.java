package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.EstadoAgenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;
import es.uclm.esi.iso2.servidor.agendas.AgendaDAO;
import es.uclm.esi.iso2.servidor.agendas.AgendaService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de las operaciones de CU14 a nivel de protocolo: de la línea recibida a la línea de
 * respuesta, con H2 y el momento actual fijado en el miércoles 2026-12-02 a las 10:00.
 */
class OperacionesAgendasTest {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);
    private static int contador;

    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:opagendas" + (++contador) + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        manejador = new ManejadorPeticiones();
        OperacionesAgendas.registrar(manejador, new AgendaService(new AgendaDAO(conexiones), HOY));
    }

    private static Agenda agendaDe(String respuesta) {
        Respuesta r = Respuesta.leer(respuesta);
        assertTrue(r.correcta());
        return ProtocoloAgendas.agendaDesdeCampos(r.datos(), 0);
    }

    private Agenda crear() {
        return agendaDe(manejador.atender("CREAR_AGENDA;2;2026-12-10;08:00;20:00;"));
    }

    @Test
    void crearDevuelveLaAgendaCompleta() {
        Agenda agenda = crear();
        assertEquals(2, agenda.idRecurso());
        assertEquals(LocalDate.of(2026, 12, 10), agenda.fecha());
        assertEquals(EstadoAgenda.ABIERTA, agenda.estado());
        assertEquals("", agenda.observaciones());
        assertEquals(List.of(), agenda.franjas());
    }

    @Test
    void crearConErroresDelServicio() {
        crear();
        assertEquals("ERROR;AGENDA_YA_EXISTE", manejador.atender("CREAR_AGENDA;2;2026-12-10;08:00;20:00;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso",
                manejador.atender("CREAR_AGENDA;99;2026-12-10;08:00;20:00;"));
        assertEquals("ERROR;FECHA_PASADA;fecha",
                manejador.atender("CREAR_AGENDA;2;2026-12-01;08:00;20:00;"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idRecurso", manejador.atender("CREAR_AGENDA;;2026-12-10;08:00;20:00;"));
    }

    @Test
    void camposConFormatoIncorrecto() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso", manejador.atender("CREAR_AGENDA;x;2026-12-10;08:00;20:00;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;fecha", manejador.atender("CREAR_AGENDA;2;10/12/2026;08:00;20:00;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;apertura", manejador.atender("CREAR_AGENDA;2;2026-12-10;ocho;20:00;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;cierre", manejador.atender("CREAR_AGENDA;2;2026-12-10;08:00;veinte;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;estado",
                manejador.atender("ANADIR_FRANJA;1;08:00;10:00;INVENTADO;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("CERRAR_AGENDA;abc"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id", manejador.atender("CERRAR_AGENDA; "));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CREAR_AGENDA;2;2026-12-10;08:00;20:00",
            "BUSCAR_AGENDA;2",
            "BUSCAR_AGENDAS;;",
            "CERRAR_AGENDA",
            "ELIMINAR_AGENDA",
            "ANADIR_FRANJA;1;08:00;10:00;DISPONIBLE",
            "MODIFICAR_FRANJA;1;2;08:00;10:00;DISPONIBLE",
            "BLOQUEAR_FRANJA;1;2",
            "DESBLOQUEAR_FRANJA;1",
            "CONSULTAR_DISPONIBILIDAD;2;2026-12-01"
    })
    void numeroDeCamposIncorrecto(String peticion) {
        assertEquals(Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null), manejador.atender(peticion));
    }

    @Test
    void buscarCerrarYEliminar() {
        Agenda creada = crear();
        long id = creada.id();

        assertEquals(creada, agendaDe(manejador.atender("BUSCAR_AGENDA;2;2026-12-10")));
        List<Agenda> agendas = ProtocoloAgendas.agendasDesdeCampos(Respuesta.leer(
                manejador.atender("BUSCAR_AGENDAS;2;2026-12-10;2026-12-10")).datos());
        assertEquals(List.of(creada), agendas);

        assertEquals(EstadoAgenda.CERRADA, agendaDe(manejador.atender("CERRAR_AGENDA;" + id)).estado());
        assertEquals("ERROR;AGENDA_CERRADA", manejador.atender("CERRAR_AGENDA;" + id));
        assertEquals("OK", manejador.atender("ELIMINAR_AGENDA;" + id));
        assertEquals("ERROR;AGENDA_NO_ENCONTRADA", manejador.atender("BUSCAR_AGENDA;2;2026-12-10"));
    }

    @Test
    void franjas() {
        Agenda creada = crear();
        long id = creada.id();
        Agenda conFranja = agendaDe(manejador.atender("ANADIR_FRANJA;" + id + ";09:00;10:00;DISPONIBLE;"));
        FranjaAgenda franja = conFranja.franjas().get(0);
        assertEquals(EstadoFranja.DISPONIBLE, franja.estado());

        assertEquals("ERROR;CAMPO_OBLIGATORIO;motivo",
                manejador.atender("ANADIR_FRANJA;" + id + ";10:00;11:00;BLOQUEADA;"));
        assertEquals("ERROR;FRANJA_SOLAPADA", manejador.atender("ANADIR_FRANJA;" + id + ";09:30;10:30;DISPONIBLE;"));

        Agenda modificada = agendaDe(manejador.atender("MODIFICAR_FRANJA;" + id + ";" + franja.id()
                + ";09:00;11:00;DISPONIBLE;"));
        assertEquals(franja.id(), modificada.franjas().get(0).id());

        Agenda bloqueada = agendaDe(manejador.atender("BLOQUEAR_FRANJA;" + id + ";" + franja.id() + ";Fiesta"));
        assertEquals(EstadoFranja.BLOQUEADA, bloqueada.franjas().get(0).estado());
        assertEquals("Fiesta", bloqueada.franjas().get(0).motivoBloqueo());

        Agenda liberada = agendaDe(manejador.atender("DESBLOQUEAR_FRANJA;" + id + ";" + franja.id()));
        assertEquals(EstadoFranja.DISPONIBLE, liberada.franjas().get(0).estado());
    }

    @Test
    void consultarDisponibilidad() {
        Agenda creada = crear();
        long id = creada.id();
        manejador.atender("ANADIR_FRANJA;" + id + ";09:00;10:00;DISPONIBLE;");
        manejador.atender("ANADIR_FRANJA;" + id + ";10:00;11:00;BLOQUEADA;Mantenimiento");

        List<Agenda> agendas = ProtocoloAgendas.agendasDesdeCampos(Respuesta.leer(
                manejador.atender("CONSULTAR_DISPONIBILIDAD;2;2026-12-10;2026-12-10")).datos());
        assertEquals(1, agendas.size());
        assertEquals(1, agendas.get(0).franjas().size());
        assertEquals(EstadoFranja.DISPONIBLE, agendas.get(0).franjas().get(0).estado());
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta",
                manejador.atender("CONSULTAR_DISPONIBILIDAD;2;2026-12-11;2026-12-10"));
    }
}
