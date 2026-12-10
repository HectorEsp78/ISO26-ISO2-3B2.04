package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.gestionsolicitudes.GestionSolicitudesService;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudService;

import org.junit.jupiter.api.*;

/**
 * Pruebas de las operaciones de CU08 a nivel de protocolo (DEC-124): de la línea que llega por el
 * socket a la línea de respuesta, con H2.
 */
class OperacionesGestionSolicitudesTest {

    private static int contador;

    private ManejadorPeticiones manejador;
    private Solicitud solicitud;

    @BeforeEach
    void setUp() {
        contador++;
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:opgestionsolicitudes" + contador + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        IPacienteService pacientes = new PacienteService(new PacienteDAO(conexiones), CancelacionCitas.NINGUNA);
        CatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        SolicitudService solicitudes = new SolicitudService(new SolicitudDAO(conexiones), pacientes, catalogo);
        CitaService citas = new CitaService(new CitaDAO(conexiones), pacientes::comprobar, solicitudes);
        solicitud = solicitudes.crearSolicitud("medico1",
                new DatosSolicitud("12345678Z", 1, "Dolor torácico", "Descartar neumonía", Prioridad.URGENTE));
        manejador = new ManejadorPeticiones();
        OperacionesGestionSolicitudes.registrar(manejador, new GestionSolicitudesService(solicitudes, citas, catalogo));
    }

    @AfterEach
    void tearDown() {
        manejador = null;
        solicitud = null;
    }

    @Test
    @DisplayName("OG-01 El detalle de una solicitud sin cita termina con el tipo de prueba y un 0")
    void detalleSinCita() {
        // Ejecutar
        String respuesta = manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;" + solicitud.id());
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.startsWith("OK;" + solicitud.id() + ";12345678Z;medico1;")),
                () -> assertTrue(respuesta.endsWith(";PENDIENTE_DE_CITAR;;Radiografía de tórax;0")));
    }

    @Test
    @DisplayName("OG-02 Cancelar devuelve la solicitud en estado cancelada")
    void cancelar() {
        // Ejecutar
        String respuesta = manejador.atender("CANCELAR_SOLICITUD;medico1;" + solicitud.id());
        // Comprobar
        assertTrue(respuesta.endsWith(";CANCELADA;"), respuesta);
    }

    @Test
    @DisplayName("OG-03 Sin identificador de solicitud falta un campo obligatorio")
    void idVacio() {
        // Ejecutar y comprobar
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id", manejador.atender("CANCELAR_SOLICITUD;medico1;"));
    }

    @Test
    @DisplayName("OG-04 Un identificador que no es un número no es válido")
    void idNoNumerico() {
        // Ejecutar y comprobar
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;abc"));
    }

    @Test
    @DisplayName("OG-05 Una solicitud que no existe no se encuentra")
    void solicitudInexistente() {
        // Ejecutar y comprobar
        assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA", manejador.atender("CANCELAR_SOLICITUD;medico1;999"));
    }
}
