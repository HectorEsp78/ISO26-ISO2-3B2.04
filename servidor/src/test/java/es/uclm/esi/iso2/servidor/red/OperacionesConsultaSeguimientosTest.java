package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.CitaProximaRevision;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;
import es.uclm.esi.iso2.servidor.seguimientos.ConsultaSeguimientosException;
import es.uclm.esi.iso2.servidor.seguimientos.IConsultaSeguimientosService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OperacionesConsultaSeguimientosTest {

    private static final String DNI = "12345678Z";
    private static final PrescripcionSeguimiento PRESCRIPCION = new PrescripcionSeguimiento(1L, DNI,
            "medico1", 1, "Indicación", "Justificación", Prioridad.PREFERENTE, 6,
            UnidadPeriodicidad.MESES, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 7, 1), null, 4, 2,
            LocalDateTime.of(2026, 1, 1, 10, 0), EstadoSeguimiento.ACTIVO, null, null);
    private static final Cita CITA = new Cita(5L, DNI, 1, 2, LocalDateTime.of(2026, 7, 1, 9, 0), 30,
            EstadoCita.PROGRAMADA, "");
    private static final RevisionSeguimiento REVISION = new RevisionSeguimiento(
            new CicloSeguimiento(1L, 2, LocalDate.of(2026, 7, 1), 10L,
                    LocalDateTime.of(2026, 1, 1, 10, 0)), EstadoSolicitud.CITADA, CITA, "Sala 1");
    private static final SeguimientoPaciente SEGUIMIENTO = new SeguimientoPaciente(PRESCRIPCION,
            "TAC craneal", LocalDate.of(2026, 7, 1), LocalDate.of(2026, 6, 15),
            EstadoRevisionSeguimiento.CON_CITA,
            new CitaProximaRevision(5L, LocalDateTime.of(2026, 7, 1, 9, 0), 2, "Sala 1"));

    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesConsultaSeguimientos.registrar(manejador, new IConsultaSeguimientosService() {
            @Override
            public List<SeguimientoPaciente> listar(String dniPaciente) {
                if (dniPaciente.equals("00000000T")) {
                    throw new ConsultaSeguimientosException(CodigoError.CAMPO_OBLIGATORIO, "dni");
                }
                return List.of(SEGUIMIENTO);
            }

            @Override
            public DetalleSeguimientoPaciente obtener(String dniPaciente, long idSeguimiento) {
                return new DetalleSeguimientoPaciente(SEGUIMIENTO, List.of(REVISION));
            }
        });
    }

    @Test
    @DisplayName("CP-CU05-38/39: listado y detalle correctos -> OK con sus campos")
    void peticionesCorrectas() {
        String listado = manejador.atender("CONSULTAR_SEGUIMIENTOS_PACIENTE;" + DNI);
        assertTrue(listado.startsWith("OK;1;1;TAC craneal;PREFERENTE;"));
        String detalle = manejador.atender("OBTENER_SEGUIMIENTO_PACIENTE;" + DNI + ";1");
        assertTrue(detalle.startsWith("OK;1;TAC craneal;"));
    }

    @Test
    @DisplayName("CP-CU05-40/41: error de negocio -> ERROR;<código>[;<campo>]")
    void erroresDeNegocio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;dni",
                manejador.atender("CONSULTAR_SEGUIMIENTOS_PACIENTE;00000000T"));
    }

    @Test
    @DisplayName("CP-CU05-42/43: argumentos incorrectos o id no numérico")
    void peticionesMalFormadas() {
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("CONSULTAR_SEGUIMIENTOS_PACIENTE"));
        assertEquals("ERROR;PETICION_NO_VALIDA",
                manejador.atender("OBTENER_SEGUIMIENTO_PACIENTE;" + DNI + ";1;2"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSeguimiento",
                manejador.atender("OBTENER_SEGUIMIENTO_PACIENTE;" + DNI + "; "));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSeguimiento",
                manejador.atender("OBTENER_SEGUIMIENTO_PACIENTE;" + DNI + ";abc"));
    }
}
