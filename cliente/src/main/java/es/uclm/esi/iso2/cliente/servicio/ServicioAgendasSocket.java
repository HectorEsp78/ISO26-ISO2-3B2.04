package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.DatosAgenda;
import es.uclm.esi.iso2.comun.dominio.DatosFranja;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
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
 * Servicio de agendas que habla con el servidor por sockets TCP (DEC-039 y DEC-120).
 *
 * <p>Abre una conexión por petición: envía una línea, lee la respuesta y cierra. Si no puede
 * conectar o el servidor no responde a tiempo, lanza {@link CodigoError#SIN_CONEXION}.</p>
 */
public class ServicioAgendasSocket implements ServicioAgendas {

    public static final int TIEMPO_ESPERA_MS = 5000;

    private final String host;
    private final int puerto;
    private final int tiempoEsperaMs;

    public ServicioAgendasSocket(String host, int puerto) {
        this(host, puerto, TIEMPO_ESPERA_MS);
    }

    public ServicioAgendasSocket(String host, int puerto, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public List<Recurso> listarRecursos() {
        return pedir(ProtocoloCitas.LISTAR_RECURSOS, ProtocoloCitas::recursosDesdeCampos);
    }

    @Override
    public Agenda buscar(Integer idRecurso, LocalDate fecha) {
        return pedir(ProtocoloAgendas.peticionBuscar(idRecurso, fecha),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public List<Agenda> buscarRango(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        return pedir(ProtocoloAgendas.peticionBuscarRango(idRecurso, desde, hasta),
                ProtocoloAgendas::agendasDesdeCampos);
    }

    @Override
    public Agenda crear(DatosAgenda datos) {
        return pedir(ProtocoloAgendas.peticionCrear(datos),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public Agenda cerrar(long id) {
        return pedir(ProtocoloAgendas.peticionCerrar(id),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public void eliminar(long id) {
        ejecutar(ProtocoloAgendas.peticionEliminar(id));
    }

    @Override
    public Agenda anadirFranja(long idAgenda, DatosFranja datos) {
        return pedir(ProtocoloAgendas.peticionAnadirFranja(idAgenda, datos),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public Agenda modificarFranja(long idAgenda, long idFranja, DatosFranja datos) {
        return pedir(ProtocoloAgendas.peticionModificarFranja(idAgenda, idFranja, datos),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public Agenda bloquearFranja(long idAgenda, long idFranja, String motivo) {
        return pedir(ProtocoloAgendas.peticionBloquearFranja(idAgenda, idFranja, motivo),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public Agenda desbloquearFranja(long idAgenda, long idFranja) {
        return pedir(ProtocoloAgendas.peticionDesbloquearFranja(idAgenda, idFranja),
                campos -> ProtocoloAgendas.agendaDesdeCampos(campos, 0));
    }

    @Override
    public List<Agenda> consultarDisponibilidad(Integer idRecurso, LocalDate desde, LocalDate hasta) {
        return pedir(ProtocoloAgendas.peticionConsultarDisponibilidad(idRecurso, desde, hasta),
                ProtocoloAgendas::agendasDesdeCampos);
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    /**
     * Envía la petición, comprueba si es un error y convierte los datos de la respuesta.
     *
     * @param conversion pasa los campos que siguen a {@code OK} al objeto que se devuelve
     */
    private <T> T pedir(String peticion, Function<List<String>, T> conversion) {
        Respuesta respuesta = leer(peticion);
        try {
            return conversion.apply(respuesta.datos());
        } catch (RuntimeException e) {
            throw new ExcepcionServicioAgendas(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    /** Envía una petición que solo responde {@code OK} o un error. */
    private void ejecutar(String peticion) {
        leer(peticion);
    }

    /** Envía la petición y comprueba que la respuesta sea correcta. */
    private Respuesta leer(String peticion) {
        Respuesta respuesta;
        try {
            respuesta = Respuesta.leer(enviar(peticion));
        } catch (IllegalArgumentException e) {
            throw new ExcepcionServicioAgendas(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
        if (!respuesta.correcta()) {
            throw new ExcepcionServicioAgendas(respuesta.codigo(), respuesta.detalle());
        }
        return respuesta;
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
            throw new ExcepcionServicioAgendas(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
