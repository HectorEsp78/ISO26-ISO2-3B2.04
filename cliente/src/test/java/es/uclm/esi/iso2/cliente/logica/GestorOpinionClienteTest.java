package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.ServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.ServicioOpinionEnMemoria;
import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la clase de control del cliente de CU04. */
class GestorOpinionClienteTest {

    private static final String DNI = ServicioOpinionEnMemoria.PACIENTE_EJEMPLO;
    private static final PruebaValorable PRUEBA_2 = new PruebaValorable(2, "Ecografía abdominal",
            LocalDateTime.of(2026, 11, 15, 10, 30), false);

    private GestorOpinionCliente gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorOpinionCliente(ServicioOpinionEnMemoria.conDatosDeEjemplo());
    }

    /** Servicio que no debe llamarse, para comprobar que la validación del cliente se queda en el cliente. */
    private static GestorOpinionCliente gestorSinServicio(List<String> llamadas) {
        return new GestorOpinionCliente(new ServicioOpinion() {
            @Override
            public List<PruebaValorable> pruebasValorables(String dni) {
                llamadas.add("listar");
                return List.of();
            }

            @Override
            public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia c, Long p, String d) {
                llamadas.add("incidencia");
                throw new ExcepcionServicioOpinion(CodigoError.SIN_CONEXION);
            }

            @Override
            public EncuestaSatisfaccion registrarEncuesta(String dni, long p, int t, int e, int i, String c) {
                llamadas.add("encuesta");
                throw new ExcepcionServicioOpinion(CodigoError.ENCUESTA_YA_EXISTE);
            }
        });
    }

    @Test
    @DisplayName("Pruebas del paciente: lista sin mensaje; sin pruebas, avisa pero deja registrar incidencias")
    void pruebas() {
        ResultadoOpinion<List<PruebaValorable>> r = gestor.pruebasValorables(" 12345678z ");
        assertTrue(r.exito());
        assertEquals(3, r.valor().size());
        assertEquals("", r.mensaje());

        ResultadoOpinion<List<PruebaValorable>> sin = gestor.pruebasValorables("X1234567L");
        assertTrue(sin.exito());
        assertEquals(MensajesOpinion.SIN_PRUEBAS, sin.mensaje());
    }

    @Test
    @DisplayName("Pruebas: DNI incorrecto se avisa sin llamar al servidor; los errores del servidor se traducen")
    void pruebasErrores() {
        List<String> llamadas = new ArrayList<>();
        ResultadoOpinion<List<PruebaValorable>> r = gestorSinServicio(llamadas).pruebasValorables("12345678A");
        assertFalse(r.exito());
        assertEquals("dni", r.campoConError());
        assertEquals(List.of(), llamadas);

        assertEquals(MensajesOpinion.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null),
                gestor.pruebasValorables("11111111H").mensaje());
        assertEquals(MensajesOpinion.mensaje(CodigoError.PACIENTE_DE_BAJA, null),
                gestor.pruebasValorables(ServicioOpinionEnMemoria.PACIENTE_DE_BAJA).mensaje());
    }

    @Test
    @DisplayName("Incidencia correcta, con y sin prueba, con mensaje de confirmación")
    void incidencia() {
        ResultadoOpinion<IncidenciaPaciente> r = gestor.registrarIncidencia(DNI, CategoriaIncidencia.ESPERA, PRUEBA_2,
                "  Mucha espera ");
        assertTrue(r.exito());
        assertEquals(MensajesOpinion.INCIDENCIA_REGISTRADA, r.mensaje());
        assertEquals("Mucha espera", r.valor().descripcion());
        assertEquals(2L, r.valor().idPrueba());
        assertEquals(null, gestor.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "Algo").valor().idPrueba());
    }

    @Test
    @DisplayName("Incidencia: errores de campo sin llamar al servidor, en el orden de la pantalla")
    void incidenciaValidacion() {
        List<String> llamadas = new ArrayList<>();
        GestorOpinionCliente g = gestorSinServicio(llamadas);

        assertEquals("dni", g.registrarIncidencia("", null, null, "").campoConError());
        assertEquals("categoria", g.registrarIncidencia(DNI, null, null, "").campoConError());
        ResultadoOpinion<IncidenciaPaciente> r = g.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "   ");
        assertEquals("descripcion", r.campoConError());
        assertEquals("Falta el campo obligatorio «Descripción».", r.mensaje());
        assertEquals("descripcion",
                g.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "a".repeat(501)).campoConError());
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Incidencia: sin conexión → resultado sinConexion; prueba ajena → mensaje de prueba")
    void incidenciaErroresServidor() {
        ResultadoOpinion<IncidenciaPaciente> r = gestorSinServicio(new ArrayList<>())
                .registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "Algo");
        assertTrue(r.sinConexion());
        assertFalse(r.exito());

        PruebaValorable ajena = new PruebaValorable(99, "X", LocalDateTime.of(2026, 1, 1, 0, 0), false);
        assertEquals(MensajesOpinion.mensaje(CodigoError.PRUEBA_NO_ENCONTRADA, null),
                gestor.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, ajena, "Algo").mensaje());
    }

    @Test
    @DisplayName("Encuesta correcta con confirmación; la segunda de la misma prueba dice que ya está enviada")
    void encuesta() {
        ResultadoOpinion<EncuestaSatisfaccion> r = gestor.registrarEncuesta(DNI, PRUEBA_2, 5, 4, 3, " Muy bien ");
        assertTrue(r.exito());
        assertEquals(MensajesOpinion.ENCUESTA_REGISTRADA, r.mensaje());
        assertEquals("Muy bien", r.valor().comentario());

        ResultadoOpinion<EncuestaSatisfaccion> repetida = gestor.registrarEncuesta(DNI, PRUEBA_2, 1, 1, 1, "");
        assertFalse(repetida.exito());
        assertEquals(MensajesOpinion.mensaje(CodigoError.ENCUESTA_YA_EXISTE, null), repetida.mensaje());
    }

    @Test
    @DisplayName("Encuesta: sin prueba o valoraciones incorrectas se avisa sin llamar al servidor")
    void encuestaValidacion() {
        List<String> llamadas = new ArrayList<>();
        GestorOpinionCliente g = gestorSinServicio(llamadas);

        assertEquals("idPrueba", g.registrarEncuesta(DNI, null, 3, 3, 3, "").campoConError());
        assertEquals("trato", g.registrarEncuesta(DNI, PRUEBA_2, null, 3, 3, "").campoConError());
        assertEquals("espera", g.registrarEncuesta(DNI, PRUEBA_2, 3, 6, 3, "").campoConError());
        assertEquals("instalaciones", g.registrarEncuesta(DNI, PRUEBA_2, 3, 3, 0, "").campoConError());
        assertEquals("comentario", g.registrarEncuesta(DNI, PRUEBA_2, 3, 3, 3, "a".repeat(501)).campoConError());
        assertEquals("dni", g.registrarEncuesta("", PRUEBA_2, 3, 3, 3, "").campoConError());
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Un error de campo del servidor señala el campo")
    void errorDeCampoDelServidor() {
        GestorOpinionCliente g = new GestorOpinionCliente(new ServicioOpinion() {
            @Override
            public List<PruebaValorable> pruebasValorables(String dni) {
                throw new ExcepcionServicioOpinion(CodigoError.CAMPO_NO_VALIDO, "dni", null);
            }

            @Override
            public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia c, Long p, String d) {
                throw new ExcepcionServicioOpinion(CodigoError.CAMPO_NO_VALIDO, "categoria", null);
            }

            @Override
            public EncuestaSatisfaccion registrarEncuesta(String dni, long p, int t, int e, int i, String c) {
                throw new ExcepcionServicioOpinion(CodigoError.CAMPO_NO_VALIDO, "trato", null);
            }
        });
        assertEquals("dni", g.pruebasValorables(DNI).campoConError());
        assertEquals("categoria", g.registrarIncidencia(DNI, CategoriaIncidencia.OTRA, null, "Algo").campoConError());
        assertEquals("trato", g.registrarEncuesta(DNI, PRUEBA_2, 3, 3, 3, "").campoConError());
    }
}
