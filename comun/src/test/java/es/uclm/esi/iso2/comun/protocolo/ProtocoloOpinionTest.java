package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del protocolo de CU04 (DEC-140): ida y vuelta de cada mensaje y respuestas mal formadas. */
class ProtocoloOpinionTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 15, 30);
    private static final PruebaValorable PRUEBA = new PruebaValorable(4, "Radiografía; tórax",
            LocalDateTime.of(2026, 11, 20, 8, 0), true);

    private static List<String> trasOk(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("Peticiones: campos en orden, vacíos si no hay y texto con ';' escapado")
    void peticiones() {
        assertEquals("LISTAR_PRUEBAS_VALORABLES;12345678Z", ProtocoloOpinion.peticionListar("12345678Z"));
        assertEquals("LISTAR_PRUEBAS_VALORABLES;", ProtocoloOpinion.peticionListar(null));
        assertEquals("REGISTRAR_INCIDENCIA;12345678Z;ESPERA;4;Dos\\; horas",
                ProtocoloOpinion.peticionIncidencia("12345678Z", CategoriaIncidencia.ESPERA, 4L, "Dos; horas"));
        assertEquals("REGISTRAR_INCIDENCIA;;;;",
                ProtocoloOpinion.peticionIncidencia(null, null, null, null));
        assertEquals("REGISTRAR_ENCUESTA;12345678Z;4;5;4;3;Bien",
                ProtocoloOpinion.peticionEncuesta("12345678Z", 4, 5, 4, 3, "Bien"));
        assertEquals("REGISTRAR_ENCUESTA;;4;1;1;1;", ProtocoloOpinion.peticionEncuesta(null, 4, 1, 1, 1, null));
    }

    @Test
    @DisplayName("Pruebas: ida y vuelta, también con ';' en el tipo de prueba")
    void pruebasIdaYVuelta() {
        PruebaValorable sin = new PruebaValorable(1, "Eco", LocalDateTime.of(2026, 10, 1, 9, 0), false);
        String linea = ProtocoloOpinion.respuestaPruebas(List.of(PRUEBA, sin));
        assertEquals(List.of(PRUEBA, sin), ProtocoloOpinion.pruebasDesdeCampos(trasOk(linea)));
    }

    @Test
    @DisplayName("Sin pruebas: OK;0")
    void pruebasVacias() {
        assertEquals("OK;0", ProtocoloOpinion.respuestaPruebas(List.of()));
        assertEquals(List.of(), ProtocoloOpinion.pruebasDesdeCampos(List.of("0")));
    }

    @Test
    @DisplayName("Pruebas mal formadas: sin número, número no válido, no cuadra o valor no válido")
    void pruebasMalFormadas() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(List.of("-1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(List.of("1", "4", "Eco")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(
                List.of("1", "x", "Eco", "2026-10-01T09:00", "true")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(
                List.of("1", "4", "Eco", "mañana", "true")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(
                List.of("1", "4", "Eco", "2026-10-01T09:00", "TRUE")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.pruebasDesdeCampos(
                List.of("1", "4", "Eco", "2026-10-01T09:00", "quizá")));
    }

    @Test
    @DisplayName("Incidencia: ida y vuelta con y sin prueba, con la hora con segundos")
    void incidenciaIdaYVuelta() {
        IncidenciaPaciente con = new IncidenciaPaciente(7, CategoriaIncidencia.ATENCION, 4L, "Trato; mejorable", FECHA);
        IncidenciaPaciente sin = new IncidenciaPaciente(8, CategoriaIncidencia.OTRA, null, "Otra cosa", FECHA);

        assertEquals(con, ProtocoloOpinion.incidenciaDesdeCampos(trasOk(ProtocoloOpinion.respuestaIncidencia(con))));
        IncidenciaPaciente leida = ProtocoloOpinion.incidenciaDesdeCampos(trasOk(ProtocoloOpinion.respuestaIncidencia(sin)));
        assertEquals(sin, leida);
        assertNull(leida.idPrueba());
        assertEquals("OK;8;OTRA;;Otra cosa;2026-12-01T10:15:30", ProtocoloOpinion.respuestaIncidencia(sin));
    }

    @Test
    @DisplayName("Incidencia mal formada: nº de campos, id, categoría, prueba o fecha no válidos")
    void incidenciaMalFormada() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.incidenciaDesdeCampos(List.of("1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.incidenciaDesdeCampos(
                List.of("x", "OTRA", "", "Algo", "2026-12-01T10:15:30")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.incidenciaDesdeCampos(
                List.of("1", "QUEJA", "", "Algo", "2026-12-01T10:15:30")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.incidenciaDesdeCampos(
                List.of("1", "OTRA", "p", "Algo", "2026-12-01T10:15:30")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.incidenciaDesdeCampos(
                List.of("1", "OTRA", "", "Algo", "ayer")));
    }

    @Test
    @DisplayName("Encuesta: ida y vuelta con y sin comentario")
    void encuestaIdaYVuelta() {
        EncuestaSatisfaccion con = new EncuestaSatisfaccion(9, 4, 5, 4, 3, "Todo; bien", FECHA);
        EncuestaSatisfaccion sin = new EncuestaSatisfaccion(10, 5, 1, 1, 1, "", FECHA);

        assertEquals(con, ProtocoloOpinion.encuestaDesdeCampos(trasOk(ProtocoloOpinion.respuestaEncuesta(con))));
        assertEquals(sin, ProtocoloOpinion.encuestaDesdeCampos(trasOk(ProtocoloOpinion.respuestaEncuesta(sin))));
        assertEquals("OK;10;5;1;1;1;;2026-12-01T10:15:30", ProtocoloOpinion.respuestaEncuesta(sin));
    }

    @Test
    @DisplayName("Encuesta mal formada: nº de campos o algún número o fecha no válidos")
    void encuestaMalFormada() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.encuestaDesdeCampos(new ArrayList<>()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.encuestaDesdeCampos(
                List.of("9", "4", "x", "4", "3", "", "2026-12-01T10:15:30")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOpinion.encuestaDesdeCampos(
                List.of("9", "4", "5", "4", "3", "", "ayer")));
    }

    @Test
    @DisplayName("Los registros sustituyen null por texto vacío")
    void nulosAVacio() {
        assertEquals("", new EncuestaSatisfaccion(1, 1, 1, 1, 1, null, FECHA).comentario());
        assertEquals("", new IncidenciaPaciente(1, CategoriaIncidencia.OTRA, null, null, FECHA).descripcion());
        assertEquals("", new PruebaValorable(1, null, FECHA, false).tipoPrueba());
    }
}
