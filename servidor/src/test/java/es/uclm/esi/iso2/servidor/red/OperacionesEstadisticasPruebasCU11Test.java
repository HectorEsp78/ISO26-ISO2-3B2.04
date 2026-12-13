package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;
import es.uclm.esi.iso2.servidor.estadisticas.BaseDatosEstadisticas;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasDAO;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link OperacionesEstadisticas} con el
 * servicio real sobre H2 (DEC-093): cada error de campo aislado en las tres operaciones, formatos de
 * fecha y de tipo no válidos, número de argumentos, confidencialidad (RN-06), nombres con caracteres
 * de escape y consultas de solo lectura. Complementan a {@code OperacionesEstadisticasTest}
 * (CP-CU11-43 a 49).
 */
class OperacionesEstadisticasPruebasCU11Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final List<String> OPERACIONES = List.of(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES,
            ProtocoloEstadisticas.ESTADISTICAS_ESPERAS, ProtocoloEstadisticas.ESTADISTICAS_RECURSOS);
    private static final DatosEspera NINGUNA = new DatosEspera(0, 0, 0);

    private BaseDatosEstadisticas bd;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void setUp() throws SQLException {
        bd = new BaseDatosEstadisticas();
        manejador = new ManejadorPeticiones();
        OperacionesEstadisticas.registrar(manejador, new EstadisticasService(new EstadisticasDAO(bd.conexiones()),
                bd.citas(), Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA)));
    }

    private String atender(String operacion, String medico, String desde, String hasta, String tipo) {
        return manejador.atender(String.join(";", operacion, medico, desde, hasta, tipo));
    }

    /** Una solicitud realizada de medico1 con su cita y su prueba. */
    private void solicitudRealizada() throws SQLException {
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "REALIZADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "REALIZADA");
        bd.prueba(1, "medico1", "REALIZADA", "2026-12-07 09:10:00");
    }

    private void renombrar(String tabla, int id, String nombre) throws SQLException {
        try (Connection c = bd.conexiones().abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE " + tabla + " SET nombre = ? WHERE id = ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    @Test
    @DisplayName("CP-CU11-116: cada error de campo, aislado, en las tres operaciones → ERROR con el código y el campo")
    void cp116CadaErrorDeCampoAisladoEnLasTresOperaciones() {
        for (String op : OPERACIONES) {
            assertEquals("ERROR;CAMPO_OBLIGATORIO;idMedico", atender(op, "", "2026-12-01", "2026-12-31", ""), op + " médico vacío");
            assertEquals("ERROR;CAMPO_NO_VALIDO;idMedico",
                    atender(op, "m".repeat(21), "2026-12-01", "2026-12-31", ""), op + " médico de 21 caracteres");
            assertEquals("ERROR;CAMPO_OBLIGATORIO;desde", atender(op, "medico1", "", "2026-12-31", ""), op + " sin desde");
            assertEquals("ERROR;CAMPO_OBLIGATORIO;hasta", atender(op, "medico1", "2026-12-01", "", ""), op + " sin hasta");
            assertEquals("ERROR;CAMPO_NO_VALIDO;hasta",
                    atender(op, "medico1", "2026-12-31", "2026-12-30", ""), op + " hasta un día antes de desde");
            assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                    atender(op, "medico1", "2026-12-01", "2026-12-31", "99"), op + " tipo inexistente");
            assertEquals("OK;0", atender(op, "m".repeat(20), "2026-12-01", "2026-12-31", ""),
                    op + " médico de 20 caracteres (límite válido)");
        }
    }

    @Test
    @DisplayName("CP-CU11-117: fechas con otro formato o inexistentes en «desde» o «hasta» → CAMPO_NO_VALIDO con el campo")
    void cp117FechasNoValidas() {
        for (String op : OPERACIONES) {
            for (String mala : new String[] {"2026-13-01", "2026-02-30", "01/12/2026", "2026-1-5", "20261201",
                "2026-12-01T00:00"}) {
                assertEquals("ERROR;CAMPO_NO_VALIDO;desde", atender(op, "medico1", mala, "2026-12-31", ""),
                        op + " desde = [" + mala + "]");
                assertEquals("ERROR;CAMPO_NO_VALIDO;hasta", atender(op, "medico1", "2026-01-01", mala, ""),
                        op + " hasta = [" + mala + "]");
            }
        }
    }

    @Test
    @DisplayName("CP-CU11-118: tipo de prueba no numérico, decimal, negativo, cero o enorme → CAMPO_NO_VALIDO; con espacios alrededor se acepta")
    void cp118TipoDePruebaNoValido() {
        for (String op : OPERACIONES) {
            for (String malo : new String[] {"abc", "1.0", "-1", "0", "99999999999"}) {
                assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba",
                        atender(op, "medico1", "2026-12-01", "2026-12-31", malo), op + " tipo = [" + malo + "]");
            }
            assertEquals("OK;0", atender(op, "medico1", "2026-12-01", "2026-12-31", " 1 "), op + " tipo = [ 1 ]");
        }
    }

    @Test
    @DisplayName("CP-CU11-119: 0, 3 o 5 argumentos en las tres operaciones → PETICION_NO_VALIDA")
    void cp119NumeroDeArgumentosIncorrecto() {
        for (String op : OPERACIONES) {
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(op), op + " sin argumentos");
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(op + ";medico1;2026-12-01;2026-12-31"),
                    op + " con 3 argumentos");
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(op + ";medico1;2026-12-01;2026-12-31;;"),
                    op + " con 5 argumentos");
        }
    }

    @Test
    @DisplayName("CP-CU11-120: ninguna de las tres respuestas lleva el DNI del paciente (RN-06, CA-06)")
    void cp120SinDatosPersonalesEnLasTresRespuestas() throws SQLException {
        solicitudRealizada();

        for (String op : OPERACIONES) {
            String respuesta = atender(op, "medico1", "2026-12-01", "2026-12-31", "");

            assertTrue(respuesta.startsWith("OK;1;"), op + " devuelve una línea: " + respuesta);
            assertFalse(respuesta.contains(BaseDatosEstadisticas.DNI), op + " no debe incluir el DNI");
            assertFalse(respuesta.contains("12345678"), op + " no debe incluir parte del DNI");
        }
    }

    @Test
    @DisplayName("CP-CU11-121: nombres de tipo y de recurso con «;» y «\\» → la respuesta los escapa y el cliente lee los mismos nombres")
    void cp121NombresConCaracteresDeEscape() throws SQLException {
        String tipo = "TAC; con \\ barra";
        String recurso = "Sala; 1 \\ A";
        renombrar("tipo_prueba", 1, tipo);
        renombrar("recurso", 1, recurso);
        bd.solicitud(1, "medico1", 1, "URGENTE", "2026-12-02 09:00:00", "CITADA");
        bd.cita(1, 1, 1, 1, "2026-12-05 09:00:00", 30, "PROGRAMADA");

        List<LineaSolicitudesMedico> solicitudes = ProtocoloEstadisticas.solicitudesDesdeCampos(Respuesta
                .leer(atender(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES, "medico1", "2026-12-01", "2026-12-31", ""))
                .datos());
        List<LineaEsperasMedico> esperas = ProtocoloEstadisticas.esperasDesdeCampos(Respuesta
                .leer(atender(ProtocoloEstadisticas.ESTADISTICAS_ESPERAS, "medico1", "2026-12-01", "2026-12-31", ""))
                .datos());
        List<LineaUsoRecurso> recursos = ProtocoloEstadisticas.recursosDesdeCampos(Respuesta
                .leer(atender(ProtocoloEstadisticas.ESTADISTICAS_RECURSOS, "medico1", "2026-12-01", "2026-12-31", ""))
                .datos());

        assertEquals(List.of(new LineaSolicitudesMedico(1, tipo, 0, 1, 0, 0)), solicitudes);
        assertEquals(List.of(new LineaEsperasMedico(1, tipo, Prioridad.URGENTE, new DatosEspera(1, 3, 3), NINGUNA,
                NINGUNA)), esperas);
        assertEquals(List.of(new LineaUsoRecurso(1, recurso, 1, 30)), recursos);
    }

    @Test
    @DisplayName("CP-CU11-122: consultar dos veces da la misma respuesta y no cambia las filas de solicitud, cita ni prueba (solo lectura)")
    void cp122ConsultarNoCambiaNada() throws SQLException {
        solicitudRealizada();
        int solicitudes = bd.filas("solicitud");
        int citas = bd.filas("cita");
        int pruebas = bd.filas("prueba");

        for (String op : OPERACIONES) {
            String primera = atender(op, "medico1", "2026-12-01", "2026-12-31", "");
            String segunda = atender(op, "medico1", "2026-12-01", "2026-12-31", "");

            assertEquals(primera, segunda, op);
        }

        assertEquals(solicitudes, bd.filas("solicitud"));
        assertEquals(citas, bd.filas("cita"));
        assertEquals(pruebas, bd.filas("prueba"));
    }
}
