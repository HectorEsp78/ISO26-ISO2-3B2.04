package es.uclm.esi.iso2.servidor.estadisticasglobales;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.servidor.estadisticas.BaseDatosEstadisticas;
import es.uclm.esi.iso2.servidor.estadisticas.DatoSolicitudMedico;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasDAO;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas (DEC-052) de integración H2 sobre {@link UsoMedicosDAO} y {@link EstadisticasDAO}
 * (modo global {@code idMedico = null}) para CU21.
 */
class UsoMedicosDAOPruebasCU21Test {

    @Test
    @DisplayName("CP-CU21-69: límites exactos del periodo, citas canceladas ignoradas y solo lectura en H2 (RN-02, RN-04, RN-07)")
    void limitesCitasCanceladasYSoloLectura() throws SQLException {
        BaseDatosEstadisticas bd = new BaseDatosEstadisticas();
        // Fuera por 1 segundo antes de desde
        bd.solicitud(1, "medicoA", 1, "URGENTE", "2026-12-04 23:59:59", "PENDIENTE_DE_CITAR");
        // Justo en inicio de desde (00:00:00) con cita CANCELADA (no debe contar en EstadisticasDAO)
        bd.solicitud(2, "medicoB", 1, "PREFERENTE", "2026-12-05 00:00:00", "CANCELADA");
        bd.cita(10, 2, 1, 1, "2026-12-06 09:00:00", 30, "CANCELADA");
        // Justo en fin de hasta (23:59:59) con cita PROGRAMADA y prueba CANCELADA (prueba no debe contar)
        bd.solicitud(3, "medicoA", 1, "ORDINARIO", "2026-12-10 23:59:59", "CITADA");
        bd.cita(11, 3, 1, 1, "2026-12-12 10:00:00", 30, "PROGRAMADA");
        bd.prueba(3, "medicoA", "CANCELADA", null);
        // Fuera por 1 segundo después de hasta
        bd.solicitud(4, "medicoA", 1, "URGENTE", "2026-12-11 00:00:00", "PENDIENTE_DE_CITAR");

        int solicitudesAntes = bd.filas("solicitud");
        int citasAntes = bd.filas("cita");
        int pruebasAntes = bd.filas("prueba");

        LocalDate desde = LocalDate.of(2026, 12, 5);
        LocalDate hasta = LocalDate.of(2026, 12, 10);

        List<LineaUsoMedico> uso = new UsoMedicosDAO(bd.conexiones()).usoMedicos(desde, hasta, 1);
        List<DatoSolicitudMedico> datos = new EstadisticasDAO(bd.conexiones()).solicitudes(null, desde, hasta, 1);

        assertEquals(List.of(
                new LineaUsoMedico("medicoA", 0, 1, 0, 0),
                new LineaUsoMedico("medicoB", 0, 0, 0, 1)), uso);
        assertEquals(2, datos.size());
        assertEquals(1, datos.stream().filter(d -> d.idRecurso() != null).count());
        assertEquals(0, datos.stream().filter(d -> d.diaRealizacion() != null).count());

        assertEquals(solicitudesAntes, bd.filas("solicitud"));
        assertEquals(citasAntes, bd.filas("cita"));
        assertEquals(pruebasAntes, bd.filas("prueba"));
    }
}
