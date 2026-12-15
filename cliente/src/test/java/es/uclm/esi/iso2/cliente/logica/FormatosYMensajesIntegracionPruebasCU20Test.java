package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.dominio.ValidadorSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link FormatosIntegracion} y {@link MensajesIntegracion}:
 * fechas en los extremos, ejemplos de dirección que cumplen las reglas y mensajes para cualquier campo y
 * código. Complementan a {@code MensajesYFormatosIntegracionTest} (CP-CU20-69 a 71), que no se modifica.
 */
class FormatosYMensajesIntegracionPruebasCU20Test {

    private static final String[] CAMPOS = {ProtocoloIntegracion.CAMPO_ID, ProtocoloIntegracion.CAMPO_NOMBRE,
        ProtocoloIntegracion.CAMPO_TIPO, ProtocoloIntegracion.CAMPO_DIRECCION, ProtocoloIntegracion.CAMPO_ACTIVO};

    @Test
    @DisplayName("CP-CU20-177: última prueba 01/01 00:00, 31/12 23:59 y 05/03 09:05 → «dd/MM/yyyy HH:mm» con ceros")
    void cp177FechasEnLosExtremos() {
        assertEquals("01/01/2026 00:00", FormatosIntegracion.ultimaPrueba(LocalDateTime.of(2026, 1, 1, 0, 0)));
        assertEquals("31/12/2026 23:59", FormatosIntegracion.ultimaPrueba(LocalDateTime.of(2026, 12, 31, 23, 59)));
        assertEquals("05/03/2026 09:05", FormatosIntegracion.ultimaPrueba(LocalDateTime.of(2026, 3, 5, 9, 5)));
    }

    @Test
    @DisplayName("CP-CU20-178: ejemplo de dirección de los tres tipos y de ninguno → cada uno supera ValidadorSistemaExterno")
    void cp178LosEjemplosCumplenLasReglas() {
        for (TipoSistemaExterno tipo : TipoSistemaExterno.values()) {
            assertEquals(Optional.empty(),
                    ValidadorSistemaExterno.validarDireccion(FormatosIntegracion.ejemploDireccion(tipo), tipo),
                    tipo.name());
        }
        assertEquals(Optional.empty(),
                ValidadorSistemaExterno.validarDireccion(FormatosIntegracion.ejemploDireccion(null), null));
    }

    @Test
    @DisplayName("CP-CU20-179: resultado de la prueba con detalle nulo, en blanco y con texto → el detalle solo va si lo hay")
    void cp179ResultadoDeLaPrueba() {
        assertEquals("Conexión correcta.", MensajesIntegracion.resultadoPrueba(true, null));
        assertEquals("Conexión correcta.", MensajesIntegracion.resultadoPrueba(true, "   "));
        assertEquals("Conexión correcta. Responde con DICOM", MensajesIntegracion.resultadoPrueba(true, "Responde con DICOM"));
        assertEquals("La conexión ha fallado.", MensajesIntegracion.resultadoPrueba(false, null));
        assertEquals("La conexión ha fallado.", MensajesIntegracion.resultadoPrueba(false, ""));
        assertEquals("La conexión ha fallado. No responde", MensajesIntegracion.resultadoPrueba(false, "No responde"));
    }

    @Test
    @DisplayName("CP-CU20-180: CAMPO_OBLIGATORIO y CAMPO_NO_VALIDO con cada uno de los 5 campos, con null y con uno desconocido → nombra la etiqueta o da el mensaje genérico")
    void cp180MensajesPorCampo() {
        for (String campo : CAMPOS) {
            String etiqueta = MensajesIntegracion.etiqueta(campo);

            assertFalse(etiqueta.isEmpty(), campo);
            assertTrue(MensajesIntegracion.mensaje(CodigoError.CAMPO_OBLIGATORIO, campo).contains("«" + etiqueta + "»"),
                    campo);
            assertTrue(MensajesIntegracion.mensaje(CodigoError.CAMPO_NO_VALIDO, campo).contains("«" + etiqueta + "»"),
                    campo);
        }
        for (String sinEtiqueta : new String[] {null, "desconocido"}) {
            assertEquals("Falta un campo obligatorio.",
                    MensajesIntegracion.mensaje(CodigoError.CAMPO_OBLIGATORIO, sinEtiqueta), String.valueOf(sinEtiqueta));
            assertEquals("Hay un campo con un formato no válido.",
                    MensajesIntegracion.mensaje(CodigoError.CAMPO_NO_VALIDO, sinEtiqueta), String.valueOf(sinEtiqueta));
        }
    }

    @Test
    @DisplayName("CP-CU20-181: todos los valores de CodigoError → ningún mensaje es nulo ni vacío")
    void cp181TodosLosCodigosTienenMensaje() {
        for (CodigoError codigo : CodigoError.values()) {
            String mensaje = MensajesIntegracion.mensaje(codigo, null);

            assertNotNull(mensaje, codigo.name());
            assertFalse(mensaje.isBlank(), codigo.name());
        }
    }
}
