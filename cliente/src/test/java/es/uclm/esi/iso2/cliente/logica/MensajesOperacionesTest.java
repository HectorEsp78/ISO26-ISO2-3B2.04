package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de los mensajes y formatos de CU22 (CP-CU22-nn). */
class MensajesOperacionesTest {

    @Test
    @DisplayName("CP-CU22-97: las etiquetas salen de los datos de cada tipo y de los campos del protocolo")
    void etiquetas() {
        assertEquals("Usuario", MensajesOperaciones.etiqueta("idUsuario"));
        assertEquals("Operación", MensajesOperaciones.etiqueta("id"));
        assertEquals("Tipo de operación", MensajesOperaciones.etiqueta("tipo"));
        assertEquals("Datos", MensajesOperaciones.etiqueta("datos"));
        assertEquals("Tarjeta sanitaria", MensajesOperaciones.etiqueta("tarjetaSanitaria"));
        assertEquals("Inicio", MensajesOperaciones.etiqueta("inicio"));
        assertEquals("Citas a reprogramar", MensajesOperaciones.etiqueta("citas"));
        assertEquals("", MensajesOperaciones.etiqueta("inventado"));
        assertEquals("", MensajesOperaciones.etiqueta(null));
    }

    @Test
    @DisplayName("CP-CU22-98: mensajes de campo obligatorio y no válido, con y sin campo conocido")
    void camposObligatoriosYNoValidos() {
        assertEquals("Falta un dato obligatorio.", MensajesOperaciones.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Falta un dato obligatorio.", MensajesOperaciones.mensaje(CodigoError.CAMPO_OBLIGATORIO, "raro"));
        assertEquals("Falta el dato obligatorio «Tipo de operación».",
                MensajesOperaciones.mensaje(CodigoError.CAMPO_OBLIGATORIO, "tipo"));
        assertEquals("Hay un dato con un formato no válido.", MensajesOperaciones.mensaje(CodigoError.CAMPO_NO_VALIDO, null));
        for (String campo : new String[] {"idUsuario", "id", "tipo", "datos", "nombre"}) {
            String mensaje = MensajesOperaciones.mensaje(CodigoError.CAMPO_NO_VALIDO, campo);
            assertTrue(mensaje.startsWith("El dato «" + MensajesOperaciones.etiqueta(campo) + "» no es válido: debe ser "),
                    mensaje);
        }
    }

    @Test
    @DisplayName("CP-CU22-99: los códigos de otros casos de uso usan sus mensajes de siempre")
    void codigosDeOtrosCasos() {
        assertEquals("El paciente ya tiene otra cita a esa hora.",
                MensajesOperaciones.mensaje(CodigoError.SOLAPE_PACIENTE, null));
        assertEquals("No existe esa cita.", MensajesOperaciones.mensaje(CodigoError.CITA_NO_ENCONTRADA, "citas:3")
                .replace("Línea 3: ", ""));
        assertTrue(MensajesOperaciones.mensaje(CodigoError.CITA_NO_ENCONTRADA, "citas:3").startsWith("Línea 3: "));
    }

    @Test
    @DisplayName("CP-CU22-100: el dato a señalar sale del detalle o, si no lo hay, del código")
    void campoAfectado() {
        assertEquals("dni", MensajesOperaciones.campoAfectado(CodigoError.DNI_DUPLICADO, null));
        assertEquals("dni", MensajesOperaciones.campoAfectado(CodigoError.PACIENTE_NO_ENCONTRADO, null));
        assertEquals("dni", MensajesOperaciones.campoAfectado(CodigoError.PACIENTE_DE_BAJA, null));
        assertEquals("tarjetaSanitaria", MensajesOperaciones.campoAfectado(CodigoError.TARJETA_DUPLICADA, null));
        assertEquals("inicio", MensajesOperaciones.campoAfectado(CodigoError.FECHA_PASADA, null));
        assertEquals("inicio", MensajesOperaciones.campoAfectado(CodigoError.FUERA_DE_HORARIO, null));
        assertEquals("idTipoPrueba", MensajesOperaciones.campoAfectado(CodigoError.TIPO_PRUEBA_INACTIVO, null));
        assertEquals("idTipoPrueba", MensajesOperaciones.campoAfectado(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null));
        assertEquals("citas", MensajesOperaciones.campoAfectado(CodigoError.SOLAPE_RECURSO, "citas:2"));
        assertEquals("nombre", MensajesOperaciones.campoAfectado(CodigoError.CAMPO_NO_VALIDO, "nombre"));
        // Un detalle que no es el nombre de un dato (por ejemplo el id de la cita con la que solapa) no se señala.
        assertNull(MensajesOperaciones.campoAfectado(CodigoError.SOLAPE_RECURSO, "7"));
        assertNull(MensajesOperaciones.campoAfectado(CodigoError.OPERACION_CADUCADA, null));
    }

    @Test
    @DisplayName("CP-CU22-101: formatos de tipo, estado, fecha y descripción")
    void formatos() {
        assertEquals("Alta de paciente (CU12)", FormatosOperaciones.tipo(TipoOperacion.ALTA_PACIENTE));
        assertEquals("En curso", FormatosOperaciones.estado(EstadoOperacion.EN_CURSO));
        assertEquals("Confirmada", FormatosOperaciones.estado(EstadoOperacion.CONFIRMADA));
        assertEquals("Descartada", FormatosOperaciones.estado(EstadoOperacion.DESCARTADA));
        assertEquals("—", FormatosOperaciones.fechaHora(null));
        assertEquals("10/12/2026 09:30", FormatosOperaciones.fechaHora(LocalDateTime.of(2026, 12, 10, 9, 30)));
        assertEquals("(sin datos identificativos)", FormatosOperaciones.descripcion(""));
        assertEquals("(sin datos identificativos)", FormatosOperaciones.descripcion(null));
        assertEquals("12345678Z Ana", FormatosOperaciones.descripcion("12345678Z Ana"));
    }
}
