package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.util.Optional;

import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU06 (DEC-096) sobre {@link ValidadorSolicitud}: un caso de prueba por
 * identificador {@code CP-CU06-nn} del plan, con una sola entrada inválida cada vez.
 */
class ValidadorSolicitudPruebasCU06Test {

    private static final String MEDICO = "dr.garcia";
    private static final String DNI = "12345678Z";

    private final ValidadorSolicitud validador = new ValidadorSolicitud();

    private static DatosSolicitud datos(String dni, int tipo, String indicacion, String justificacion,
            Prioridad prioridad) {
        return new DatosSolicitud(dni, tipo, indicacion, justificacion, prioridad);
    }

    private static DatosSolicitud validos() {
        return datos(DNI, 1, "Dolor torácico", "Descartar neumonía", Prioridad.ORDINARIO);
    }

    private void assertError(Optional<ErrorCampo> error, String campo, CodigoError codigo) {
        assertTrue(error.isPresent(), "Se esperaba el error " + codigo + " en " + campo);
        assertEquals(campo, error.get().campo());
        assertEquals(codigo, error.get().codigo());
    }

    private static String texto(int longitud) {
        return "a".repeat(longitud);
    }

    @Test
    void cp01SolicitudValida() {
        assertTrue(validador.validar(MEDICO, validos()).isEmpty());
    }

    @Test
    void cp02PrioridadUrgenteSeAcepta() {
        assertTrue(validador.validar(MEDICO, datos(DNI, 1, "x", "y", Prioridad.URGENTE)).isEmpty());
    }

    @Test
    void cp03PrioridadPreferenteSeAcepta() {
        assertTrue(validador.validar(MEDICO, datos(DNI, 1, "x", "y", Prioridad.PREFERENTE)).isEmpty());
    }

    @Test
    void cp04PrioridadNulaEsObligatoria() {
        assertError(validador.validar(MEDICO, datos(DNI, 1, "x", "y", null)),
                ProtocoloSolicitudes.CAMPO_PRIORIDAD, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    void cp05DniVacio() {
        assertError(validador.validar(MEDICO, datos("", 1, "x", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos("   ", 1, "x", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos(null, 1, "x", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    void cp06DniConFormatoOLetraIncorrectos() {
        for (String dni : new String[] {"1234", "12345678A", "ABCDEFGHI", "123456789Z"}) {
            assertError(validador.validar(MEDICO, datos(dni, 1, "x", "y", Prioridad.URGENTE)),
                    ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_NO_VALIDO);
        }
    }

    @Test
    void cp06bNieValidoSeAcepta() {
        assertTrue(validador.validar(MEDICO, datos("X1234567L", 1, "x", "y", Prioridad.URGENTE)).isEmpty());
    }

    @Test
    void cp09TipoNoInformado() {
        assertError(validador.validar(MEDICO, datos(DNI, 0, "x", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    void cp10TipoNegativo() {
        assertError(validador.validar(MEDICO, datos(DNI, -1, "x", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    void cp13IndicacionVacia() {
        assertError(validador.validar(MEDICO, datos(DNI, 1, "", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos(DNI, 1, null, "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    void cp14IndicacionSoloEspacios() {
        assertError(validador.validar(MEDICO, datos(DNI, 1, "   \t ", "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    void cp15IndicacionDe500CaracteresSeAcepta() {
        assertTrue(validador.validar(MEDICO, datos(DNI, 1, texto(500), "y", Prioridad.URGENTE)).isEmpty());
    }

    @Test
    void cp16IndicacionDe501CaracteresSeRechaza() {
        assertError(validador.validar(MEDICO, datos(DNI, 1, texto(501), "y", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    void cp17JustificacionVaciaOSoloEspacios() {
        assertError(validador.validar(MEDICO, datos(DNI, 1, "x", "", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_JUSTIFICACION, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos(DNI, 1, "x", "    ", Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_JUSTIFICACION, CodigoError.CAMPO_OBLIGATORIO);
    }

    @Test
    void cp18JustificacionFronteras500Y501() {
        assertTrue(validador.validar(MEDICO, datos(DNI, 1, "x", texto(500), Prioridad.URGENTE)).isEmpty());
        assertError(validador.validar(MEDICO, datos(DNI, 1, "x", texto(501), Prioridad.URGENTE)),
                ProtocoloSolicitudes.CAMPO_JUSTIFICACION, CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    void cp19MedicoVacioOExcedeLaLongitud() {
        assertError(validador.validar("", validos()), ProtocoloSolicitudes.CAMPO_MEDICO,
                CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(null, validos()), ProtocoloSolicitudes.CAMPO_MEDICO,
                CodigoError.CAMPO_OBLIGATORIO);
        assertTrue(validador.validar(texto(20), validos()).isEmpty());
        assertError(validador.validar(texto(21), validos()), ProtocoloSolicitudes.CAMPO_MEDICO,
                CodigoError.CAMPO_NO_VALIDO);
    }

    @Test
    void cp20NormalizarQuitaEspaciosYNormalizaElDni() {
        DatosSolicitud n = validador.normalizar(
                datos(" 12345678z ", 2, "  Dolor  ", "  Motivo\t", Prioridad.PREFERENTE));

        assertEquals(DNI, n.dniPaciente());
        assertEquals("Dolor", n.indicacionClinica());
        assertEquals("Motivo", n.justificacion());
        assertEquals(2, n.idTipoPrueba());
        assertEquals(Prioridad.PREFERENTE, n.prioridad());
    }

    @Test
    void cp20bTextoDe500ConEspaciosAlrededorSeAceptaTrasRecortar() {
        assertTrue(validador.validar(MEDICO,
                datos(DNI, 1, "  " + texto(500) + "  ", "y", Prioridad.URGENTE)).isEmpty());
    }

    @Test
    void cp22ConVariosErroresSaleElPrimeroSegunElOrden() {
        // DNI, tipo, indicación, justificación y prioridad inválidos a la vez: manda el DNI.
        assertError(validador.validar(MEDICO, datos("", 0, "", "", null)),
                ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO);
        // Sin DNI inválido, manda el tipo; después la indicación, la justificación y la prioridad.
        assertError(validador.validar(MEDICO, datos(DNI, 0, "", "", null)),
                ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos(DNI, 1, "", "", null)),
                ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos(DNI, 1, "x", "", null)),
                ProtocoloSolicitudes.CAMPO_JUSTIFICACION, CodigoError.CAMPO_OBLIGATORIO);
        assertError(validador.validar(MEDICO, datos(DNI, 1, "x", "y", null)),
                ProtocoloSolicitudes.CAMPO_PRIORIDAD, CodigoError.CAMPO_OBLIGATORIO);
    }
}
