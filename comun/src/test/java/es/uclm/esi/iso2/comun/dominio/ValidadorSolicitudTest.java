package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class ValidadorSolicitudTest {

    private final ValidadorSolicitud validador = new ValidadorSolicitud();

    private static DatosSolicitud datos() {
        return new DatosSolicitud("12345678Z", 2, "Dolor abdominal", "Descartar apendicitis",
                Prioridad.URGENTE);
    }

    @Test
    void datosValidos() {
        assertEquals(Optional.empty(), validador.validar("medico1", datos()));
    }

    @Test
    void normalizaDniYTextos() {
        assertEquals("", validador.normalizar((String) null));
        DatosSolicitud d = validador.normalizar(new DatosSolicitud(" 12345678z ", 2, "  Dolor  ",
                " Justificación ", Prioridad.ORDINARIO));
        assertEquals("12345678Z", d.dniPaciente());
        assertEquals("Dolor", d.indicacionClinica());
        assertEquals("Justificación", d.justificacion());
        assertEquals(Prioridad.ORDINARIO, d.prioridad());
        assertEquals(2, d.idTipoPrueba());
    }

    @Test
    void medicoObligatorioYLongitud() {
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_MEDICO, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("  ", datos()).orElseThrow());
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_MEDICO, CodigoError.CAMPO_NO_VALIDO),
                validador.validar("m".repeat(21), datos()).orElseThrow());
        assertEquals(Optional.empty(), validador.validar("m".repeat(20), datos()));
    }

    @Test
    void dniObligatorioYFormato() {
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("medico1",
                        new DatosSolicitud(null, 2, "x", "y", Prioridad.URGENTE)).orElseThrow());
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_NO_VALIDO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678A", 2, "x", "y", Prioridad.URGENTE)).orElseThrow());
    }

    @Test
    void tipoObligatorioYPositivo() {
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", 0, "x", "y", Prioridad.URGENTE)).orElseThrow());
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_NO_VALIDO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", -1, "x", "y", Prioridad.URGENTE)).orElseThrow());
    }

    @Test
    void indicacionYJustificacionObligatoriasYLongitud() {
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", 2, "  ", "y", Prioridad.URGENTE)).orElseThrow());
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_JUSTIFICACION, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", 2, "x", "  ", Prioridad.URGENTE)).orElseThrow());
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_INDICACION, CodigoError.CAMPO_NO_VALIDO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", 2, "x".repeat(501), "y", Prioridad.URGENTE))
                        .orElseThrow());
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_JUSTIFICACION, CodigoError.CAMPO_NO_VALIDO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", 2, "x", "y".repeat(501), Prioridad.URGENTE))
                        .orElseThrow());
        assertEquals(Optional.empty(), validador.validar("medico1", new DatosSolicitud("12345678Z", 2,
                "x".repeat(500), "y".repeat(500), Prioridad.URGENTE)));
    }

    @Test
    void prioridadObligatoria() {
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_PRIORIDAD, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("medico1",
                        new DatosSolicitud("12345678Z", 2, "x", "y", null)).orElseThrow());
    }

    @Test
    void devuelveElPrimerErrorEnOrden() {
        DatosSolicitud d = new DatosSolicitud("", 0, "", "", null);
        assertEquals(new ErrorCampo(ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO),
                validador.validar("", d).orElseThrow());
    }
}
