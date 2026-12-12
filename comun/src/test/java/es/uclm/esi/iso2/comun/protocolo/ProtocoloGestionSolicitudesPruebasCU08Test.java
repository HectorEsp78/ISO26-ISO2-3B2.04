package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052, DEC-096 y DEC-124) sobre el protocolo del detalle. */
class ProtocoloGestionSolicitudesPruebasCU08Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 11, 9, 0);
    private static final String MEDICO = "medico1";
    private static final String TIPO = "Radiografía de tórax";

    private static Solicitud pendiente() {
        return new Solicitud(1, "12345678Z", MEDICO, 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, FECHA, EstadoSolicitud.PENDIENTE_DE_CITAR, null);
    }

    private static Solicitud citada() {
        return new Solicitud(2, "X1234567L", MEDICO, 2, "Dolor; abdominal", "Descartar litiasis",
                Prioridad.PREFERENTE, FECHA, EstadoSolicitud.CITADA, 5L);
    }

    private static Cita cita() {
        return new Cita(5, "X1234567L", 2, 2, FECHA.plusDays(3), 30, EstadoCita.PROGRAMADA, "");
    }

    private static List<String> datosDe(String respuesta) {
        return Respuesta.leer(respuesta).datos();
    }

    @Test
    @DisplayName("CP-CU08-01: El detalle sin cita ocupa 12 campos y se lee igual que se envió (CEV-1)")
    void cp01DetalleSinCita() {
        DetalleSolicitud enviado = DetalleSolicitud.sinCita(pendiente(), TIPO);

        Respuesta respuesta = Respuesta.leer(ProtocoloGestionSolicitudes.respuestaDetalle(enviado));
        DetalleSolicitud leido = ProtocoloGestionSolicitudes.detalleDesdeCampos(respuesta.datos());

        assertTrue(respuesta.correcta());
        assertEquals(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA, respuesta.datos().size());
        assertEquals(enviado, leido);
        assertFalse(leido.tieneCita());
        assertNull(leido.cita());
    }

    @Test
    @DisplayName("CP-CU08-02: El detalle con cita ocupa 22 campos e incluye cita y recurso (CEV-2)")
    void cp02DetalleConCita() {
        DetalleSolicitud enviado = new DetalleSolicitud(citada(), "Ecografía abdominal", cita(), "Ecógrafo 1");

        Respuesta respuesta = Respuesta.leer(ProtocoloGestionSolicitudes.respuestaDetalle(enviado));
        DetalleSolicitud leido = ProtocoloGestionSolicitudes.detalleDesdeCampos(respuesta.datos());

        assertEquals(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_CON_CITA, respuesta.datos().size());
        assertEquals(enviado, leido);
        assertTrue(leido.tieneCita());
        assertEquals("Ecógrafo 1", leido.nombreRecurso());
    }

    @Test
    @DisplayName("CP-CU08-03: La petición de detalle lleva operación, médico y solicitud (CEV-3)")
    void cp03PeticionDetalle() {
        assertEquals("OBTENER_DETALLE_SOLICITUD;medico1;7",
                ProtocoloGestionSolicitudes.peticionDetalle(MEDICO, 7));
        assertEquals("OBTENER_DETALLE_SOLICITUD;;7", ProtocoloGestionSolicitudes.peticionDetalle(null, 7));
    }

    @Test
    @DisplayName("CP-CU08-04: La petición de cancelar escapa el punto y coma del médico (CEV-4)")
    void cp04PeticionCancelar() {
        assertEquals("CANCELAR_SOLICITUD;medico1;9",
                ProtocoloGestionSolicitudes.peticionCancelar(MEDICO, 9));
        assertEquals("CANCELAR_SOLICITUD;med\\;ico;9",
                ProtocoloGestionSolicitudes.peticionCancelar("med;ico", 9));
    }

    @Test
    @DisplayName("CP-CU08-05: Los textos nulos del detalle se guardan como cadena vacía (CEV-5)")
    void cp05TextosNulos() {
        DetalleSolicitud sinCita = new DetalleSolicitud(pendiente(), null, null, "Sala 1");
        DetalleSolicitud conCita = new DetalleSolicitud(citada(), TIPO, cita(), null);

        assertEquals("", sinCita.nombreTipoPrueba());
        assertEquals("", sinCita.nombreRecurso());
        assertFalse(sinCita.tieneCita());
        assertEquals("", conCita.nombreRecurso());
        assertTrue(conCita.tieneCita());
    }

    @Test
    @DisplayName("CP-CU08-06: Un detalle con 11 campos no se puede leer (AVL-I1)")
    void cp06FaltanCampos() {
        List<String> campos = new ArrayList<>(datosDe(
                ProtocoloGestionSolicitudes.respuestaDetalle(DetalleSolicitud.sinCita(pendiente(), TIPO))));
        List<String> incompletos = campos.subList(0, ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA - 1);

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(incompletos));
    }

    @Test
    @DisplayName("CP-CU08-07: n = 0 con campos de cita de más no se puede leer (CEI-1)")
    void cp07SinCitaConCamposDeMas() {
        List<String> campos = new ArrayList<>(datosDe(ProtocoloGestionSolicitudes.respuestaDetalle(
                new DetalleSolicitud(citada(), TIPO, cita(), "Ecógrafo 1"))));
        campos.set(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA - 1, "0");

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU08-08: n = 1 sin los campos de la cita no se puede leer (CEI-2)")
    void cp08ConCitaSinCampos() {
        List<String> campos = new ArrayList<>(datosDe(
                ProtocoloGestionSolicitudes.respuestaDetalle(DetalleSolicitud.sinCita(pendiente(), TIPO))));
        campos.set(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA - 1, "1");

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU08-09: Un indicador de cita distinto de 0 y 1 no se puede leer (CEI-3)")
    void cp09IndicadorNoValido() {
        List<String> campos = new ArrayList<>(datosDe(ProtocoloGestionSolicitudes.respuestaDetalle(
                new DetalleSolicitud(citada(), TIPO, cita(), "Ecógrafo 1"))));
        campos.set(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA - 1, "2");

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU08-10: Un identificador de solicitud no numérico no se puede leer (CEI-4)")
    void cp10SolicitudNoValida() {
        List<String> campos = new ArrayList<>(datosDe(
                ProtocoloGestionSolicitudes.respuestaDetalle(DetalleSolicitud.sinCita(pendiente(), TIPO))));
        campos.set(0, "x");

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU08-11: Una cita con identificador no numérico no se puede leer (CEI-5)")
    void cp11CitaNoValida() {
        List<String> campos = new ArrayList<>(datosDe(ProtocoloGestionSolicitudes.respuestaDetalle(
                new DetalleSolicitud(citada(), TIPO, cita(), "Ecógrafo 1"))));
        campos.set(ProtocoloGestionSolicitudes.CAMPOS_DETALLE_SIN_CITA, "x");

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloGestionSolicitudes.detalleDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU08-12: Una solicitud nula no puede formar un detalle (CEI-6)")
    void cp12SolicitudNula() {
        assertThrows(NullPointerException.class, () -> new DetalleSolicitud(null, TIPO, null, ""));
    }
}
