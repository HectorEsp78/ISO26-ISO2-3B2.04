package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citaspaciente.ICitaPacienteService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU01 sobre las operaciones del protocolo de sockets
 * ({@link OperacionesCitasPaciente}), con un servicio simulado que guarda lo que recibe. Las reglas
 * de negocio se prueban en {@code CitaPacienteServicePruebasCU01Test}. Casos CP-CU01-19 y 72 a 77.
 */
class OperacionesCitasPacientePruebasCU01Test {

    private static final String DNI = "12345678Z";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 17, 10, 0);
    private static final CitaPacienteDTO CITA = new CitaPacienteDTO(7, DNI, FECHA, "Ecografía; abdominal",
            "Ecógrafo 1", EstadoCitaPaciente.PENDIENTE);

    private ManejadorPeticiones manejador;
    private ServicioSimulado servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioSimulado();
        manejador = new ManejadorPeticiones();
        OperacionesCitasPaciente.registrar(manejador, servicio);
    }

    @Test
    @DisplayName("CP-CU01-19: LISTAR_MIS_CITAS correcta → OK;n y las citas de 6 campos")
    void listarCorrecta() {
        String respuesta = manejador.atender("LISTAR_MIS_CITAS;12345678Z");

        assertEquals("listar 12345678Z", servicio.llamadas.get(0));
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0));
        assertEquals(List.of(CITA), ProtocoloCitasPaciente.citasDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    @DisplayName("CP-CU01-19: LISTAR_MIS_CITAS sin citas → OK;0")
    void listarSinCitas() {
        servicio.citas = List.of();

        assertEquals("OK;0", manejador.atender("LISTAR_MIS_CITAS;12345678Z"));
    }

    @Test
    @DisplayName("CP-CU01-19: CONFIRMAR_CITA correcta → OK y la cita de 6 campos; el servicio recibe id y DNI")
    void confirmarCorrecta() {
        String respuesta = manejador.atender("CONFIRMAR_CITA;7;12345678Z");

        assertEquals(new ConfirmarCitaRequestDTO(7, DNI), servicio.confirmacion);
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0));
        assertEquals(CITA.conEstado(EstadoCitaPaciente.CONFIRMADA),
                ProtocoloCitasPaciente.citaDesdeCampos(campos, 1));
    }

    @Test
    @DisplayName("CP-CU01-19: SOLICITAR_CAMBIO_CITA correcta → OK; el servicio recibe id, DNI, fecha y motivo")
    void solicitarCorrecta() {
        String respuesta = manejador.atender("SOLICITAR_CAMBIO_CITA;7;12345678Z;2026-12-18T11:30;Otro\\; día");

        assertEquals(new SolicitudCambioRequestDTO(7, DNI, LocalDateTime.of(2026, 12, 18, 11, 30), "Otro; día"),
                servicio.solicitud);
        assertTrue(respuesta.startsWith("OK;7;12345678Z;"));
        assertTrue(respuesta.endsWith(";CAMBIO_SOLICITADO"));
    }

    @Test
    @DisplayName("CP-CU01-19: CANCELAR_CITA_PACIENTE correcta → OK; el servicio recibe id y DNI")
    void cancelarCorrecta() {
        String respuesta = manejador.atender("CANCELAR_CITA_PACIENTE;7;12345678Z");

        assertEquals(new CancelarCitaRequestDTO(7, DNI), servicio.cancelacion);
        assertTrue(respuesta.endsWith(";CANCELADA"));
    }

    @Test
    @DisplayName("CP-CU01-72: una petición con un argumento de más o de menos → PETICION_NO_VALIDA sin llamar al servicio")
    void numeroDeArgumentosIncorrecto() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CONFIRMAR_CITA;1"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CONFIRMAR_CITA;1;12345678Z;extra"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("LISTAR_MIS_CITAS;a;b"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("LISTAR_MIS_CITAS"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("SOLICITAR_CAMBIO_CITA;1;12345678Z;2026-12-18T11:30"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CANCELAR_CITA_PACIENTE;1"));
        assertEquals(List.of(), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU01-73: idCita no numérico → CAMPO_NO_VALIDO (idCita)")
    void idCitaNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idCita", manejador.atender("CONFIRMAR_CITA;abc;12345678Z"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idCita", manejador.atender("CANCELAR_CITA_PACIENTE;1.5;12345678Z"));
    }

    @Test
    @DisplayName("CP-CU01-74: idCita vacío → CAMPO_OBLIGATORIO (idCita)")
    void idCitaVacio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idCita", manejador.atender("CANCELAR_CITA_PACIENTE;;12345678Z"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idCita", manejador.atender("CONFIRMAR_CITA;  ;12345678Z"));
    }

    @Test
    @DisplayName("CP-CU01-75: nueva fecha con formato incorrecto → CAMPO_NO_VALIDO (nuevaFechaHora)")
    void fechaConFormatoIncorrecto() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;nuevaFechaHora",
                manejador.atender("SOLICITAR_CAMBIO_CITA;1;12345678Z;15/12/2026;x"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;nuevaFechaHora",
                manejador.atender("SOLICITAR_CAMBIO_CITA;1;12345678Z;2026-12-15 10:00;x"));
        assertNull(servicio.solicitud);
    }

    @Test
    @DisplayName("CP-CU01-76: nueva fecha vacía → el servicio la rechaza con CAMPO_OBLIGATORIO (nuevaFechaHora)")
    void fechaVacia() {
        servicio.error = new CitaException(CodigoError.CAMPO_OBLIGATORIO, "nuevaFechaHora");

        assertEquals("ERROR;CAMPO_OBLIGATORIO;nuevaFechaHora",
                manejador.atender("SOLICITAR_CAMBIO_CITA;1;12345678Z;;x"));
        assertEquals(new SolicitudCambioRequestDTO(1, DNI, null, "x"), servicio.solicitud);
    }

    @Test
    @DisplayName("CP-CU01-77: un error de negocio se traduce en ERROR;código[;detalle]")
    void errorDeNegocio() {
        servicio.error = new CitaException(CodigoError.CITA_NO_AUTORIZADA);
        assertEquals("ERROR;CITA_NO_AUTORIZADA", manejador.atender("CONFIRMAR_CITA;7;12345678Z"));

        servicio.error = new CitaException(CodigoError.FUERA_DE_HORARIO, "nuevaFechaHora");
        assertEquals("ERROR;FUERA_DE_HORARIO;nuevaFechaHora",
                manejador.atender("SOLICITAR_CAMBIO_CITA;7;12345678Z;2026-12-19T10:00;x"));

        servicio.error = new CitaException(CodigoError.PACIENTE_DE_BAJA, "dniPaciente");
        assertEquals("ERROR;PACIENTE_DE_BAJA;dniPaciente", manejador.atender("LISTAR_MIS_CITAS;87654321X"));
    }

    @Test
    @DisplayName("CP-CU01-77: una excepción no controlada del servicio → ERROR_INTERNO sin cortar la conexión")
    void errorNoControlado() {
        servicio.fallo = new IllegalStateException("fallo inesperado");

        assertEquals("ERROR;ERROR_INTERNO", manejador.atender("CANCELAR_CITA_PACIENTE;7;12345678Z"));
        servicio.fallo = null;
        assertTrue(manejador.atender("CANCELAR_CITA_PACIENTE;7;12345678Z").startsWith("OK;"));
    }

    /** Servicio simulado: guarda lo recibido y devuelve la cita de prueba, o lanza el error indicado. */
    private static final class ServicioSimulado implements ICitaPacienteService {
        final ArrayList<String> llamadas = new ArrayList<>();
        List<CitaPacienteDTO> citas = List.of(CITA);
        CitaException error;
        RuntimeException fallo;
        ConfirmarCitaRequestDTO confirmacion;
        SolicitudCambioRequestDTO solicitud;
        CancelarCitaRequestDTO cancelacion;

        private void comprobarError() {
            if (error != null) {
                throw error;
            }
            if (fallo != null) {
                throw fallo;
            }
        }

        @Override
        public List<CitaPacienteDTO> listarCitasPaciente(String dniPaciente) {
            llamadas.add("listar " + dniPaciente);
            comprobarError();
            return citas;
        }

        @Override
        public RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req) {
            llamadas.add("confirmar");
            confirmacion = req;
            comprobarError();
            return RespuestaCitaDTO.ok(CITA.conEstado(EstadoCitaPaciente.CONFIRMADA), "");
        }

        @Override
        public RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req) {
            llamadas.add("solicitar");
            solicitud = req;
            comprobarError();
            return RespuestaCitaDTO.ok(CITA.conEstado(EstadoCitaPaciente.CAMBIO_SOLICITADO), "");
        }

        @Override
        public RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req) {
            llamadas.add("cancelar");
            cancelacion = req;
            comprobarError();
            return RespuestaCitaDTO.ok(CITA.conEstado(EstadoCitaPaciente.CANCELADA), "");
        }
    }
}
