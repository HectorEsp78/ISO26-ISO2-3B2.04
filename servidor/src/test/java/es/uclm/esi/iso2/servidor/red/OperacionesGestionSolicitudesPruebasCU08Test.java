package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import es.uclm.esi.iso2.servidor.gestionsolicitudes.IGestionSolicitudesService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052 y DEC-124) sobre las operaciones registradas en el servidor. */
class OperacionesGestionSolicitudesPruebasCU08Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 11, 9, 0);

    private ServicioFalso servicio;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void setUp() {
        servicio = new ServicioFalso();
        manejador = new ManejadorPeticiones();
        OperacionesGestionSolicitudes.registrar(manejador, servicio);
    }

    private static Solicitud solicitud() {
        return new Solicitud(7, "12345678Z", "medico1", 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, FECHA, EstadoSolicitud.CITADA, 3L);
    }

    private static DetalleSolicitud detalle() {
        Solicitud solicitud = solicitud();
        Cita cita = new Cita(3, solicitud.dniPaciente(), 1, 1, FECHA.plusDays(2), 30,
                EstadoCita.PROGRAMADA, "");
        return new DetalleSolicitud(solicitud, "Radiografía de tórax", cita, "Sala de rayos X 1");
    }

    @Test
    @DisplayName("CP-CU08-31: OBTENER_DETALLE_SOLICITUD devuelve el detalle del servicio (CEV-12)")
    void cp31Detalle() {
        servicio.detalle = detalle();

        String respuesta = manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;7");

        assertEquals(ProtocoloGestionSolicitudes.respuestaDetalle(detalle()), respuesta);
        assertEquals(List.of("medico1|7"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU08-32: CANCELAR_SOLICITUD devuelve la solicitud cancelada del servicio (CEV-13)")
    void cp32Cancelar() {
        servicio.cancelada = new Solicitud(7, "12345678Z", "medico1", 1, "Dolor torácico",
                "Descartar neumonía", Prioridad.URGENTE, FECHA, EstadoSolicitud.CANCELADA, null);

        String respuesta = manejador.atender("CANCELAR_SOLICITUD;medico1;7");

        assertEquals(ProtocoloSolicitudes.respuestaOk(servicio.cancelada), respuesta);
        assertEquals(List.of("medico1|7"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU08-33: Un error del servicio se convierte en ERROR;código;detalle (CEI-19)")
    void cp33ErrorDelServicio() {
        servicio.error = new SolicitudException(CodigoError.CITA_NO_MODIFICABLE, "inicio");

        assertEquals("ERROR;CITA_NO_MODIFICABLE;inicio",
                manejador.atender("CANCELAR_SOLICITUD;medico1;7"));
    }

    @Test
    @DisplayName("CP-CU08-34: Un identificador vacío falta y no llega al servicio (CEI-20)")
    void cp34IdVacio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id",
                manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;"));
        assertEquals(List.of(), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU08-35: Un identificador con espacios se recorta antes de usarlo (CEV-14)")
    void cp35IdConEspacios() {
        servicio.detalle = detalle();

        manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;  7  ");

        assertEquals(List.of("medico1|7"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU08-36: Un identificador no numérico no es válido (CEI-21)")
    void cp36IdNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;id",
                manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;abc"));
    }

    @Test
    @DisplayName("CP-CU08-37: Una petición con un argumento de menos no es válida (CEI-22, AVL-I4)")
    void cp37FaltaUnArgumento() {
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1"));
    }

    @Test
    @DisplayName("CP-CU08-38: Una petición con un argumento de más no es válida (CEI-23, AVL-I5)")
    void cp38SobraUnArgumento() {
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("CANCELAR_SOLICITUD;medico1;7;extra"));
    }

    @Test
    @DisplayName("CP-CU08-39: Una operación desconocida no es válida (CEI-24)")
    void cp39OperacionDesconocida() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("OPERACION_INVENTADA;medico1;7"));
    }

    @Test
    @DisplayName("CP-CU08-40: Un escape incompleto no es una petición válida (CEI-25)")
    void cp40EscapeNoValido() {
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("OBTENER_DETALLE_SOLICITUD;medico1;\\x"));
    }

    private static final class ServicioFalso implements IGestionSolicitudesService {

        private final List<String> llamadas = new ArrayList<>();
        private DetalleSolicitud detalle;
        private Solicitud cancelada;
        private RuntimeException error;

        @Override
        public DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud) {
            if (error != null) {
                throw error;
            }
            llamadas.add(idMedico + "|" + idSolicitud);
            return detalle;
        }

        @Override
        public Solicitud cancelarSolicitud(String idMedico, long idSolicitud) {
            if (error != null) {
                throw error;
            }
            llamadas.add(idMedico + "|" + idSolicitud);
            return cancelada;
        }
    }
}
