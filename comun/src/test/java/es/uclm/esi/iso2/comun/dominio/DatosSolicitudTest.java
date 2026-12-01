package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class DatosSolicitudTest {

    static DatosSolicitud valida() {
        return new DatosSolicitud("12345678Z", 2, "Dolor abdominal", "Descartar apendicitis",
                Prioridad.URGENTE);
    }

    @Test
    void accesoALosCampos() {
        DatosSolicitud d = valida();
        assertEquals("12345678Z", d.dniPaciente());
        assertEquals(2, d.idTipoPrueba());
        assertEquals("Dolor abdominal", d.indicacionClinica());
        assertEquals("Descartar apendicitis", d.justificacion());
        assertEquals(Prioridad.URGENTE, d.prioridad());
    }

    @Test
    void igualdadYHashCode() {
        assertEquals(valida(), valida());
        assertEquals(valida().hashCode(), valida().hashCode());
    }

    @Test
    void cadaCampoParticipaEnLaIgualdad() {
        DatosSolicitud base = valida();
        assertNotEquals(base, new DatosSolicitud("X1234567L", base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad()));
        assertNotEquals(base, new DatosSolicitud(base.dniPaciente(), 3,
                base.indicacionClinica(), base.justificacion(), base.prioridad()));
        assertNotEquals(base, new DatosSolicitud(base.dniPaciente(), base.idTipoPrueba(),
                "Otra indicación", base.justificacion(), base.prioridad()));
        assertNotEquals(base, new DatosSolicitud(base.dniPaciente(), base.idTipoPrueba(),
                base.indicacionClinica(), "Otra justificación", base.prioridad()));
        assertNotEquals(base, new DatosSolicitud(base.dniPaciente(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), Prioridad.ORDINARIO));
    }
}
