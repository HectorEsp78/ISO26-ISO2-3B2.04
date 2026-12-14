package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;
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
 * Servicio de informes que habla con el servidor por sockets TCP (DEC-039 y DEC-070).
 *
 * <p>Abre una conexión por petición: envía una línea, lee la respuesta y cierra. Si no puede
 * conectar o el servidor no responde a tiempo, lanza {@link CodigoError#SIN_CONEXION}. El
 * tiempo de espera es mayor que el de pacientes porque las imágenes pueden ocupar hasta 5 MB.</p>
 */
public class ServicioInformesSocket implements ServicioInformes {

    public static final int TIEMPO_ESPERA_MS = 15000;

    private final String host;
    private final int puerto;
    private final String idMedico;
    private final int tiempoEsperaMs;

    public ServicioInformesSocket(String host, int puerto, String idMedico) {
        this(host, puerto, idMedico, TIEMPO_ESPERA_MS);
    }

    public ServicioInformesSocket(String host, int puerto, String idMedico, int tiempoEsperaMs) {
        this.host = host;
        this.puerto = puerto;
        this.idMedico = idMedico;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public Informe crear(long idPrueba, String hallazgos, String conclusion) {
        return pedir(ProtocoloInformes.peticionCrear(idMedico, idPrueba, hallazgos, conclusion),
                datos -> ProtocoloInformes.informeDesdeCampos(datos, 0));
    }

    @Override
    public Informe editar(long idInforme, String hallazgos, String conclusion) {
        return pedir(ProtocoloInformes.peticionEditar(idMedico, idInforme, hallazgos, conclusion),
                datos -> ProtocoloInformes.informeDesdeCampos(datos, 0));
    }

    @Override
    public Informe finalizar(long idInforme) {
        return pedir(ProtocoloInformes.peticionFinalizar(idMedico, idInforme),
                datos -> ProtocoloInformes.informeDesdeCampos(datos, 0));
    }

    @Override
    public List<Informe> buscar(FiltroInformes filtro) {
        return pedir(ProtocoloInformes.peticionBuscar(idMedico, filtro.dni(), filtro.idPrueba(), filtro.desde(),
                filtro.hasta(), filtro.estado()), ProtocoloInformes::informesDesdeCampos);
    }

    @Override
    public Informe obtener(long idInforme) {
        return pedir(ProtocoloInformes.peticionObtener(idMedico, idInforme),
                datos -> ProtocoloInformes.informeDesdeCampos(datos, 0));
    }

    @Override
    public ImagenDiagnostica subirImagen(long idPrueba, String nombre, FormatoImagen formato, byte[] contenido) {
        return pedir(ProtocoloInformes.peticionSubirImagen(idMedico, idPrueba, nombre, formato, contenido),
                datos -> ProtocoloInformes.imagenDesdeCampos(datos, 0));
    }

    @Override
    public List<ImagenDiagnostica> listarImagenes(long idPrueba) {
        return pedir(ProtocoloInformes.peticionListarImagenes(idMedico, idPrueba),
                ProtocoloInformes::imagenesDesdeCampos);
    }

    @Override
    public ImagenConContenido obtenerImagen(long idImagen) {
        return pedir(ProtocoloInformes.peticionObtenerImagen(idMedico, idImagen),
                datos -> new ImagenConContenido(ProtocoloInformes.imagenDesdeCampos(datos, 0),
                        ProtocoloInformes.contenidoDesdeCampos(datos)));
    }

    public String host() {
        return host;
    }

    public int puerto() {
        return puerto;
    }

    /** Envía la petición, interpreta la respuesta y convierte sus datos con {@code lector}. */
    private <T> T pedir(String peticion, Function<List<String>, T> lector) {
        Respuesta respuesta = interpretar(enviar(peticion));
        if (!respuesta.correcta()) {
            throw new ExcepcionInformes(respuesta.codigo(), respuesta.detalle());
        }
        try {
            return lector.apply(respuesta.datos());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionInformes(CodigoError.RESPUESTA_NO_VALIDA, null, e);
        }
    }

    private static Respuesta interpretar(String linea) {
        try {
            return Respuesta.leer(linea);
        } catch (IllegalArgumentException e) {
            throw new ExcepcionInformes(CodigoError.RESPUESTA_NO_VALIDA, null, e);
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
            throw new ExcepcionInformes(CodigoError.SIN_CONEXION, null, e);
        }
    }
}
