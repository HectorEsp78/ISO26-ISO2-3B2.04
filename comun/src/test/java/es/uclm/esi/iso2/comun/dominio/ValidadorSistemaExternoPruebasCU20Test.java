package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.util.Optional;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link ValidadorSistemaExterno}: límites de longitud, texto
 * con espacios y formas de la dirección, cada caso inválido aislado con el resto de datos correctos.
 * Complementan a {@code ValidadorSistemaExternoTest} (CP-CU20-01 a 12), que no se modifica.
 */
class ValidadorSistemaExternoPruebasCU20Test {

    private static final String NOMBRE = "Historia clínica";
    private static final String DIRECCION_HCE = "https://hce.example/fhir";

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }

    /** Dirección https válida de exactamente {@code longitud} caracteres (el resto va en la ruta). */
    private static String direccionDeLongitud(int longitud) {
        String base = "https://h.example/";
        return base + "p".repeat(longitud - base.length());
    }

    @Test
    @DisplayName("CP-CU20-79: HCE con dirección https con puerto, ruta, consulta y fragmento → sin error")
    void cp79HceConDireccionCompleta() {
        assertEquals(Optional.empty(), ValidadorSistemaExterno.validarDatos("Historia clínica",
                TipoSistemaExterno.HCE, "https://hce.hospital.example:8443/fhir?v=4#r"));
    }

    @Test
    @DisplayName("CP-CU20-80: nombre de 1 carácter, ADMISION con mllp y dirección IPv4 → sin error")
    void cp80NombreDeUnCaracterYMllpConIpv4() {
        assertEquals(Optional.empty(),
                ValidadorSistemaExterno.validarDatos("A", TipoSistemaExterno.ADMISION, "mllp://10.0.0.5:2575"));
    }

    @Test
    @DisplayName("CP-CU20-81: nombre de 100 caracteres, RIS_PACS con dicom y dirección IPv6 → sin error")
    void cp81NombreDeCienCaracteresYDicomConIpv6() {
        assertEquals(Optional.empty(), ValidadorSistemaExterno.validarDatos("n".repeat(100),
                TipoSistemaExterno.RIS_PACS, "dicom://[::1]:104"));
    }

    @Test
    @DisplayName("CP-CU20-82: 100 y 255 caracteres con espacios y tabuladores en los extremos → sin error")
    void cp82LongitudesMaximasSinContarLosExtremos() {
        String nombre = "\t " + "n".repeat(100) + " \t";
        String direccion = "  " + direccionDeLongitud(255) + "\t";

        assertEquals(255, direccion.strip().length());
        assertEquals(Optional.empty(), ValidadorSistemaExterno.validarDatos(nombre, TipoSistemaExterno.HCE, direccion));
    }

    @Test
    @DisplayName("CP-CU20-83: nombre con «;» y «\\», ADMISION con esquema en mayúsculas → sin error")
    void cp83NombreConSeparadoresYEsquemaEnMayusculas() {
        assertEquals(Optional.empty(), ValidadorSistemaExterno.validarDatos("PACS; norte \\ Ñandú",
                TipoSistemaExterno.ADMISION, "HTTPS://Admision.Example"));
    }

    @Test
    @DisplayName("CP-CU20-84: nombre «x», RIS_PACS con http://localhost sin puerto ni ruta → sin error")
    void cp84DireccionSinPuertoNiRuta() {
        assertEquals(Optional.empty(),
                ValidadorSistemaExterno.validarDatos("x", TipoSistemaExterno.RIS_PACS, "http://localhost"));
    }

    @Test
    @DisplayName("CP-CU20-85: nombre solo con tabulador, espacio y salto de línea → CAMPO_OBLIGATORIO · nombre")
    void cp85NombreSoloConBlancos() {
        assertEquals(error(ProtocoloIntegracion.CAMPO_NOMBRE, CodigoError.CAMPO_OBLIGATORIO),
                ValidadorSistemaExterno.validarDatos("\t \n", TipoSistemaExterno.HCE, DIRECCION_HCE));
    }

    @Test
    @DisplayName("CP-CU20-86: nombre de 101 caracteres → CAMPO_NO_VALIDO · nombre")
    void cp86NombreDeCientoUnCaracteres() {
        assertEquals(error(ProtocoloIntegracion.CAMPO_NOMBRE, CodigoError.CAMPO_NO_VALIDO),
                ValidadorSistemaExterno.validarDatos("ñ".repeat(101), TipoSistemaExterno.HCE, DIRECCION_HCE));
    }

    @Test
    @DisplayName("CP-CU20-87: dirección con puerto no numérico → CAMPO_NO_VALIDO · direccion")
    void cp87PuertoNoNumerico() {
        assertDireccionNoValida(TipoSistemaExterno.HCE, "https://hce.example:abc/");
    }

    @Test
    @DisplayName("CP-CU20-88: dirección con guion bajo en el servidor → CAMPO_NO_VALIDO · direccion")
    void cp88GuionBajoEnElServidor() {
        assertDireccionNoValida(TipoSistemaExterno.HCE, "https://hce_1.example/x");
    }

    @Test
    @DisplayName("CP-CU20-89: dirección con una sola barra tras el esquema → CAMPO_NO_VALIDO · direccion")
    void cp89UnaSolaBarra() {
        assertDireccionNoValida(TipoSistemaExterno.HCE, "https:/hce.example");
    }

    @Test
    @DisplayName("CP-CU20-90: dirección sin esquema → CAMPO_NO_VALIDO · direccion")
    void cp90SinEsquema() {
        assertDireccionNoValida(TipoSistemaExterno.HCE, "//hce.example");
    }

    @Test
    @DisplayName("CP-CU20-91: dirección con un tabulador en medio → CAMPO_NO_VALIDO · direccion")
    void cp91TabuladorInterior() {
        assertDireccionNoValida(TipoSistemaExterno.HCE, "https://hce.example/a\tb");
    }

    @Test
    @DisplayName("CP-CU20-92 a 95: esquema que el tipo no admite (7 combinaciones) → CAMPO_NO_VALIDO · direccion")
    void cp92a95EsquemaNoAdmitidoPorElTipo() {
        assertDireccionNoValida(TipoSistemaExterno.HCE, "mllp://h.example:2575");
        assertDireccionNoValida(TipoSistemaExterno.HCE, "dicom://h.example:104");
        assertDireccionNoValida(TipoSistemaExterno.HCE, "ftp://h.example");
        assertDireccionNoValida(TipoSistemaExterno.ADMISION, "dicom://h.example:104");
        assertDireccionNoValida(TipoSistemaExterno.ADMISION, "ftp://h.example");
        assertDireccionNoValida(TipoSistemaExterno.RIS_PACS, "mllp://h.example:2575");
        assertDireccionNoValida(TipoSistemaExterno.RIS_PACS, "ftp://h.example");
    }

    private static void assertDireccionNoValida(TipoSistemaExterno tipo, String direccion) {
        assertEquals(error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_NO_VALIDO),
                ValidadorSistemaExterno.validarDireccion(direccion, tipo), tipo + " · " + direccion);
        assertEquals(error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_NO_VALIDO),
                ValidadorSistemaExterno.validarDatos(NOMBRE, tipo, direccion), tipo + " · " + direccion);
    }
}
