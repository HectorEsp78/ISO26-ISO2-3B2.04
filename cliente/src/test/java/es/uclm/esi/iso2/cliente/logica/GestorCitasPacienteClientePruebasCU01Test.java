package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.IServicioCitasPaciente;
import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU01 sobre {@link GestorCitasPacienteCliente} con un servicio escrito a mano
 * (sin Mockito). Casos CP-CU01-24 a 28 y 84 a 90. Reloj fijo: lunes 14/12/2026 a las 09:00.
 */
class GestorCitasPacienteClientePruebasCU01Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(LocalDateTime.of(2026, 12, 14, 9, 0).atZone(ZONA).toInstant(), ZONA);
    private static final String DNI = "12345678Z";
    private static final LocalDateTime FUTURA = LocalDateTime.of(2026, 12, 17, 10, 0);

    private ServicioFalso servicio;
    private GestorCitasPacienteCliente gestor;

    /** Servicio que guarda la última petición y devuelve lo configurado. */
    private static final class ServicioFalso implements IServicioCitasPaciente {
        List<CitaPacienteDTO> citas = new ArrayList<>();
        RespuestaCitaDTO respuesta;
        RuntimeException fallo;
        String dniListado;
        Object ultimaPeticion;
        int llamadas;

        @Override
        public List<CitaPacienteDTO> listarMisCitas(String dni) {
            llamadas++;
            dniListado = dni;
            if (fallo != null) {
                throw fallo;
            }
            return citas;
        }

        @Override
        public RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req) {
            return operar(req);
        }

        @Override
        public RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req) {
            return operar(req);
        }

        @Override
        public RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req) {
            return operar(req);
        }

        private RespuestaCitaDTO operar(Object req) {
            llamadas++;
            ultimaPeticion = req;
            if (fallo != null) {
                throw fallo;
            }
            return respuesta;
        }
    }

    @BeforeEach
    void preparar() {
        servicio = new ServicioFalso();
        gestor = new GestorCitasPacienteCliente(servicio, DNI, RELOJ);
    }

    private static CitaPacienteDTO cita(long id, LocalDateTime fecha, EstadoCitaPaciente estado) {
        return new CitaPacienteDTO(id, DNI, fecha, "Radiografía de tórax", "Sala de rayos X 1", estado);
    }

    // ---- Consultar ----

    @Test
    @DisplayName("CP-CU01-24: consultar con 3 citas informa «Mostrando 3 citas programadas.» y con 1 «Mostrando 1 cita programada.»")
    void consultarConCitas() {
        servicio.citas = List.of(cita(1, FUTURA, EstadoCitaPaciente.PENDIENTE),
                cita(2, FUTURA.plusDays(1), EstadoCitaPaciente.CONFIRMADA),
                cita(3, FUTURA.plusDays(2), EstadoCitaPaciente.CANCELADA));
        ResultadoCitas<List<CitaPacienteDTO>> tres = gestor.consultarMisCitas();
        assertTrue(tres.exito());
        assertEquals(3, tres.valor().size());
        assertEquals("Mostrando 3 citas programadas.", tres.mensaje());
        assertEquals(DNI, servicio.dniListado);

        servicio.citas = List.of(cita(1, FUTURA, EstadoCitaPaciente.PENDIENTE));
        assertEquals("Mostrando 1 cita programada.", gestor.consultarMisCitas().mensaje());
    }

    @Test
    @DisplayName("CP-CU01-24: consultar sin citas es un éxito con el mensaje «No tiene citas programadas actualmente.» (FA-01)")
    void consultarSinCitas() {
        ResultadoCitas<List<CitaPacienteDTO>> r = gestor.consultarMisCitas();
        assertTrue(r.exito());
        assertEquals(List.of(), r.valor());
        assertEquals("No tiene citas programadas actualmente.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU01-24: el DNI en minúsculas y con espacios se normaliza antes de pedir las citas")
    void consultarNormalizaElDni() {
        gestor.establecerDniAutenticado("  12345678z ");
        assertEquals(DNI, gestor.dniAutenticado());
        gestor.consultarMisCitas();
        assertEquals(DNI, servicio.dniListado);
    }

    @Test
    @DisplayName("CP-CU01-84: consultar con DNI vacío o mal formado da error sin llamar al servicio y marca el campo dniPaciente")
    void consultarConDniNoValido() {
        for (String dni : new String[] {"", "   ", null, "1234", "12345678A"}) {
            gestor.establecerDniAutenticado(dni);
            ResultadoCitas<List<CitaPacienteDTO>> r = gestor.consultarMisCitas();
            assertFalse(r.exito(), "dni=" + dni);
            assertEquals(List.of("dniPaciente"), r.camposConError(), "dni=" + dni);
        }
        assertEquals(0, servicio.llamadas);
        gestor.establecerDniAutenticado("");
        assertTrue(gestor.consultarMisCitas().mensaje().contains("obligatorio"));
        gestor.establecerDniAutenticado("1234");
        assertTrue(gestor.consultarMisCitas().mensaje().contains("no es válido"));
    }

    @Test
    @DisplayName("CP-CU01-85: si el servicio falla, consultar traduce el código a mensaje, y SIN_CONEXION se marca como sinConexion")
    void consultarConErroresDelServicio() {
        servicio.fallo = new ExcepcionServicioCitas(CodigoError.PACIENTE_DE_BAJA, "dniPaciente");
        ResultadoCitas<List<CitaPacienteDTO>> baja = gestor.consultarMisCitas();
        assertFalse(baja.exito());
        assertFalse(baja.sinConexion());
        assertEquals("El paciente está dado de baja y no puede gestionar citas.", baja.mensaje());
        assertEquals(List.of("dniPaciente"), baja.camposConError());

        servicio.fallo = new ExcepcionServicioCitas(CodigoError.SIN_CONEXION);
        ResultadoCitas<List<CitaPacienteDTO>> sin = gestor.consultarMisCitas();
        assertTrue(sin.sinConexion());
        assertFalse(sin.exito());
        assertEquals("No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.", sin.mensaje());
    }

    // ---- Qué acciones se ofrecen ----

    @Test
    @DisplayName("CP-CU01-25: confirmar solo se permite en PENDIENTE futura; cambiar en PENDIENTE o CONFIRMADA futura; cancelar en las activas futuras")
    void accionesPermitidasPorEstado() {
        CitaPacienteDTO pendiente = cita(1, FUTURA, EstadoCitaPaciente.PENDIENTE);
        CitaPacienteDTO confirmada = cita(2, FUTURA, EstadoCitaPaciente.CONFIRMADA);
        CitaPacienteDTO cambio = cita(3, FUTURA, EstadoCitaPaciente.CAMBIO_SOLICITADO);
        CitaPacienteDTO cancelada = cita(4, FUTURA, EstadoCitaPaciente.CANCELADA);
        CitaPacienteDTO finalizada = cita(5, FUTURA, EstadoCitaPaciente.FINALIZADA);

        assertTrue(gestor.puedeConfirmar(pendiente));
        assertFalse(gestor.puedeConfirmar(confirmada));
        assertFalse(gestor.puedeConfirmar(cambio));
        assertFalse(gestor.puedeConfirmar(cancelada));
        assertFalse(gestor.puedeConfirmar(finalizada));

        assertTrue(gestor.puedeSolicitarCambio(pendiente));
        assertTrue(gestor.puedeSolicitarCambio(confirmada));
        assertFalse(gestor.puedeSolicitarCambio(cambio));
        assertFalse(gestor.puedeSolicitarCambio(cancelada));
        assertFalse(gestor.puedeSolicitarCambio(finalizada));

        assertTrue(gestor.puedeCancelar(pendiente));
        assertTrue(gestor.puedeCancelar(confirmada));
        assertTrue(gestor.puedeCancelar(cambio));
        assertFalse(gestor.puedeCancelar(cancelada));
        assertFalse(gestor.puedeCancelar(finalizada));
    }

    @Test
    @DisplayName("CP-CU01-86: una cita ya pasada, a la hora exacta de ahora o null no admite ninguna acción")
    void accionesSobreCitasPasadasONull() {
        CitaPacienteDTO pasada = cita(1, LocalDateTime.of(2026, 12, 14, 8, 59), EstadoCitaPaciente.PENDIENTE);
        CitaPacienteDTO ahora = cita(2, LocalDateTime.of(2026, 12, 14, 9, 0), EstadoCitaPaciente.PENDIENTE);
        CitaPacienteDTO unMinuto = cita(3, LocalDateTime.of(2026, 12, 14, 9, 1), EstadoCitaPaciente.PENDIENTE);
        for (CitaPacienteDTO c : new CitaPacienteDTO[] {pasada, ahora, null}) {
            assertFalse(gestor.puedeConfirmar(c));
            assertFalse(gestor.puedeSolicitarCambio(c));
            assertFalse(gestor.puedeCancelar(c));
        }
        assertTrue(gestor.puedeConfirmar(unMinuto));
    }

    // ---- Confirmar ----

    @Test
    @DisplayName("CP-CU01-26: confirmar envía el id y el DNI autenticado y devuelve «Cita C-n confirmada correctamente.»")
    void confirmar() {
        CitaPacienteDTO c = cita(1042, FUTURA, EstadoCitaPaciente.PENDIENTE);
        servicio.respuesta = RespuestaCitaDTO.ok(c.conEstado(EstadoCitaPaciente.CONFIRMADA), "ok");

        ResultadoCitas<CitaPacienteDTO> r = gestor.confirmar(c);

        assertTrue(r.exito());
        assertEquals(EstadoCitaPaciente.CONFIRMADA, r.valor().estado());
        assertEquals("Cita C-1042 confirmada correctamente.", r.mensaje());
        assertEquals(new ConfirmarCitaRequestDTO(1042, DNI), servicio.ultimaPeticion);
    }

    @Test
    @DisplayName("CP-CU01-87: confirmar una cita que no se puede confirmar da CITA_NO_MODIFICABLE sin llamar al servicio")
    void confirmarNoPermitido() {
        ResultadoCitas<CitaPacienteDTO> r = gestor.confirmar(cita(1, FUTURA, EstadoCitaPaciente.CONFIRMADA));
        assertFalse(r.exito());
        assertEquals("No es posible realizar acciones sobre una cita cancelada o pasada.", r.mensaje());
        assertEquals(List.of(), r.camposConError());
        assertFalse(gestor.confirmar(null).exito());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU01-88: si el servidor responde con error o con fallo, se traduce el código; una respuesta sin código es ERROR_INTERNO")
    void confirmarConRespuestaDeError() {
        CitaPacienteDTO c = cita(1, FUTURA, EstadoCitaPaciente.PENDIENTE);
        servicio.respuesta = RespuestaCitaDTO.error(CodigoError.CITA_NO_AUTORIZADA, "x");
        assertEquals("No tiene permisos para operar sobre la cita seleccionada.", gestor.confirmar(c).mensaje());

        servicio.respuesta = RespuestaCitaDTO.error(null, "x");
        ResultadoCitas<CitaPacienteDTO> interno = gestor.confirmar(c);
        assertFalse(interno.exito());
        assertEquals(MensajesCitasPaciente.mensaje(CodigoError.ERROR_INTERNO, null), interno.mensaje());

        servicio.fallo = new ExcepcionServicioCitas(CodigoError.SIN_CONEXION);
        assertTrue(gestor.confirmar(c).sinConexion());
    }

    // ---- Solicitar cambio ----

    @Test
    @DisplayName("CP-CU01-27: solicitar cambio parsea dd/MM/yyyy y HH:mm, recorta el motivo y envía la petición (motivo de 250 caracteres admitido)")
    void solicitarCambio() {
        CitaPacienteDTO c = cita(1042, FUTURA, EstadoCitaPaciente.CONFIRMADA);
        servicio.respuesta = RespuestaCitaDTO.ok(c.conEstado(EstadoCitaPaciente.CAMBIO_SOLICITADO), "ok");

        ResultadoCitas<CitaPacienteDTO> r = gestor.solicitarCambio(c, " 18/12/2026 ", " 11:30 ", "  Turno de trabajo  ");

        assertTrue(r.exito());
        assertEquals("Solicitud de cambio registrada para la cita C-1042.", r.mensaje());
        assertEquals(new SolicitudCambioRequestDTO(1042, DNI, LocalDateTime.of(2026, 12, 18, 11, 30), "Turno de trabajo"),
                servicio.ultimaPeticion);

        assertTrue(gestor.solicitarCambio(c, "18/12/2026", "11:30", "a".repeat(250)).exito());
        assertTrue(gestor.solicitarCambio(c, "18/12/2026", "11:30", null).exito());
        assertEquals("", ((SolicitudCambioRequestDTO) servicio.ultimaPeticion).motivoCambio());
    }

    @Test
    @DisplayName("CP-CU01-89: fecha u hora vacías son CAMPO_OBLIGATORIO y mal formadas CAMPO_NO_VALIDO, con el campo marcado y sin llamar al servicio")
    void solicitarCambioConFormularioNoValido() {
        CitaPacienteDTO c = cita(1, FUTURA, EstadoCitaPaciente.PENDIENTE);

        ResultadoCitas<CitaPacienteDTO> sinFecha = gestor.solicitarCambio(c, "", "10:00", "x");
        assertEquals(List.of("nuevaFecha"), sinFecha.camposConError());
        assertTrue(sinFecha.mensaje().contains("obligatorio"));

        ResultadoCitas<CitaPacienteDTO> sinHora = gestor.solicitarCambio(c, "18/12/2026", null, "x");
        assertEquals(List.of("nuevaHora"), sinHora.camposConError());

        ResultadoCitas<CitaPacienteDTO> malFecha = gestor.solicitarCambio(c, "2026-12-18", "10:00", "x");
        assertEquals(List.of("nuevaFecha"), malFecha.camposConError());
        assertTrue(malFecha.mensaje().contains("no es válido"));
        assertFalse(gestor.solicitarCambio(c, "31/02/2026", "10:00", "x").exito());

        assertEquals(List.of("nuevaHora"), gestor.solicitarCambio(c, "18/12/2026", "25:00", "x").camposConError());
        assertEquals(List.of("nuevaHora"), gestor.solicitarCambio(c, "18/12/2026", "10h", "x").camposConError());

        ResultadoCitas<CitaPacienteDTO> ambos = gestor.solicitarCambio(c, "", "", "x");
        assertEquals(List.of("nuevaFecha", "nuevaHora"), ambos.camposConError());
        assertTrue(ambos.mensaje().endsWith("Revisa también los demás campos marcados."));

        ResultadoCitas<CitaPacienteDTO> largo = gestor.solicitarCambio(c, "18/12/2026", "10:00", "a".repeat(251));
        assertEquals(List.of(GestorCitasPacienteCliente.CAMPO_MOTIVO), largo.camposConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU01-90: los errores del servidor al pedir cambio marcan los campos de pantalla (fecha y hora, DNI) o ninguno")
    void solicitarCambioConErroresDelServidor() {
        CitaPacienteDTO c = cita(1, FUTURA, EstadoCitaPaciente.PENDIENTE);
        for (CodigoError codigo : new CodigoError[] {CodigoError.FECHA_PASADA, CodigoError.FUERA_DE_HORARIO,
                CodigoError.SIN_DISPONIBILIDAD}) {
            servicio.respuesta = RespuestaCitaDTO.error(codigo, "x");
            ResultadoCitas<CitaPacienteDTO> r = gestor.solicitarCambio(c, "18/12/2026", "10:00", "");
            assertEquals(List.of("nuevaFecha", "nuevaHora"), r.camposConError(), codigo.name());
        }
        servicio.fallo = new ExcepcionServicioCitas(CodigoError.CAMPO_NO_VALIDO, "nuevaFechaHora");
        assertEquals(List.of("nuevaFecha", "nuevaHora"),
                gestor.solicitarCambio(c, "18/12/2026", "10:00", "").camposConError());
        servicio.fallo = new ExcepcionServicioCitas(CodigoError.CAMPO_OBLIGATORIO, "motivoCambio");
        assertEquals(List.of("motivoCambio"), gestor.solicitarCambio(c, "18/12/2026", "10:00", "").camposConError());
        servicio.fallo = new ExcepcionServicioCitas(CodigoError.CAMPO_NO_VALIDO);
        assertEquals(List.of(), gestor.solicitarCambio(c, "18/12/2026", "10:00", "").camposConError());
        servicio.fallo = new ExcepcionServicioCitas(CodigoError.PACIENTE_NO_ENCONTRADO);
        assertEquals(List.of("dniPaciente"), gestor.solicitarCambio(c, "18/12/2026", "10:00", "").camposConError());
        servicio.fallo = new ExcepcionServicioCitas(CodigoError.CITA_NO_ENCONTRADA);
        assertEquals(List.of(), gestor.solicitarCambio(c, "18/12/2026", "10:00", "").camposConError());

        assertFalse(gestor.solicitarCambio(cita(2, FUTURA, EstadoCitaPaciente.CAMBIO_SOLICITADO), "18/12/2026", "10:00", "")
                .exito());
    }

    // ---- Cancelar ----

    @Test
    @DisplayName("CP-CU01-28: cancelar envía la petición con el DNI autenticado y la pregunta de confirmación incluye código, prueba, fecha y hora (CA-04)")
    void cancelar() {
        CitaPacienteDTO c = cita(1042, FUTURA, EstadoCitaPaciente.CONFIRMADA);
        servicio.respuesta = RespuestaCitaDTO.ok(c.conEstado(EstadoCitaPaciente.CANCELADA), "ok");

        String pregunta = gestor.preguntaConfirmacionCancelar(c);
        assertTrue(pregunta.startsWith("¿Está seguro de que desea cancelar la cita C-1042 (Radiografía de tórax · Sala de rayos X 1)"));
        assertTrue(pregunta.contains("17/12/2026"));
        assertTrue(pregunta.contains("10:00"));
        assertTrue(pregunta.endsWith("Esta acción liberará el hueco en la agenda y no podrá deshacerse."));

        ResultadoCitas<CitaPacienteDTO> r = gestor.cancelar(c);
        assertTrue(r.exito());
        assertEquals("Cita C-1042 cancelada correctamente.", r.mensaje());
        assertEquals(new CancelarCitaRequestDTO(1042, DNI), servicio.ultimaPeticion);
    }

    @Test
    @DisplayName("CP-CU01-88: cancelar una cita ya cancelada o pasada da CITA_NO_MODIFICABLE sin llamar al servicio")
    void cancelarNoPermitido() {
        assertFalse(gestor.cancelar(cita(1, FUTURA, EstadoCitaPaciente.CANCELADA)).exito());
        assertFalse(gestor.cancelar(cita(2, LocalDateTime.of(2026, 12, 1, 10, 0), EstadoCitaPaciente.PENDIENTE)).exito());
        assertFalse(gestor.cancelar(null).exito());
        assertEquals(0, servicio.llamadas);
    }

}
