package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;
import es.uclm.esi.iso2.servidor.opiniones.IOpinionService;
import es.uclm.esi.iso2.servidor.opiniones.OpinionException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Operaciones del protocolo de CU04, con un servicio simulado que anota lo que recibe. */
class OperacionesOpinionTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 15, 30);

    private ManejadorPeticiones manejador;
    private final List<String> llamadas = new ArrayList<>();
    private OpinionException error;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesOpinion.registrar(manejador, new IOpinionService() {
            @Override
            public List<PruebaValorable> listarPruebasValorables(String dni) {
                llamadas.add("listar " + dni);
                lanzar();
                return List.of(new PruebaValorable(2, "Ecografía; abdominal", LocalDateTime.of(2026, 11, 15, 10, 30), false),
                        new PruebaValorable(1, "Radiografía", LocalDateTime.of(2026, 10, 1, 9, 0), true));
            }

            @Override
            public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
                    String descripcion) {
                llamadas.add("incidencia " + dni + " " + categoria + " " + idPrueba + " " + descripcion);
                lanzar();
                return new IncidenciaPaciente(7, categoria == null ? CategoriaIncidencia.OTRA : categoria, idPrueba,
                        descripcion, FECHA);
            }

            @Override
            public EncuestaSatisfaccion registrarEncuesta(String dni, long idPrueba, Integer trato, Integer espera,
                    Integer instalaciones, String comentario) {
                llamadas.add("encuesta " + dni + " " + idPrueba + " " + trato + " " + espera + " " + instalaciones
                        + " " + comentario);
                lanzar();
                return new EncuestaSatisfaccion(9, idPrueba, trato == null ? 0 : trato, espera == null ? 0 : espera,
                        instalaciones == null ? 0 : instalaciones, comentario, FECHA);
            }

            private void lanzar() {
                if (error != null) {
                    throw error;
                }
            }
        });
    }

    @Test
    @DisplayName("LISTAR_PRUEBAS_VALORABLES → OK;n y 4 campos por prueba")
    void listar() {
        List<String> campos = Protocolo.descomponer(manejador.atender("LISTAR_PRUEBAS_VALORABLES;12345678Z"));

        assertEquals(List.of("listar 12345678Z"), llamadas);
        assertEquals(Protocolo.OK, campos.get(0));
        assertEquals("2", campos.get(1));
        assertEquals(2 + 2 * ProtocoloOpinion.CAMPOS_PRUEBA, campos.size());
        assertEquals(List.of(2L, 1L), ProtocoloOpinion.pruebasDesdeCampos(campos.subList(1, campos.size())).stream()
                .map(PruebaValorable::idPrueba).toList());
    }

    @Test
    @DisplayName("REGISTRAR_INCIDENCIA con prueba → OK con la incidencia de 5 campos")
    void incidenciaConPrueba() {
        String respuesta = manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;ESPERA;2;Esperé mucho\\; demasiado");

        assertEquals(List.of("incidencia 12345678Z ESPERA 2 Esperé mucho; demasiado"), llamadas);
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(1 + ProtocoloOpinion.CAMPOS_INCIDENCIA, campos.size());
        IncidenciaPaciente i = ProtocoloOpinion.incidenciaDesdeCampos(campos.subList(1, campos.size()));
        assertEquals(7L, i.id());
        assertEquals(2L, i.idPrueba());
        assertEquals("Esperé mucho; demasiado", i.descripcion());
        assertEquals(FECHA, i.fechaHora());
    }

    @Test
    @DisplayName("REGISTRAR_INCIDENCIA sin prueba (campo vacío) → el servicio recibe null")
    void incidenciaSinPrueba() {
        manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;OTRA;;Algo");

        assertEquals(List.of("incidencia 12345678Z OTRA null Algo"), llamadas);
    }

    @Test
    @DisplayName("REGISTRAR_INCIDENCIA con la categoría vacía → llega null al servicio, que responde el error")
    void incidenciaSinCategoria() {
        manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;;;Algo");

        assertEquals(List.of("incidencia 12345678Z null null Algo"), llamadas);
    }

    @Test
    @DisplayName("REGISTRAR_ENCUESTA → OK con la encuesta de 7 campos")
    void encuesta() {
        String respuesta = manejador.atender("REGISTRAR_ENCUESTA;12345678Z; 1 ;5;4;3;Muy bien");

        assertEquals(List.of("encuesta 12345678Z 1 5 4 3 Muy bien"), llamadas);
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(1 + ProtocoloOpinion.CAMPOS_ENCUESTA, campos.size());
        EncuestaSatisfaccion e = ProtocoloOpinion.encuestaDesdeCampos(campos.subList(1, campos.size()));
        assertEquals(9L, e.id());
        assertEquals(1L, e.idPrueba());
        assertEquals(4, e.espera());
        assertEquals("Muy bien", e.comentario());
    }

    @Test
    @DisplayName("REGISTRAR_ENCUESTA con una valoración vacía → llega null al servicio")
    void encuestaValoracionVacia() {
        manejador.atender("REGISTRAR_ENCUESTA;12345678Z;1;;4;3;");

        assertEquals(List.of("encuesta 12345678Z 1 null 4 3 "), llamadas);
    }

    @Test
    @DisplayName("Categoría desconocida → ERROR;CAMPO_NO_VALIDO;categoria, sin llamar al servicio")
    void categoriaDesconocida() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;categoria",
                manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;QUEJA;;Algo"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("idPrueba no numérico o desbordado → CAMPO_NO_VALIDO; vacío en la encuesta → CAMPO_OBLIGATORIO")
    void idPruebaIncorrecto() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba", manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;OTRA;abc;Algo"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba",
                manejador.atender("REGISTRAR_ENCUESTA;12345678Z;99999999999999999999;3;3;3;"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idPrueba", manejador.atender("REGISTRAR_ENCUESTA;12345678Z;;3;3;3;"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Valoración no numérica → ERROR;CAMPO_NO_VALIDO con el nombre del aspecto")
    void valoracionNoNumerica() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;trato", manejador.atender("REGISTRAR_ENCUESTA;12345678Z;1;mucho;3;3;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;espera", manejador.atender("REGISTRAR_ENCUESTA;12345678Z;1;3;4,5;3;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;instalaciones", manejador.atender("REGISTRAR_ENCUESTA;12345678Z;1;3;3;x;"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Número de argumentos incorrecto → ERROR;PETICION_NO_VALIDA")
    void argumentosIncorrectos() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("LISTAR_PRUEBAS_VALORABLES"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;OTRA;Algo"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("REGISTRAR_ENCUESTA;12345678Z;1;3;3;3"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Error del servicio → ERROR;código;campo si lo lleva y ERROR;código si no")
    void errorDelServicio() {
        error = new OpinionException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloOpinion.CAMPO_DESCRIPCION);
        assertEquals("ERROR;CAMPO_OBLIGATORIO;descripcion", manejador.atender("REGISTRAR_INCIDENCIA;12345678Z;OTRA;;"));

        error = new OpinionException(CodigoError.ENCUESTA_YA_EXISTE);
        assertEquals("ERROR;ENCUESTA_YA_EXISTE", manejador.atender("REGISTRAR_ENCUESTA;12345678Z;1;3;3;3;"));

        error = new OpinionException(CodigoError.PACIENTE_DE_BAJA);
        assertEquals("ERROR;PACIENTE_DE_BAJA", manejador.atender("LISTAR_PRUEBAS_VALORABLES;87654321X"));
    }
}
