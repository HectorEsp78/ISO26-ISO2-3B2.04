package es.uclm.esi.iso2.servidor;

import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.informes.AlmacenImagenesEnDisco;
import es.uclm.esi.iso2.servidor.informes.IInformeService;
import es.uclm.esi.iso2.servidor.informes.InformeDAO;
import es.uclm.esi.iso2.servidor.informes.InformeService;
import es.uclm.esi.iso2.servidor.informes.NotificadorSimulado;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.pruebas.IConsultaPruebas;
import es.uclm.esi.iso2.servidor.pruebas.PruebaDAO;
import es.uclm.esi.iso2.servidor.pruebas.PruebaService;
import es.uclm.esi.iso2.servidor.pruebas.SolicitudesDePrueba;
import es.uclm.esi.iso2.servidor.red.ManejadorPeticiones;
import es.uclm.esi.iso2.servidor.red.OperacionesCitas;
import es.uclm.esi.iso2.servidor.red.OperacionesInformes;
import es.uclm.esi.iso2.servidor.red.OperacionesPacientes;
import es.uclm.esi.iso2.servidor.red.OperacionesPruebas;
import es.uclm.esi.iso2.servidor.red.OperacionesSolicitudes;
import es.uclm.esi.iso2.servidor.red.ServidorSockets;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudDAO;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudService;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;

/**
 * Monta las piezas del servidor: conexiones, servicios y operaciones del protocolo (DEC-091).
 * Cada caso de uso añade aquí sus servicios y registra sus operaciones.
 */
public final class Servidor implements AutoCloseable {

    private final ServidorSockets sockets;
    private final IPacienteService pacientes;
    private final ISolicitudService solicitudes;
    private final IConsultaPruebas consultaPruebas;

    private Servidor(ServidorSockets sockets, IPacienteService pacientes, ISolicitudService solicitudes,
            IConsultaPruebas consultaPruebas) {
        this.sockets = sockets;
        this.pacientes = pacientes;
        this.solicitudes = solicitudes;
        this.consultaPruebas = consultaPruebas;
    }

    /**
     * Crea el servidor y comprueba que se puede conectar con la base de datos.
     *
     * @throws SQLException si no se puede conectar con la base de datos
     * @throws IOException  si el puerto está ocupado
     */
    public static Servidor crear(int puerto, FabricaConexiones conexiones) throws SQLException, IOException {
        return crear(puerto, conexiones, Path.of(Configuracion.IMAGENES_POR_DEFECTO));
    }

    /**
     * Igual que {@link #crear(int, FabricaConexiones)}, indicando la carpeta donde se guardan los
     * ficheros de las imágenes diagnósticas de CU09 (DEC-071).
     */
    public static Servidor crear(int puerto, FabricaConexiones conexiones, Path directorioImagenes)
            throws SQLException, IOException {
        try (Connection prueba = conexiones.abrir()) {
            // solo comprueba que la base de datos responde
        }
        PacienteDAO pacienteDao = new PacienteDAO(conexiones);
        // CU13 comprueba los pacientes con comprobar(dni) de CU12 (DEC-064). Esa operación no usa la
        // cancelación de citas, así que basta un PacienteService sin ella y se evita que cada
        // servicio necesite al otro para crearse.
        ComprobacionPaciente comprobacion = new PacienteService(pacienteDao, CancelacionCitas.NINGUNA)::comprobar;
        ICitaService citas = new CitaService(new CitaDAO(conexiones), comprobacion);
        // Al dar de baja a un paciente se cancelan sus citas pendientes (DEC-048).
        IPacienteService pacientes = new PacienteService(pacienteDao, citas::cancelarCitasPendientes);
        // CU06 usa el catálogo de tipos de prueba y el servicio de pacientes de CU12 (DEC-082 y
        // DEC-083). El catálogo es independiente de CitaService para no crear un ciclo (DEC-090).
        ICatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        ISolicitudService solicitudes = new SolicitudService(
                new SolicitudDAO(conexiones), pacientes, catalogo);

        ManejadorPeticiones manejador = new ManejadorPeticiones();
        OperacionesPacientes.registrar(manejador, pacientes);
        OperacionesCitas.registrar(manejador, citas);
        OperacionesSolicitudes.registrar(manejador, solicitudes, catalogo);

        // CU10. Mientras CU06 no exponga su adaptador de solicitudes se usa SIN_CU06.
        PruebaService pruebas = new PruebaService(new PruebaDAO(conexiones), citas, SolicitudesDePrueba.SIN_CU06,
                pacientes, Clock.systemDefaultZone());
        OperacionesPruebas.registrar(manejador, pruebas);
        // CU09 consulta las pruebas con la interfaz de solo lectura de CU10 (DEC-075). El aviso al paciente
        // es una versión simulada hasta que exista CU02 (DEC-069): solo cambia esta línea cuando exista.
        IInformeService informes = new InformeService(new InformeDAO(conexiones), pruebas, new NotificadorSimulado(),
                new AlmacenImagenesEnDisco(directorioImagenes));
        OperacionesInformes.registrar(manejador, informes);

        return new Servidor(new ServidorSockets(puerto, manejador), pacientes, solicitudes, pruebas);
    }

    public void arrancar() {
        sockets.arrancar();
    }

    public int puerto() {
        return sockets.puerto();
    }

    /** Servicio de pacientes, para los casos de uso que lo necesiten en el servidor (CU13). */
    public IPacienteService pacientes() {
        return pacientes;
    }

    /** Servicio de solicitudes, para los casos de uso que lo necesiten en el servidor (CU06). */
    public ISolicitudService solicitudes() {
        return solicitudes;
    }

    /** Consulta de pruebas de solo lectura, para CU09 (DEC-075). */
    public IConsultaPruebas consultaPruebas() {
        return consultaPruebas;
    }

    @Override
    public void close() throws IOException {
        sockets.close();
    }
}
