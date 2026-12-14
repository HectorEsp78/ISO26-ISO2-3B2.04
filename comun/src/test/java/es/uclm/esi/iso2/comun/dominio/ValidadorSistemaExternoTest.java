package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Reglas de los datos de un sistema externo de CU20 (DEC-153): clases de equivalencia y valores límite. */
class ValidadorSistemaExternoTest {

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }

    @Test
    @DisplayName("CP-CU20-01: el identificador es obligatorio")
    void id() {
        assertEquals(error(ProtocoloIntegracion.CAMPO_ID, CodigoError.CAMPO_OBLIGATORIO),
                ValidadorSistemaExterno.validarId(null));
        assertTrue(ValidadorSistemaExterno.validarId(3).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("CP-CU20-02: nombre vacío o solo espacios → CAMPO_OBLIGATORIO")
    void nombreVacio(String nombre) {
        assertEquals(error(ProtocoloIntegracion.CAMPO_NOMBRE, CodigoError.CAMPO_OBLIGATORIO),
                ValidadorSistemaExterno.validarNombre(nombre));
    }

    @Test
    @DisplayName("CP-CU20-03: nombre de 1 y de 100 caracteres válido; de 101, no (sin contar espacios de los extremos)")
    void nombreLimites() {
        assertTrue(ValidadorSistemaExterno.validarNombre("A").isEmpty());
        assertTrue(ValidadorSistemaExterno.validarNombre("  " + "a".repeat(100) + "  ").isEmpty());
        assertEquals(error(ProtocoloIntegracion.CAMPO_NOMBRE, CodigoError.CAMPO_NO_VALIDO),
                ValidadorSistemaExterno.validarNombre("a".repeat(101)));
    }

    @Test
    @DisplayName("CP-CU20-04: el tipo es obligatorio")
    void tipo() {
        assertEquals(error(ProtocoloIntegracion.CAMPO_TIPO, CodigoError.CAMPO_OBLIGATORIO),
                ValidadorSistemaExterno.validarTipo(null));
        assertTrue(ValidadorSistemaExterno.validarTipo(TipoSistemaExterno.HCE).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("CP-CU20-05: dirección vacía → CAMPO_OBLIGATORIO")
    void direccionVacia(String direccion) {
        assertEquals(error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_OBLIGATORIO),
                ValidadorSistemaExterno.validarDireccion(direccion, TipoSistemaExterno.HCE));
    }

    @ParameterizedTest
    @CsvSource({
        "HCE, https://hce.example/fhir",
        "HCE, http://10.0.0.5:8080/fhir",
        "HCE, HTTPS://HCE.EXAMPLE",
        "ADMISION, mllp://admision.example:2575",
        "ADMISION, https://admision.example/adt",
        "RIS_PACS, dicom://pacs.example:104",
        "RIS_PACS, https://pacs.example/dicomweb"
    })
    @DisplayName("CP-CU20-06: direcciones con un esquema que admite su tipo son válidas")
    void direccionValida(TipoSistemaExterno tipo, String direccion) {
        assertTrue(ValidadorSistemaExterno.validarDireccion(direccion, tipo).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
        "HCE, mllp://hce.example:2575",
        "HCE, dicom://hce.example",
        "ADMISION, dicom://admision.example",
        "RIS_PACS, mllp://pacs.example",
        "HCE, ftp://hce.example",
        "HCE, hce.example/fhir",
        "HCE, https://",
        "HCE, https:///fhir",
        "HCE, https://hce example/fhir",
        "HCE, https://hce.example/a b",
        "HCE, https://hce.example/%zz"
    })
    @DisplayName("CP-CU20-07: esquema que no admite el tipo, sin esquema, sin servidor, con espacios o mal escrita → CAMPO_NO_VALIDO")
    void direccionNoValida(TipoSistemaExterno tipo, String direccion) {
        assertEquals(error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_NO_VALIDO),
                ValidadorSistemaExterno.validarDireccion(direccion, tipo));
    }

    @Test
    @DisplayName("CP-CU20-08: dirección de 255 caracteres válida; de 256, no")
    void direccionLimites() {
        String base = "https://hce.example/";
        assertTrue(ValidadorSistemaExterno.validarDireccion(base + "a".repeat(255 - base.length()),
                TipoSistemaExterno.HCE).isEmpty());
        assertEquals(error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_NO_VALIDO),
                ValidadorSistemaExterno.validarDireccion(base + "a".repeat(256 - base.length()), TipoSistemaExterno.HCE));
    }

    @Test
    @DisplayName("CP-CU20-09: sin tipo solo se comprueba la forma de la dirección")
    void direccionSinTipo() {
        assertTrue(ValidadorSistemaExterno.validarDireccion("dicom://pacs.example", null).isEmpty());
        assertFalse(ValidadorSistemaExterno.validarDireccion("pacs", null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU20-10: validarDatos devuelve el primer error en el orden nombre, tipo, dirección")
    void ordenDeValidacion() {
        assertEquals(ProtocoloIntegracion.CAMPO_NOMBRE,
                ValidadorSistemaExterno.validarDatos("", null, "").orElseThrow().campo());
        assertEquals(ProtocoloIntegracion.CAMPO_TIPO,
                ValidadorSistemaExterno.validarDatos("HCE", null, "").orElseThrow().campo());
        assertEquals(ProtocoloIntegracion.CAMPO_DIRECCION,
                ValidadorSistemaExterno.validarDatos("HCE", TipoSistemaExterno.HCE, "").orElseThrow().campo());
        assertTrue(ValidadorSistemaExterno.validarDatos("HCE", TipoSistemaExterno.HCE, "https://hce.example").isEmpty());
    }

    @Test
    @DisplayName("CP-CU20-11: cada tipo tiene su descripción, su estándar y sus esquemas")
    void tipos() {
        assertEquals("Historia clínica electrónica", TipoSistemaExterno.HCE.descripcion());
        assertEquals("HL7 FHIR", TipoSistemaExterno.HCE.estandar());
        assertEquals("HL7 v2 ADT", TipoSistemaExterno.ADMISION.estandar());
        assertEquals("DICOM", TipoSistemaExterno.RIS_PACS.estandar());
        assertTrue(TipoSistemaExterno.RIS_PACS.admiteEsquema("dicom"));
        assertFalse(TipoSistemaExterno.HCE.admiteEsquema("dicom"));
        assertFalse(TipoSistemaExterno.HCE.admiteEsquema(null));
    }

    @Test
    @DisplayName("CP-CU20-12: copias del sistema con otro estado y con el resultado de una prueba")
    void copiasDelSistema() {
        SistemaExterno s = new SistemaExterno(1, "HCE", TipoSistemaExterno.HCE, "https://hce.example", true,
                EstadoConexion.SIN_PROBAR, null);
        assertFalse(s.conActivo(false).activo());
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 14, 22, 30);
        SistemaExterno probado = s.conPrueba(EstadoConexion.CORRECTA, ahora);
        assertEquals(EstadoConexion.CORRECTA, probado.estadoConexion());
        assertEquals(ahora, probado.ultimaPrueba());
        assertTrue(new PruebaConexion(probado, "ok").correcta());
        assertFalse(new PruebaConexion(s, "sin probar").correcta());
        assertNull(s.ultimaPrueba());
    }
}
