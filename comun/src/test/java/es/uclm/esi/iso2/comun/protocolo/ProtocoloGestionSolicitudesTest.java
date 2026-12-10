package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas del protocolo de CU08 (DEC-124): el detalle viaja del servidor al cliente con o sin cita.
 */
class ProtocoloGestionSolicitudesTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 9, 0);

    private Solicitud pendiente;
    private Solicitud citada;
    private Cita cita;

    @BeforeEach
    void setUp() {
        pendiente = new Solicitud(1, "12345678Z", "medico1", 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, FECHA, EstadoSolicitud.PENDIENTE_DE_CITAR, null);
        citada = new Solicitud(2, "12345678Z", "medico1", 2, "Dolor; abdominal", "Descartar litiasis",
                Prioridad.PREFERENTE, FECHA, EstadoSolicitud.CITADA, 5L);
        cita = new Cita(5, "12345678Z", 2, 2, FECHA.plusDays(3), 30, EstadoCita.PROGRAMADA, "");
    }

    @AfterEach
    void tearDown() {
        pendiente = null;
        citada = null;
        cita = null;
    }

    @Test
    @DisplayName("PG-01 El detalle de una solicitud sin cita se lee igual que se envió")
    void detalleSinCitaSeLeeIgual() {
        // Preparar
        DetalleSolicitud enviado = DetalleSolicitud.sinCita(pendiente, "Radiografía de tórax");
        // Ejecutar
        Respuesta respuesta = Respuesta.leer(ProtocoloGestionSolicitudes.respuestaDetalle(enviado));
        DetalleSolicitud leido = ProtocoloGestionSolicitudes.detalleDesdeCampos(respuesta.datos());
        // Comprobar
        assertAll(
                () -> assertTrue(respuesta.correcta()),
                () -> assertEquals(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA, respuesta.datos().size()),
                () -> assertEquals(enviado, leido),
                () -> assertFalse(leido.tieneCita()));
    }

    @Test
    @DisplayName("PG-02 El detalle de una solicitud citada incluye la cita y el nombre del recurso")
    void detalleConCitaSeLeeIgual() {
        // Preparar
        DetalleSolicitud enviado = new DetalleSolicitud(citada, "Ecografía abdominal", cita, "Ecógrafo 1");
        // Ejecutar
        Respuesta respuesta = Respuesta.leer(ProtocoloGestionSolicitudes.respuestaDetalle(enviado));
        DetalleSolicitud leido = ProtocoloGestionSolicitudes.detalleDesdeCampos(respuesta.datos());
        // Comprobar
        assertAll(
                () -> assertEquals(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_CON_CITA, respuesta.datos().size()),
                () -> assertTrue(leido.tieneCita()),
                () -> assertEquals(cita, leido.cita()),
                () -> assertEquals("Ecógrafo 1", leido.nombreRecurso()),
                () -> assertEquals(citada, leido.solicitud()));
    }

    @Test
    @DisplayName("PG-03 Con un campo menos de los mínimos el detalle no se puede leer")
    void faltaUnCampoDelDetalle() {
        // Preparar: valor límite, 11 campos cuando el mínimo es 12
        List<String> campos = Respuesta.leer(ProtocoloGestionSolicitudes.respuestaDetalle(
                DetalleSolicitud.sinCita(pendiente, "Radiografía de tórax"))).datos();
        List<String> incompletos = campos.subList(0, ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA - 1);
        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(incompletos));
    }

    @Test
    @DisplayName("PG-04 Si dice que hay cita pero no llegan sus campos, el detalle no se puede leer")
    void indicadorDeCitaSinCampos() {
        // Preparar: conjetura de errores, n = 1 con solo los campos de la solicitud
        List<String> campos = new ArrayList<>(Respuesta.leer(ProtocoloGestionSolicitudes.respuestaDetalle(
                DetalleSolicitud.sinCita(pendiente, "Radiografía de tórax"))).datos());
        campos.set(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA - 1, "1");
        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class, () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(campos));
    }

    @Test
    @DisplayName("PG-05 La petición de cancelar lleva la operación, el médico y la solicitud")
    void peticionCancelar() {
        // Ejecutar
        String peticion = ProtocoloGestionSolicitudes.peticionCancelar("medico1", 7);
        // Comprobar
        assertEquals("CANCELAR_SOLICITUD;medico1;7", peticion);
    }
}
