package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU22 (DEC-052) sobre {@link MensajesOperaciones#campoAfectado}. */
class MensajesOperacionesPruebasCU22Test {

    @Test
    @DisplayName("CP-CU22-175: errores de CU12/CU13 sin detalle señalan su dato; los de CU22 no señalan ninguno (CEI-32)")
    void campoAfectadoSinDetalle() {
        assertEquals("inicio", MensajesOperaciones.campoAfectado(CodigoError.FECHA_PASADA, null));
        assertEquals("tarjetaSanitaria", MensajesOperaciones.campoAfectado(CodigoError.TARJETA_DUPLICADA, null));
        assertEquals("dni", MensajesOperaciones.campoAfectado(CodigoError.PACIENTE_DE_BAJA, null));
        assertNull(MensajesOperaciones.campoAfectado(CodigoError.OPERACION_CADUCADA, null));
    }
}
