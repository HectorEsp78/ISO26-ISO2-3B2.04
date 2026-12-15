package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): validación de los filtros (RN-08, FA-02). */
class ValidadorAuditoriaPruebasCU19Test {

    private LocalDate desde;

    @BeforeEach
    void preparar() {
        desde = LocalDate.of(2026, 12, 10);
    }

    private static FiltroAuditoria filtro(LocalDate desde, LocalDate hasta, String usuario) {
        return new FiltroAuditoria(desde, hasta, usuario, "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    @Test
    @DisplayName("CP-CU19-61: hasta igual que desde y un usuario de 20 caracteres son válidos")
    void limitesValidos() {
        // Preparar
        FiltroAuditoria filtro = filtro(desde, desde, "u".repeat(20));
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorAuditoria.validarFiltros(filtro);
        // Comprobar
        assertTrue(error.isEmpty());
    }

    @Test
    @DisplayName("CP-CU19-62: hasta un día antes que desde no es válido")
    void hastaUnDiaAntes() {
        // Preparar
        FiltroAuditoria filtro = filtro(desde, desde.minusDays(1), "");
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorAuditoria.validarFiltros(filtro);
        // Comprobar
        assertEquals(Optional.of(new ErrorCampo("hasta", CodigoError.CAMPO_NO_VALIDO)), error);
    }

    @Test
    @DisplayName("CP-CU19-63: un usuario de 21 caracteres no es válido")
    void usuarioDe21Caracteres() {
        // Preparar
        FiltroAuditoria filtro = filtro(desde, desde, "u".repeat(21));
        // Ejecutar
        Optional<ErrorCampo> error = ValidadorAuditoria.validarFiltros(filtro);
        // Comprobar
        assertEquals(Optional.of(new ErrorCampo("usuario", CodigoError.CAMPO_NO_VALIDO)), error);
    }

    @Test
    @DisplayName("CP-CU19-64: el periodo por defecto son los 30 días anteriores, también en un año bisiesto")
    void periodoPorDefectoEnBisiesto() {
        // Preparar
        LocalDate hoy = LocalDate.of(2028, 3, 1);
        // Ejecutar
        FiltroAuditoria filtro = ValidadorAuditoria.porDefecto(hoy);
        // Comprobar
        assertAll(
                () -> assertEquals(LocalDate.of(2028, 1, 31), filtro.desde()),
                () -> assertEquals(hoy, filtro.hasta()),
                () -> assertEquals(TipoAuditoria.ACTIVIDADES, filtro.tipo()));
    }

    private Optional<ErrorCampo> validar(String operacion, String modulo) {
        return ValidadorAuditoria.validarFiltros(new FiltroAuditoria(desde, desde, "", operacion, modulo, "", null,
                TipoAuditoria.ACTIVIDADES));
    }

    @Test
    @DisplayName("CP-CU19-117: se puede filtrar por una operación auditada, por una de CU19 y por los módulos 1 a 24")
    void operacionesYModulosQueExisten() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(validar("ALTA_PACIENTE", "").isEmpty()),
                () -> assertTrue(validar("OBTENER_EVENTO", "").isEmpty()),
                () -> assertTrue(validar("", "CU01").isEmpty()),
                () -> assertTrue(validar("", "CU24").isEmpty()));
    }

    @Test
    @DisplayName("CP-CU19-118: una operación que no existe y los módulos CU00 y CU25 señalan operacion (FA-03)")
    void operacionesYModulosQueNoExisten() {
        // Preparar
        Optional<ErrorCampo> error = Optional.of(new ErrorCampo("operacion", CodigoError.CAMPO_NO_VALIDO));
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(error, validar("NO_EXISTE", "")),
                () -> assertEquals(error, validar("", "CU00")),
                () -> assertEquals(error, validar("", "CU25")));
    }
}
