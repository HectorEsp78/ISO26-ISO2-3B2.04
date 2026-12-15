package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Textos de la pantalla de CU20. */
class MensajesYFormatosIntegracionTest {

    private static final SistemaExterno ACTIVO = new SistemaExterno(1, "HCE", TipoSistemaExterno.HCE,
            "https://hce.example", true, EstadoConexion.SIN_PROBAR, null);

    @Test
    @DisplayName("CP-CU20-69: formatos de tipo, estado, acción, conexión, fecha y ejemplo de dirección")
    void formatos() {
        assertEquals("RIS/PACS (DICOM)", FormatosIntegracion.tipo(TipoSistemaExterno.RIS_PACS));
        assertEquals("", FormatosIntegracion.tipo(null));
        assertEquals("Activo", FormatosIntegracion.estado(ACTIVO));
        assertEquals("Inactivo", FormatosIntegracion.estado(ACTIVO.conActivo(false)));
        assertEquals("Desactivar", FormatosIntegracion.accionEstado(ACTIVO));
        assertEquals("Activar", FormatosIntegracion.accionEstado(ACTIVO.conActivo(false)));
        assertEquals("Sin probar", FormatosIntegracion.conexion(EstadoConexion.SIN_PROBAR));
        assertEquals("Correcta", FormatosIntegracion.conexion(EstadoConexion.CORRECTA));
        assertEquals("Fallida", FormatosIntegracion.conexion(EstadoConexion.FALLIDA));
        assertEquals("—", FormatosIntegracion.ultimaPrueba(null));
        assertEquals("14/12/2026 09:05", FormatosIntegracion.ultimaPrueba(LocalDateTime.of(2026, 12, 14, 9, 5)));
        assertEquals("https://servidor/ruta", FormatosIntegracion.ejemploDireccion(null));
        assertTrue(FormatosIntegracion.ejemploDireccion(TipoSistemaExterno.HCE).startsWith("https://"));
        assertTrue(FormatosIntegracion.ejemploDireccion(TipoSistemaExterno.ADMISION).startsWith("mllp://"));
        assertTrue(FormatosIntegracion.ejemploDireccion(TipoSistemaExterno.RIS_PACS).startsWith("dicom://"));
    }

    @Test
    @DisplayName("CP-CU20-70: mensajes de error con la etiqueta del campo y lo que se espera")
    void mensajes() {
        assertEquals("Falta el campo obligatorio «Nombre».",
                MensajesIntegracion.mensaje(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_NOMBRE));
        assertEquals("Falta un campo obligatorio.", MensajesIntegracion.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.", MensajesIntegracion.mensaje(CodigoError.CAMPO_NO_VALIDO, "otro"));
        assertTrue(MensajesIntegracion.mensaje(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION)
                .startsWith("El campo «Dirección» no es válido: debe ser una dirección sin espacios"));
        for (String campo : new String[] {ProtocoloIntegracion.CAMPO_ID, ProtocoloIntegracion.CAMPO_NOMBRE,
                ProtocoloIntegracion.CAMPO_TIPO, ProtocoloIntegracion.CAMPO_ACTIVO, "otro", null}) {
            assertTrue(MensajesIntegracion.formatoEsperado(campo).length() > 0, String.valueOf(campo));
        }
        assertEquals("Estado", MensajesIntegracion.etiqueta(ProtocoloIntegracion.CAMPO_ACTIVO));
        assertEquals("Sistema", MensajesIntegracion.etiqueta(ProtocoloIntegracion.CAMPO_ID));
        assertEquals("Tipo", MensajesIntegracion.etiqueta(ProtocoloIntegracion.CAMPO_TIPO));
        assertEquals("", MensajesIntegracion.etiqueta(null));
        assertTrue(MensajesIntegracion.mensaje(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null).contains("ya no existe"));
        assertTrue(MensajesIntegracion.mensaje(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null).contains("ese nombre"));
        assertTrue(MensajesIntegracion.mensaje(CodigoError.SISTEMA_EXTERNO_INACTIVO, null).contains("Actívalo"));
        assertTrue(MensajesIntegracion.mensaje(CodigoError.SIN_CONEXION, null).length() > 0);
    }

    @Test
    @DisplayName("CP-CU20-71: el mensaje de la prueba dice si ha ido bien y añade lo que ha respondido el sistema")
    void resultadoPrueba() {
        assertEquals("Conexión correcta. Responde.", MensajesIntegracion.resultadoPrueba(true, "Responde."));
        assertEquals("La conexión ha fallado. No responde.", MensajesIntegracion.resultadoPrueba(false, "No responde."));
        assertEquals("Conexión correcta.", MensajesIntegracion.resultadoPrueba(true, " "));
        assertEquals("La conexión ha fallado.", MensajesIntegracion.resultadoPrueba(false, null));
    }
}
