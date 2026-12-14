package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CancelarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.ConfirmarCitaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.RespuestaCitaDTO;
import es.uclm.esi.iso2.comun.dominio.SolicitudCambioRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;

/**
 * Cliente por sockets TCP para el caso de uso CU01 (Gestionar citas del paciente, DEC-039).
 *
 * <p>Abre una conexión por petición, envía una línea UTF-8 mediante
 * {@link ProtocoloCitasPaciente}, lee la respuesta y cierra.</p>
 */
public class ServicioCitasPacienteSocket implements IServicioCitasPaciente {

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioCitasPacienteSocket(String host, int puerto) {
        this(host, puerto, ServicioPacientesSocket.TIEMPO_ESPERA_MS);
    }

    public ServicioCitasPacienteSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<CitaPacienteDTO> listarMisCitas(String dni) {
        return pedir(ProtocoloCitasPaciente.peticionListar(dni), ProtocoloCitasPaciente::citasDesdeCampos);
    }

    @Override
    public RespuestaCitaDTO confirmarCita(ConfirmarCitaRequestDTO req) {
        return pedir(ProtocoloCitasPaciente.peticionConfirmar(req),
                campos -> RespuestaCitaDTO.ok(ProtocoloCitasPaciente.citaDesdeCampos(campos, 0),
                        "Cita confirmada correctamente."));
    }

    @Override
    public RespuestaCitaDTO solicitarCambio(SolicitudCambioRequestDTO req) {
        return pedir(ProtocoloCitasPaciente.peticionSolicitarCambio(req),
                campos -> RespuestaCitaDTO.ok(ProtocoloCitasPaciente.citaDesdeCampos(campos, 0),
                        "Solicitud de cambio registrada correctamente."));
    }

    @Override
    public RespuestaCitaDTO cancelarCita(CancelarCitaRequestDTO req) {
        return pedir(ProtocoloCitasPaciente.peticionCancelar(req),
                campos -> RespuestaCitaDTO.ok(ProtocoloCitasPaciente.citaDesdeCampos(campos, 0),
                        "Cita anulada correctamente."));
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    private <T> T pedir(String peticion, Function<List<String>, T> conversion) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioCitas(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioCitas(respuesta.codigo(), respuesta.detalle());
        }
        try {
            return conversion.apply(respuesta.datos());
        } catch (RuntimeException e) {
            throw new ExcepcionServicioCitas(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    /** Envía una línea de petición al servidor y devuelve la línea de respuesta. */
    String enviar(String peticion) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, puerto), tiempoEsperaMs);
            socket.setSoTimeout(tiempoEsperaMs);
            PrintWriter salida = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            salida.println(SesionCliente.envolver(peticion));
            String linea = entrada.readLine();
            if (linea == null) {
                throw new IOException("El servidor ha cerrado la conexión sin responder");
            }
            return linea;
        } catch (IOException e) {
            throw new ExcepcionServicioCitas(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
