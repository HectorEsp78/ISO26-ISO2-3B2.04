package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;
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

public class ServicioAuditoriaSocket implements IServicioAuditoria {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioAuditoriaSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioAuditoriaSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public PaginaEventos consultar(FiltroAuditoria filtros, int pagina, int tamano) {
        String peticion = filtros != null && filtros.tipo() == TipoAuditoria.ACCESOS_CLINICOS
                ? ProtocoloAuditoria.peticionConsultarAccesosClinicos(filtros, pagina, tamano)
                : ProtocoloAuditoria.peticionConsultarActividades(filtros, pagina, tamano);
        return pedir(peticion, ProtocoloAuditoria::paginaDesdeCampos);
    }

    @Override
    public EventoAuditoria obtener(long idEvento) {
        return pedir(ProtocoloAuditoria.peticionObtener(idEvento), this::evento);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    private EventoAuditoria evento(List<String> campos) {
        return ProtocoloAuditoria.eventoDesdeCampos(campos, 0);
    }

    <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioAuditoria(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioAuditoria(respuesta.codigo(), respuesta.detalle(), null);
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioAuditoria(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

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
            throw new ExcepcionServicioAuditoria(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
