package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;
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
 * Servicio de configuración que habla con el servidor por sockets TCP (DEC-039, DEC-057 y DEC-150).
 * Abre una conexión por petición; si no puede conectar o el servidor no responde a tiempo, lanza
 * {@link CodigoError#SIN_CONEXION}.
 */
public class ServicioConfiguracionSocket implements ServicioConfiguracion {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioConfiguracionSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioConfiguracionSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<TipoPrueba> tiposPrueba() {
        return pedir(ProtocoloConfiguracion.peticionListarTipos(), ProtocoloConfiguracion::tiposDesdeCampos);
    }

    @Override
    public TipoPrueba crearTipo(String nombre, int duracionMinutos, String preparacion, boolean requiereContraste,
            boolean requiereConsentimiento) {
        return pedir(ProtocoloConfiguracion.peticionCrearTipo(nombre, duracionMinutos, preparacion,
                requiereContraste, requiereConsentimiento), ProtocoloConfiguracion::tipoDesdeCampos);
    }

    @Override
    public TipoPrueba modificarTipo(int id, String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        return pedir(ProtocoloConfiguracion.peticionModificarTipo(id, nombre, duracionMinutos, preparacion,
                requiereContraste, requiereConsentimiento), ProtocoloConfiguracion::tipoDesdeCampos);
    }

    @Override
    public TipoPrueba cambiarEstadoTipo(int id, boolean activo) {
        return pedir(ProtocoloConfiguracion.peticionCambiarEstadoTipo(id, activo),
                ProtocoloConfiguracion::tipoDesdeCampos);
    }

    @Override
    public List<TramoSemanal> horario() {
        return pedir(ProtocoloConfiguracion.peticionObtenerHorario(), ProtocoloConfiguracion::horarioDesdeCampos);
    }

    @Override
    public List<TramoSemanal> guardarHorarioDia(int dia, List<TramoHorario> tramos) {
        return pedir(ProtocoloConfiguracion.peticionGuardarHorarioDia(dia, tramos),
                ProtocoloConfiguracion::horarioDesdeCampos);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    /** Envía la petición, interpreta la respuesta y convierte los datos con {@code lector}. */
    private <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioConfiguracion(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioConfiguracion(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioConfiguracion(CodigoError.RESPUESTA_NO_VALIDA, null, e);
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
            salida.println(peticion);
            String linea = entrada.readLine();
            if (linea == null) {
                throw new IOException("El servidor ha cerrado la conexión sin responder");
            }
            return linea;
        } catch (IOException e) {
            throw new ExcepcionServicioConfiguracion(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
