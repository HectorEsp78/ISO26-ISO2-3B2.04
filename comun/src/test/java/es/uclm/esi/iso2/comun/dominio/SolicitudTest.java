package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class SolicitudTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 27, 10, 30);

    static Solicitud valida() {
        return new Solicitud(1L, "12345678Z", "medico1", 2, "Dolor abdominal",
                "Descartar apendicitis", Prioridad.URGENTE, FECHA,
                EstadoSolicitud.PENDIENTE_DE_CITAR, null);
    }

    @Test
    void accesoALosCampos() {
        Solicitud s = valida();
        assertEquals(1L, s.id());
        assertEquals("12345678Z", s.dniPaciente());
        assertEquals("medico1", s.idMedico());
        assertEquals(2, s.idTipoPrueba());
        assertEquals("Dolor abdominal", s.indicacionClinica());
        assertEquals("Descartar apendicitis", s.justificacion());
        assertEquals(Prioridad.URGENTE, s.prioridad());
        assertEquals(FECHA, s.fechaSolicitud());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, s.estado());
        assertNull(s.idCita());
    }

    @Test
    void conCitaAsignada() {
        Solicitud s = new Solicitud(1L, "12345678Z", "medico1", 2, "Dolor abdominal",
                "Descartar apendicitis", Prioridad.URGENTE, FECHA,
                EstadoSolicitud.CITADA, 99L);
        assertEquals(99L, s.idCita());
    }

    @Test
    void igualdadYHashCode() {
        assertEquals(valida(), valida());
        assertEquals(valida().hashCode(), valida().hashCode());
    }

    @Test
    void cadaCampoParticipaEnLaIgualdad() {
        Solicitud base = valida();
        assertNotEquals(base, new Solicitud(2L, base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), "X1234567L", base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), "medico2", base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), 3,
                base.indicacionClinica(), base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                "Otra indicación", base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), "Otra justificación", base.prioridad(), base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), Prioridad.ORDINARIO, base.fechaSolicitud(),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad(), FECHA.plusDays(1),
                base.estado(), base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                EstadoSolicitud.CITADA, base.idCita()));
        assertNotEquals(base, new Solicitud(base.id(), base.dniPaciente(), base.idMedico(), base.idTipoPrueba(),
                base.indicacionClinica(), base.justificacion(), base.prioridad(), base.fechaSolicitud(),
                base.estado(), 7L));
    }
}
