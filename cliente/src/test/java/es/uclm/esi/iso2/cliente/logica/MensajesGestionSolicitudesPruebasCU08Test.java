package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052) sobre los mensajes propios. */
class MensajesGestionSolicitudesPruebasCU08Test {

    @Test
    @DisplayName("CP-CU08-62: SOLICITUD_NO_ENCONTRADA usa el mensaje de FA-04 (CEV-27)")
    void cp62SolicitudNoEncontrada() {
        assertEquals("La solicitud no existe.",
                MensajesGestionSolicitudes.mensaje(CodigoError.SOLICITUD_NO_ENCONTRADA));
    }

    @Test
    @DisplayName("CP-CU08-63: SOLICITUD_NO_MODIFICABLE usa el mensaje de FA-06 (CEV-28)")
    void cp63SolicitudNoModificable() {
        assertEquals("La solicitud no se puede cancelar: ya está realizada o cancelada.",
                MensajesGestionSolicitudes.mensaje(CodigoError.SOLICITUD_NO_MODIFICABLE));
    }

    @Test
    @DisplayName("CP-CU08-64: CITA_NO_MODIFICABLE usa el mensaje de FA-07 (CEV-29)")
    void cp64CitaNoModificable() {
        assertEquals("No se ha podido cancelar la cita de la solicitud (ya ha empezado o no está programada), "
                        + "así que la solicitud no se ha cancelado.",
                MensajesGestionSolicitudes.mensaje(CodigoError.CITA_NO_MODIFICABLE));
    }

    @Test
    @DisplayName("CP-CU08-65: Los demás códigos se delegan en CU06 (CEV-30)")
    void cp65Delegacion() {
        assertEquals(MensajesSolicitudes.mensaje(CodigoError.SIN_CONEXION),
                MensajesGestionSolicitudes.mensaje(CodigoError.SIN_CONEXION));
        assertEquals(MensajesSolicitudes.mensaje(CodigoError.CAMPO_OBLIGATORIO),
                MensajesGestionSolicitudes.mensaje(CodigoError.CAMPO_OBLIGATORIO));
    }
}
