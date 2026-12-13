package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.ServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.ServicioOpinionEnMemoria;
import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU04 (DEC-052), casos CP-CU04-45 a CP-CU04-54: la clase de control del
 * cliente con el servicio en memoria (envuelto para anotar las llamadas) y con servicios que fallan.
 */
class GestorOpinionClientePruebasCU04Test {

    private static final String DNI = ServicioOpinionEnMemoria.PACIENTE_EJEMPLO;
    private static final String DESCRIPCION = "La sala de espera estaba muy fría";
    private static final PruebaValorable PRUEBA_1 = new PruebaValorable(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), false);
    private static final PruebaValorable PRUEBA_2 = new PruebaValorable(2, "Ecografía abdominal",
            LocalDateTime.of(2026, 11, 15, 10, 30), false);
    private static final PruebaValorable PRUEBA_3 = new PruebaValorable(3, "TAC craneal",
            LocalDateTime.of(2026, 11, 20, 8, 0), true);

    /** Lo que llega al servicio en cada llamada. */
    private final List<String> llamadas = new ArrayList<>();
    private GestorOpinionCliente gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorOpinionCliente(anotador(ServicioOpinionEnMemoria.conDatosDeEjemplo()));
    }

    /** Envuelve un servicio y anota qué recibe, para saber si se le ha llamado y con qué DNI. */
    private ServicioOpinion anotador(ServicioOpinion real) {
        return new ServicioOpinion() {
            @Override
            public List<PruebaValorable> pruebasValorables(String dni) {
                llamadas.add("listar " + dni);
                return real.pruebasValorables(dni);
            }

            @Override
            public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia c, Long p, String d) {
                llamadas.add("incidencia " + dni + " " + p + " " + d);
                return real.registrarIncidencia(dni, c, p, d);
            }

            @Override
            public EncuestaSatisfaccion registrarEncuesta(String dni, long p, int t, int e, int i, String c) {
                llamadas.add("encuesta " + dni + " " + p);
                return real.registrarEncuesta(dni, p, t, e, i, c);
            }
        };
    }

    /** Servicio que siempre responde con el error indicado. */
    private GestorOpinionCliente gestorQueFalla(CodigoError codigo) {
        return new GestorOpinionCliente(new ServicioOpinion() {
            @Override
            public List<PruebaValorable> pruebasValorables(String dni) {
                throw new ExcepcionServicioOpinion(codigo);
            }

            @Override
            public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia c, Long p, String d) {
                throw new ExcepcionServicioOpinion(codigo);
            }

            @Override
            public EncuestaSatisfaccion registrarEncuesta(String dni, long p, int t, int e, int i, String c) {
                throw new ExcepcionServicioOpinion(codigo);
            }
        });
    }

    private static void assertErrorDeCampo(ResultadoOpinion<?> r, String campo, CodigoError codigo) {
        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertEquals(campo, r.campoConError());
        assertEquals(MensajesOpinion.mensaje(codigo, campo), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU04-45: DNI en minúsculas → al servicio le llega normalizado y no hay mensaje")
    void cp45PruebasDniMinusculas() {
        ResultadoOpinion<List<PruebaValorable>> r = gestor.pruebasValorables("12345678z");

        assertTrue(r.exito());
        assertEquals("", r.mensaje());
        assertEquals(List.of(3L, 2L, 1L), r.valor().stream().map(PruebaValorable::idPrueba).toList());
        assertEquals(List.of("listar 12345678Z"), llamadas);
    }

    @Test
    @DisplayName("CP-CU04-46: paciente sin pruebas → éxito con lista vacía y aviso SIN_PRUEBAS (FA-07)")
    void cp46PacienteSinPruebas() {
        ResultadoOpinion<List<PruebaValorable>> r =
                gestor.pruebasValorables(ServicioOpinionEnMemoria.PACIENTE_SIN_PRUEBAS);

        assertTrue(r.exito());
        assertTrue(r.valor().isEmpty());
        assertEquals(MensajesOpinion.SIN_PRUEBAS, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU04-47: DNI vacío o mal escrito → error en «dni» sin llamar al servidor")
    void cp47DniIncorrectoSinLlamar() {
        assertErrorDeCampo(gestor.pruebasValorables(""), ProtocoloOpinion.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO);
        assertErrorDeCampo(gestor.pruebasValorables("12345678A"), ProtocoloOpinion.CAMPO_DNI,
                CodigoError.CAMPO_NO_VALIDO);
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU04-48: incidencia sin categoría, en blanco o de 501 → error del campo sin llamar")
    void cp48IncidenciaValidacionLocal() {
        assertErrorDeCampo(gestor.registrarIncidencia(DNI, null, null, DESCRIPCION),
                ProtocoloOpinion.CAMPO_CATEGORIA, CodigoError.CAMPO_OBLIGATORIO);
        assertErrorDeCampo(gestor.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "   "),
                ProtocoloOpinion.CAMPO_DESCRIPCION, CodigoError.CAMPO_OBLIGATORIO);
        assertErrorDeCampo(gestor.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "d".repeat(501)),
                ProtocoloOpinion.CAMPO_DESCRIPCION, CodigoError.CAMPO_NO_VALIDO);
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU04-49: incidencia correcta con y sin prueba → confirmación y texto recortado")
    void cp49IncidenciaCorrecta() {
        ResultadoOpinion<IncidenciaPaciente> conPrueba =
                gestor.registrarIncidencia(DNI, CategoriaIncidencia.ESPERA, PRUEBA_2, "  " + DESCRIPCION + "  ");
        ResultadoOpinion<IncidenciaPaciente> sinPrueba =
                gestor.registrarIncidencia(DNI, CategoriaIncidencia.ATENCION, null, DESCRIPCION);

        assertTrue(conPrueba.exito());
        assertEquals(MensajesOpinion.INCIDENCIA_REGISTRADA, conPrueba.mensaje());
        assertEquals(2L, conPrueba.valor().idPrueba());
        assertTrue(sinPrueba.exito());
        assertNull(sinPrueba.valor().idPrueba());
        assertEquals(List.of("incidencia " + DNI + " 2 " + DESCRIPCION, "incidencia " + DNI + " null " + DESCRIPCION),
                llamadas);
    }

    @Test
    @DisplayName("CP-CU04-50: encuesta sin prueba elegida → «Falta el campo obligatorio «Prueba»» sin llamar")
    void cp50EncuestaSinPrueba() {
        ResultadoOpinion<EncuestaSatisfaccion> r = gestor.registrarEncuesta(DNI, null, 3, 3, 3, "");

        assertErrorDeCampo(r, ProtocoloOpinion.CAMPO_ID_PRUEBA, CodigoError.CAMPO_OBLIGATORIO);
        assertEquals("Falta el campo obligatorio «Prueba».", r.mensaje());
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU04-51: valoración sin elegir, 0, 6 o comentario de 501 → error del campo sin llamar")
    void cp51EncuestaValidacionLocal() {
        assertErrorDeCampo(gestor.registrarEncuesta(DNI, PRUEBA_1, null, 3, 3, ""),
                ProtocoloOpinion.CAMPO_TRATO, CodigoError.CAMPO_OBLIGATORIO);
        assertErrorDeCampo(gestor.registrarEncuesta(DNI, PRUEBA_1, 3, 0, 3, ""),
                ProtocoloOpinion.CAMPO_ESPERA, CodigoError.CAMPO_NO_VALIDO);
        assertErrorDeCampo(gestor.registrarEncuesta(DNI, PRUEBA_1, 3, 3, 6, ""),
                ProtocoloOpinion.CAMPO_INSTALACIONES, CodigoError.CAMPO_NO_VALIDO);
        assertErrorDeCampo(gestor.registrarEncuesta(DNI, PRUEBA_1, 3, 3, 3, "c".repeat(501)),
                ProtocoloOpinion.CAMPO_COMENTARIO, CodigoError.CAMPO_NO_VALIDO);
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU04-52: encuesta de una prueba ya valorada → «Ya has enviado la encuesta…»; la correcta se confirma")
    void cp52EncuestaYaValorada() {
        ResultadoOpinion<EncuestaSatisfaccion> repetida = gestor.registrarEncuesta(DNI, PRUEBA_3, 4, 4, 4, "");
        ResultadoOpinion<EncuestaSatisfaccion> correcta = gestor.registrarEncuesta(DNI, PRUEBA_1, 4, 4, 4, null);

        assertFalse(repetida.exito());
        assertNull(repetida.campoConError());
        assertEquals("Ya has enviado la encuesta de esta prueba. Solo se puede valorar una vez.", repetida.mensaje());
        assertTrue(correcta.exito());
        assertEquals(MensajesOpinion.ENCUESTA_REGISTRADA, correcta.mensaje());
        assertEquals("", correcta.valor().comentario());
    }

    @Test
    @DisplayName("CP-CU04-53: errores del servidor (no registrado, de baja, prueba ajena) → su mensaje, sin campo")
    void cp53ErroresDelServidor() {
        assertEquals("No hay ningún paciente registrado con ese DNI/NIE.",
                gestorQueFalla(CodigoError.PACIENTE_NO_ENCONTRADO).pruebasValorables(DNI).mensaje());
        ResultadoOpinion<IncidenciaPaciente> baja =
                gestorQueFalla(CodigoError.PACIENTE_DE_BAJA).registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "x");
        assertEquals("Ese paciente está dado de baja y no puede registrar incidencias ni encuestas.", baja.mensaje());
        assertNull(baja.campoConError());
        ResultadoOpinion<EncuestaSatisfaccion> ajena =
                gestorQueFalla(CodigoError.PRUEBA_NO_ENCONTRADA).registrarEncuesta(DNI, PRUEBA_1, 3, 3, 3, "");
        assertEquals("Esa prueba no está entre tus pruebas realizadas.", ajena.mensaje());
        assertFalse(ajena.exito());
        assertFalse(ajena.sinConexion());
    }

    @Test
    @DisplayName("CP-CU04-54: sin conexión → sinConexion = true en las tres operaciones (FA-08)")
    void cp54SinConexion() {
        GestorOpinionCliente sinRed = gestorQueFalla(CodigoError.SIN_CONEXION);

        for (ResultadoOpinion<?> r : List.of(sinRed.pruebasValorables(DNI),
                sinRed.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, DESCRIPCION),
                sinRed.registrarEncuesta(DNI, PRUEBA_1, 3, 3, 3, ""))) {
            assertFalse(r.exito());
            assertTrue(r.sinConexion());
            assertFalse(r.mensaje().isBlank());
        }
    }
}
