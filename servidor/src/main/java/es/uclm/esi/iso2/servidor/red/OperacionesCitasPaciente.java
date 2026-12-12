package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citaspaciente.ICitaPacienteService;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo TCP para CU01 (Gestionar citas del paciente, DEC-039 y DEC-057).
 *
 * <p>Convierte los campos de cada petición en llamadas a {@link ICitaPacienteService} y traduce
 * las respuestas y {@link CitaException} al formato de {@link ProtocoloCitasPaciente}.</p>
 */
public final class OperacionesCitasPaciente {

    private OperacionesCitasPaciente() {
    }

    /** Registra en el manejador las cuatro operaciones del protocolo de CU01. */
    public static void registrar(ManejadorPeticiones manejador, ICitaPacienteService servicio) {
        manejador.registrar(ProtocoloCitasPaciente.LISTAR_MIS_CITAS, a -> responder(1, a,
                () -> ProtocoloCitasPaciente.respuestaCitas(servicio.listarCitasPaciente(a.get(0)))));

        manejador.registrar(ProtocoloCitasPaciente.CONFIRMAR_CITA, a -> responder(2, a,
                () -> ProtocoloCitasPaciente.respuestaOk(servicio.confirmarCita(
                        new ConfirmarCitaRequestDTO(idCita(a.get(0)), a.get(1))).cita())));

        manejador.registrar(ProtocoloCitasPaciente.SOLICITAR_CAMBIO_CITA, a -> responder(4, a,
                () -> ProtocoloCitasPaciente.respuestaOk(servicio.solicitarCambio(
                        new SolicitudCambioRequestDTO(idCita(a.get(0)), a.get(1), fechaHora(a.get(2)), a.get(3)))
                        .cita())));

        manejador.registrar(ProtocoloCitasPaciente.CANCELAR_CITA_PACIENTE, a -> responder(2, a,
                () -> ProtocoloCitasPaciente.respuestaOk(servicio.cancelarCita(
                        new CancelarCitaRequestDTO(idCita(a.get(0)), a.get(1))).cita())));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y traduce {@link CitaException} en
     * {@code ERROR;<código>[;<detalle>]}.
     *
     * @throws IllegalArgumentException si el número de argumentos no coincide (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (CitaException e) {
            return ProtocoloCitasPaciente.respuestaError(e.codigo(), e.detalle());
        }
    }

    private static long idCita(String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.isEmpty()) {
            throw new CitaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new CitaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_ID_CITA);
        }
    }

    private static LocalDateTime fechaHora(String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new CitaException(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA);
        }
    }
}
