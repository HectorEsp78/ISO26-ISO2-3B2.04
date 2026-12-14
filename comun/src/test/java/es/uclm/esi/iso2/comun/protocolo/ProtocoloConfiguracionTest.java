package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del protocolo de CU17 (DEC-150): ida y vuelta de cada mensaje y respuestas mal formadas. */
class ProtocoloConfiguracionTest {

    private static final TipoPrueba TAC = new TipoPrueba(4, "TAC; craneal", 30, "Ayuno\\6 h; sin joyas", true, true, false);

    private static List<String> trasOk(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("Peticiones: operación y campos en orden, con ';' escapado")
    void peticiones() {
        assertEquals("LISTAR_TODOS_TIPOS_PRUEBA", ProtocoloConfiguracion.peticionListarTipos());
        assertEquals("OBTENER_HORARIO", ProtocoloConfiguracion.peticionObtenerHorario());
        assertEquals("CREAR_TIPO_PRUEBA;Eco\\; doppler;30;Beber agua;false;true",
                ProtocoloConfiguracion.peticionCrearTipo("Eco; doppler", 30, "Beber agua", false, true));
        assertEquals("CREAR_TIPO_PRUEBA;;5;;false;false",
                ProtocoloConfiguracion.peticionCrearTipo(null, 5, null, false, false));
        assertEquals("MODIFICAR_TIPO_PRUEBA;4;TAC;45;;true;false",
                ProtocoloConfiguracion.peticionModificarTipo(4, "TAC", 45, "", true, false));
        assertEquals("CAMBIAR_ESTADO_TIPO_PRUEBA;4;false", ProtocoloConfiguracion.peticionCambiarEstadoTipo(4, false));
        assertEquals("GUARDAR_HORARIO_DIA;1;2;08:00;14:00;16:00;20:00", ProtocoloConfiguracion.peticionGuardarHorarioDia(1,
                List.of(new TramoHorario(LocalTime.of(8, 0), LocalTime.of(14, 0)),
                        new TramoHorario(LocalTime.of(16, 0), LocalTime.of(20, 0)))));
        assertEquals("GUARDAR_HORARIO_DIA;7;0", ProtocoloConfiguracion.peticionGuardarHorarioDia(7, List.of()));
    }

    @Test
    @DisplayName("Tipos de prueba: respuesta de un tipo y de una lista, con ida y vuelta")
    void tipos() {
        assertEquals(TAC, ProtocoloConfiguracion.tipoDesdeCampos(trasOk(ProtocoloConfiguracion.respuestaTipo(TAC))));
        TipoPrueba sinPreparacion = new TipoPrueba(1, "Rx", 15);
        List<TipoPrueba> lista = List.of(TAC, sinPreparacion);
        assertEquals(lista, ProtocoloConfiguracion.tiposDesdeCampos(trasOk(ProtocoloConfiguracion.respuestaTipos(lista))));
        assertEquals(List.of(), ProtocoloConfiguracion.tiposDesdeCampos(trasOk(ProtocoloConfiguracion.respuestaTipos(List.of()))));
        assertEquals("OK;0", ProtocoloConfiguracion.respuestaTipos(List.of()));
    }

    @Test
    @DisplayName("Horario: respuesta con ida y vuelta, ordenada como llega")
    void horario() {
        List<TramoSemanal> horario = List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 0)),
                new TramoSemanal(1, LocalTime.of(16, 0), LocalTime.of(20, 5)),
                new TramoSemanal(7, LocalTime.of(0, 0), LocalTime.of(23, 55)));
        String linea = ProtocoloConfiguracion.respuestaHorario(horario);
        assertEquals("OK;3;1;08:00;14:00;1;16:00;20:05;7;00:00;23:55", linea);
        assertEquals(horario, ProtocoloConfiguracion.horarioDesdeCampos(trasOk(linea)));
        assertEquals(new TramoHorario(LocalTime.of(16, 0), LocalTime.of(20, 5)), horario.get(1).tramo());
    }

    @Test
    @DisplayName("Horas: se leen y escriben como HH:mm y se rechaza cualquier otra forma")
    void horas() {
        assertEquals(LocalTime.of(9, 5), ProtocoloConfiguracion.horaDesdeTexto("09:05"));
        assertEquals("09:05", ProtocoloConfiguracion.hora(LocalTime.of(9, 5)));
        assertEquals("", ProtocoloConfiguracion.hora(null));
        for (String mala : new String[] {"9:05", "09:5", "24:00", "09:60", "09:05:30", "ab:cd", "", "0905"}) {
            assertThrows(DateTimeParseException.class, () -> ProtocoloConfiguracion.horaDesdeTexto(mala),
                    "Debería rechazarse: «" + mala + "»");
        }
    }

    @Test
    @DisplayName("Respuestas de tipos mal formadas: se rechazan con IllegalArgumentException")
    void tiposMalFormados() {
        List<List<String>> malas = List.of(
                List.of(),
                List.of("x"),
                List.of("-1"),
                List.of("1", "4", "Rx", "30", "", "true", "true"),
                List.of("2", "4", "Rx", "30", "", "true", "true", "false"),
                List.of("1", "4", "Rx", "treinta", "", "true", "true", "true"),
                List.of("1", "x", "Rx", "30", "", "true", "true", "true"),
                List.of("1", "4", "Rx", "30", "", "si", "true", "true"),
                List.of("1", "4", "Rx", "30", "", "true", "TRUE", "true"));
        for (List<String> campos : malas) {
            assertThrows(IllegalArgumentException.class, () -> ProtocoloConfiguracion.tiposDesdeCampos(campos),
                    "Debería rechazarse: " + campos);
        }
        assertThrows(IllegalArgumentException.class, () -> ProtocoloConfiguracion.tipoDesdeCampos(List.of("1", "Rx")));
    }

    @Test
    @DisplayName("Respuestas de horario mal formadas: se rechazan con IllegalArgumentException")
    void horarioMalFormado() {
        List<List<String>> malas = List.of(
                List.of(),
                List.of("x"),
                List.of("-2"),
                List.of("1", "1", "08:00"),
                List.of("1", "1", "08:00", "14:00", "16:00"),
                List.of("1", "x", "08:00", "14:00"),
                List.of("1", "1", "8:00", "14:00"),
                List.of("1", "1", "08:00", "25:00"),
                new ArrayList<>(List.of("2147483647", "1", "08:00", "14:00")));
        for (List<String> campos : malas) {
            assertThrows(IllegalArgumentException.class, () -> ProtocoloConfiguracion.horarioDesdeCampos(campos),
                    "Debería rechazarse: " + campos);
        }
        assertTrue(ProtocoloConfiguracion.horarioDesdeCampos(List.of("0")).isEmpty());
    }
}
