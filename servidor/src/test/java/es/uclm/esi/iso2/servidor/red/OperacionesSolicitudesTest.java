package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.solicitudes.BaseDatosSolicitudes;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de las operaciones de CU06 a nivel de protocolo: de la línea recibida a la línea de
 * respuesta, con H2 y un paciente activo simulado. «Ahora» es el 26/11/2026 a las 10:00.
 */
class OperacionesSolicitudesTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 26, 10, 0);

    private FabricaConexiones conexiones;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosSolicitudes.nueva();
        SolicitudDAO dao = new SolicitudDAO(conexiones);
        CatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        Clock reloj = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
        SolicitudService servicio = new SolicitudService(dao, new PacientesSolicitudes(), catalogo, reloj);
        manejador = new ManejadorPeticiones();
        OperacionesSolicitudes.registrar(manejador, servicio, catalogo);
    }

    private String crear(String dni, String tipo, String prioridad) {
        return manejador.atender("CREAR_SOLICITUD;dr.garcia;" + dni + ";" + tipo + ";Indicación;"
                + "Justificación;" + prioridad);
    }

    @Test
    void crearDevuelveLaSolicitudCompleta() {
        assertEquals("OK;1;12345678Z;dr.garcia;1;Dolor torácico;Descartar neumonía;URGENTE;"
                        + "2026-11-26T10:00;PENDIENTE_DE_CITAR;",
                manejador.atender("CREAR_SOLICITUD;dr.garcia;12345678Z;1;Dolor torácico;"
                        + "Descartar neumonía;URGENTE"));
    }

    @Test
    void crearConErroresDelServicio() throws SQLException {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", crear("12345678Z", "uno", "URGENTE"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idTipoPrueba", crear("12345678Z", "", "URGENTE"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", crear("12345678Z", "1", "ALTA"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;prioridad", crear("12345678Z", "1", ""));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;dni", crear("", "1", "URGENTE"));
        assertEquals("ERROR;PACIENTE_DE_BAJA;dni", crear("87654321X", "1", "URGENTE"));
        assertEquals("ERROR;TIPO_PRUEBA_NO_ENCONTRADO", crear("12345678Z", "999", "URGENTE"));

        desactivar(5);
        assertEquals("ERROR;TIPO_PRUEBA_INACTIVO;idTipoPrueba", crear("12345678Z", "5", "URGENTE"));
    }

    @Test
    void obtenerDevuelveLaSolicitudYSusErrores() {
        crear("12345678Z", "1", "URGENTE");

        assertEquals("OK;1;12345678Z;dr.garcia;1;Indicación;Justificación;URGENTE;"
                        + "2026-11-26T10:00;PENDIENTE_DE_CITAR;",
                manejador.atender("OBTENER_SOLICITUD;dr.garcia;1"));
        assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA",
                manejador.atender("OBTENER_SOLICITUD;dr.garcia;999"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;id",
                manejador.atender("OBTENER_SOLICITUD;dr.garcia;abc"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id",
                manejador.atender("OBTENER_SOLICITUD;dr.garcia;"));
    }

    @Test
    void buscarFiltraYValidaLosCampos() {
        crear("12345678Z", "1", "URGENTE");
        crear("X1234567L", "2", "PREFERENTE");

        assertTrue(manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;;;").startsWith("OK;2;"));
        assertTrue(manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;PENDIENTE_DE_CITAR;;")
                .startsWith("OK;2;"));
        assertTrue(manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;12345678Z;;;")
                .startsWith("OK;1;1;12345678Z;"));
        assertTrue(manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;;2026-11-26;2026-11-26")
                .startsWith("OK;2;"));
        assertEquals("OK;0", manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;;2026-11-27;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;estado",
                manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;PENDIENTE;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde",
                manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;;ayer;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta",
                manejador.atender("BUSCAR_SOLICITUDES;dr.garcia;;;2026-12-02;2026-12-01"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idMedico",
                manejador.atender("BUSCAR_SOLICITUDES; ; ; ; ;"));
    }

    @Test
    void catalogoDeTiposActivos() throws SQLException {
        assertTrue(manejador.atender("LISTAR_TIPOS_PRUEBA_ACTIVOS").startsWith("OK;5;"));

        desactivar(5);
        assertTrue(manejador.atender("LISTAR_TIPOS_PRUEBA_ACTIVOS").startsWith("OK;4;"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CREAR_SOLICITUD;dr.garcia;12345678Z;1;Indicación;Justificación",
            "OBTENER_SOLICITUD;dr.garcia",
            "BUSCAR_SOLICITUDES;dr.garcia;;;",
            "LISTAR_TIPOS_PRUEBA_ACTIVOS;x"
    })
    void numeroDeCamposIncorrecto(String peticion) {
        assertEquals(Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null),
                manejador.atender(peticion));
    }

    private void desactivar(int idTipoPrueba) throws SQLException {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE tipo_prueba SET activo = FALSE WHERE id = ?")) {
            ps.setInt(1, idTipoPrueba);
            ps.executeUpdate();
        }
    }
}
