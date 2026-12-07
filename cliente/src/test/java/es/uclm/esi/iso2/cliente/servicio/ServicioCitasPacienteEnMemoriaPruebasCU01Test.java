package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU01 sobre {@link ServicioCitasPacienteEnMemoria} (modo de demostración del
 * cliente). Casos CP-CU01-29 y 91 a 93. Reloj fijo: lunes 14/12/2026 a las 09:00.
 */
class ServicioCitasPacienteEnMemoriaPruebasCU01Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(LocalDateTime.of(2026, 12, 14, 9, 0).atZone(ZONA).toInstant(), ZONA);
    private static final String DNI = "12345678Z";
    private static final String OTRO = "X1234567L";
    private static final LocalDateTime JUEVES_10 = LocalDateTime.of(2026, 12, 17, 10, 0);

    private ServicioCitasPacienteEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioCitasPacienteEnMemoria(
                Map.of(DNI, EstadoPaciente.ACTIVO, OTRO, EstadoPaciente.ACTIVO, "87654321X", EstadoPaciente.BAJA),
                List.of(cita(1, DNI, JUEVES_10, "Sala 1", EstadoCitaPaciente.PENDIENTE),
                        cita(2, DNI, JUEVES_10.plusDays(1), "Sala 1", EstadoCitaPaciente.CONFIRMADA),
                        cita(3, DNI, JUEVES_10.plusDays(2), "Sala 1", EstadoCitaPaciente.CANCELADA),
                        cita(4, DNI, LocalDateTime.of(2026, 12, 1, 10, 0), "Sala 1", EstadoCitaPaciente.FINALIZADA),
                        cita(5, OTRO, LocalDateTime.of(2026, 12, 15, 10, 0), "Sala 2", EstadoCitaPaciente.PENDIENTE),
                        cita(6, DNI, LocalDateTime.of(2026, 12, 15, 12, 0), "Sala 3", EstadoCitaPaciente.PENDIENTE)),
                RELOJ);
    }

    private static CitaPacienteDTO cita(long id, String dni, LocalDateTime f, String facultativo, EstadoCitaPaciente e) {
        return new CitaPacienteDTO(id, dni, f, "Radiografía de tórax", facultativo, e);
    }

    private CodigoError error(Runnable accion) {
        return assertThrows(ExcepcionServicioCitas.class, accion::run).codigo();
    }

    private CodigoError errorCambio(long id, String dni, LocalDateTime nueva, String motivo) {
        return error(() -> servicio.solicitarCambio(new SolicitudCambioRequestDTO(id, dni, nueva, motivo)));
    }

    @Test
    @DisplayName("CP-CU01-29: listar devuelve solo las citas del paciente, ordenadas por fecha y con el DNI en cualquier capitalización")
    void listar() {
        assertEquals(List.of(4L, 6L, 1L, 2L, 3L), servicio.listarMisCitas(DNI).stream().map(CitaPacienteDTO::idCita).toList());
        assertEquals(List.of(5L), servicio.listarMisCitas(" x1234567l ").stream().map(CitaPacienteDTO::idCita).toList());
    }

    @Test
    @DisplayName("CP-CU01-29: confirmar, pedir cambio (con 08:00 y con motivo recortado) y cancelar cambian el estado y lo conservan")
    void operacionesValidas() {
        assertEquals(EstadoCitaPaciente.CONFIRMADA, servicio.confirmarCita(new ConfirmarCitaRequestDTO(1, DNI)).cita().estado());
        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, servicio.solicitarCambio(new SolicitudCambioRequestDTO(
                2, DNI, LocalDateTime.of(2026, 12, 21, 8, 0), "  motivo  ")).cita().estado());
        assertEquals("motivo", servicio.solicitudesCambio().get(0).motivoCambio());
        assertEquals(EstadoCitaPaciente.CANCELADA, servicio.cancelarCita(new CancelarCitaRequestDTO(6, DNI)).cita().estado());
        List<EstadoCitaPaciente> estados = servicio.listarMisCitas(DNI).stream().map(CitaPacienteDTO::estado).toList();
        assertEquals(List.of(EstadoCitaPaciente.FINALIZADA, EstadoCitaPaciente.CANCELADA,
                EstadoCitaPaciente.CONFIRMADA, EstadoCitaPaciente.CAMBIO_SOLICITADO, EstadoCitaPaciente.CANCELADA), estados);
    }

    @Test
    @DisplayName("CP-CU01-91: DNI vacío, mal formado, inexistente o de baja, y citas ajenas o inexistentes dan su código")
    void errores() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, error(() -> servicio.listarMisCitas("")));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, error(() -> servicio.listarMisCitas("1234")));
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, error(() -> servicio.listarMisCitas("11111111H")));
        assertEquals(CodigoError.PACIENTE_DE_BAJA, error(() -> servicio.listarMisCitas("87654321X")));
        assertEquals(CodigoError.CITA_NO_ENCONTRADA, error(() -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(99, DNI))));
        assertEquals(CodigoError.CITA_NO_AUTORIZADA, error(() -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(5, DNI))));
        assertEquals(CodigoError.CITA_NO_AUTORIZADA, error(() -> servicio.cancelarCita(new CancelarCitaRequestDTO(1, OTRO))));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, error(() -> servicio.confirmarCita(null)));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, error(() -> servicio.solicitarCambio(null)));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, error(() -> servicio.cancelarCita(null)));
    }

    @Test
    @DisplayName("CP-CU01-92: no se puede confirmar, cambiar ni cancelar según el estado (confirmada, cancelada, finalizada, pasada)")
    void estadosNoModificables() {
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, error(() -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(2, DNI))));
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, error(() -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(3, DNI))));
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, error(() -> servicio.confirmarCita(new ConfirmarCitaRequestDTO(4, DNI))));
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, error(() -> servicio.cancelarCita(new CancelarCitaRequestDTO(3, DNI))));
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, error(() -> servicio.cancelarCita(new CancelarCitaRequestDTO(4, DNI))));
        servicio.cancelarCita(new CancelarCitaRequestDTO(1, DNI));
        assertEquals(CodigoError.CITA_NO_MODIFICABLE,
                errorCambio(1, DNI, LocalDateTime.of(2026, 12, 21, 10, 0), "x"));
        assertEquals(CodigoError.CITA_NO_MODIFICABLE, errorCambio(4, DNI, LocalDateTime.of(2026, 12, 21, 10, 0), "x"));
    }

    @Test
    @DisplayName("CP-CU01-93: validaciones de la nueva fecha (pasada, fin de semana, antes de las 08:00, después de las 20:00, hueco ocupado, motivo largo)")
    void validacionesDeLaNuevaFecha() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, errorCambio(1, DNI, null, "x"));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 21, 10, 0), "a".repeat(251)));
        assertEquals(CodigoError.FECHA_PASADA, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 14, 9, 0), "x"));
        assertEquals(CodigoError.FUERA_DE_HORARIO, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 19, 10, 0), "x"), "sábado");
        assertEquals(CodigoError.FUERA_DE_HORARIO, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 21, 7, 59), "x"));
        assertEquals(CodigoError.FUERA_DE_HORARIO, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 21, 20, 1), "x"));
        assertEquals(CodigoError.SIN_DISPONIBILIDAD, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 15, 12, 0), "x"),
                "el propio paciente ya tiene la cita 6 a esa hora (la memoria lo bloquea, H-02)");
    }

    @Test
    @DisplayName("CP-CU01-93: hipótesis H-01 (paridad con el servidor, DEC-044): una cita a las 20:00 acabaría fuera del horario y debe dar FUERA_DE_HORARIO")
    void justoALasVeinte() {
        assertEquals(CodigoError.FUERA_DE_HORARIO, errorCambio(1, DNI, LocalDateTime.of(2026, 12, 21, 20, 0), "x"));
    }

    @Test
    @DisplayName("CP-CU01-93: hipótesis H-02: el hueco ocupado por otro paciente con el mismo facultativo da SIN_DISPONIBILIDAD")
    void mismoFacultativoOcupado() {
        servicio = new ServicioCitasPacienteEnMemoria(Map.of(DNI, EstadoPaciente.ACTIVO, OTRO, EstadoPaciente.ACTIVO),
                List.of(cita(1, DNI, JUEVES_10, "Sala 1", EstadoCitaPaciente.PENDIENTE),
                        cita(2, OTRO, JUEVES_10.plusDays(1), "Sala 1", EstadoCitaPaciente.CONFIRMADA)), RELOJ);
        assertEquals(CodigoError.SIN_DISPONIBILIDAD, errorCambio(1, DNI, JUEVES_10.plusDays(1), "x"));
        assertTrue(servicio.solicitudesCambio().isEmpty());
    }

    @Test
    @DisplayName("CP-CU01-29: los datos de ejemplo traen 4 citas del paciente 12345678Z con los 4 estados y la del paciente de baja falla")
    void datosDeEjemplo() {
        ServicioCitasPacienteEnMemoria ejemplo = ServicioCitasPacienteEnMemoria.conDatosDeEjemplo(RELOJ);
        assertEquals(4, ejemplo.listarMisCitas(DNI).size());
        assertEquals(1, ejemplo.listarMisCitas("11111111H").size());
        assertEquals(CodigoError.PACIENTE_DE_BAJA, error(() -> ejemplo.listarMisCitas("87654321X")));
    }
}
