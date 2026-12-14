package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.Respuesta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/**
 * Servicio de estadísticas que habla con el servidor por sockets TCP (DEC-039, DEC-057 y DEC-131).
 * Abre una conexión por petición; si no puede conectar o el servidor no responde a tiempo, lanza
 * {@link CodigoError#SIN_CONEXION}.
 */
public class ServicioEstadisticasSocket implements ServicioEstadisticas {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioEstadisticasSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioEstadisticasSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return pedir(ProtocoloCitas.LISTAR_TIPOS_PRUEBA, ProtocoloCitas::tiposDesdeCampos);
    }

    @Override
    public List<LineaSolicitudesMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                                                    Integer idTipoPrueba) {
        return pedir(ProtocoloEstadisticas.peticion(ProtocoloEstadisticas.ESTADISTICAS_SOLICITUDES, idMedico, desde,
                hasta, idTipoPrueba), ProtocoloEstadisticas::solicitudesDesdeCampos);
    }

    @Override
    public List<LineaEsperasMedico> esperas(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return pedir(ProtocoloEstadisticas.peticion(ProtocoloEstadisticas.ESTADISTICAS_ESPERAS, idMedico, desde,
                hasta, idTipoPrueba), ProtocoloEstadisticas::esperasDesdeCampos);
    }

    @Override
    public List<LineaUsoRecurso> recursos(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return pedir(ProtocoloEstadisticas.peticion(ProtocoloEstadisticas.ESTADISTICAS_RECURSOS, idMedico, desde,
                hasta, idTipoPrueba), ProtocoloEstadisticas::recursosDesdeCampos);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    /** Envía la petición, interpreta la respuesta y convierte los datos con {@code lector}. */
    <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioEstadisticas(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioEstadisticas(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioEstadisticas(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    /** Envía una petición y devuelve la línea de respuesta. */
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
            throw new ExcepcionServicioEstadisticas(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
