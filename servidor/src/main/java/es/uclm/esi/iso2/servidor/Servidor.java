package es.uclm.esi.iso2.servidor;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.agendas.AgendaDAO;
import es.uclm.esi.iso2.servidor.agendas.AgendaService;
import es.uclm.esi.iso2.servidor.agendas.IAgendaService;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaDAO;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaService;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaDAO;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaService;
import es.uclm.esi.iso2.servidor.auditoria.ResolutorPacienteAuditoria;
import es.uclm.esi.iso2.servidor.autenticacion.AutenticacionService;
import es.uclm.esi.iso2.servidor.autenticacion.CredencialDAO;
import es.uclm.esi.iso2.servidor.autenticacion.HasheadorContrasenas;
import es.uclm.esi.iso2.servidor.autenticacion.SesionService;
import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.citaspaciente.CitaPacienteDAO;
import es.uclm.esi.iso2.servidor.citaspaciente.CitaPacienteServiceImpl;
import es.uclm.esi.iso2.servidor.citaspaciente.ICitaPacienteService;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasDAO;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasService;
import es.uclm.esi.iso2.servidor.estadisticasglobales.EstadisticasGlobalesService;
import es.uclm.esi.iso2.servidor.estadisticasglobales.UsoMedicosDAO;
import es.uclm.esi.iso2.servidor.gestionsolicitudes.GestionSolicitudesService;
import es.uclm.esi.iso2.servidor.historial.HistorialDAO;
import es.uclm.esi.iso2.servidor.historial.HistorialService;
import es.uclm.esi.iso2.servidor.informes.AlmacenImagenesEnDisco;
import es.uclm.esi.iso2.servidor.informes.IInformeService;
import es.uclm.esi.iso2.servidor.informes.InformeDAO;
import es.uclm.esi.iso2.servidor.informes.InformeService;
import es.uclm.esi.iso2.servidor.informesoperativos.InformeOperativoDAO;
import es.uclm.esi.iso2.servidor.informesoperativos.InformeOperativoService;
import es.uclm.esi.iso2.servidor.listasespera.IListaEsperaService;
import es.uclm.esi.iso2.servidor.listasespera.ListaEsperaDAO;
import es.uclm.esi.iso2.servidor.listasespera.ListaEsperaService;
import es.uclm.esi.iso2.servidor.notificaciones.CanalNotificacionSimulado;
import es.uclm.esi.iso2.servidor.notificaciones.NotificacionDAO;
import es.uclm.esi.iso2.servidor.notificaciones.NotificacionService;
import es.uclm.esi.iso2.servidor.operaciones.EjecutorAltaPaciente;
import es.uclm.esi.iso2.servidor.operaciones.EjecutorProgramarCita;
import es.uclm.esi.iso2.servidor.operaciones.EjecutorReprogramarCitas;
import es.uclm.esi.iso2.servidor.operaciones.OperacionEnCursoDAO;
import es.uclm.esi.iso2.servidor.operaciones.OperacionEnCursoService;
import es.uclm.esi.iso2.servidor.notificaciones.PlanificadorAvisos;
import es.uclm.esi.iso2.servidor.configuracion.ConfiguracionDAO;
import es.uclm.esi.iso2.servidor.copiasseguridad.AlmacenCopias;
import es.uclm.esi.iso2.servidor.copiasseguridad.CopiaSeguridadService;
import es.uclm.esi.iso2.servidor.copiasseguridad.IVolcadorBaseDatos;
import es.uclm.esi.iso2.servidor.configuracion.ConfiguracionService;
import es.uclm.esi.iso2.servidor.integracion.IntegracionDAO;
import es.uclm.esi.iso2.servidor.integracion.IntegracionService;
import es.uclm.esi.iso2.servidor.integracion.RegistroAdaptadores;
import es.uclm.esi.iso2.servidor.opiniones.OpinionDAO;
import es.uclm.esi.iso2.servidor.opiniones.OpinionService;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteDAO;
import es.uclm.esi.iso2.servidor.pacientes.PacienteService;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.pruebas.IConsultaPruebas;
import es.uclm.esi.iso2.servidor.pruebas.PruebaDAO;
import es.uclm.esi.iso2.servidor.pruebas.PruebaService;
import es.uclm.esi.iso2.servidor.pruebas.SolicitudesDePrueba;
import es.uclm.esi.iso2.servidor.pruebas.SolicitudesDePruebaAdapter;
import es.uclm.esi.iso2.servidor.red.ManejadorPeticiones;
import es.uclm.esi.iso2.servidor.red.OperacionesAcceso;
import es.uclm.esi.iso2.servidor.red.OperacionesAgendas;
import es.uclm.esi.iso2.servidor.red.OperacionesAuditoria;
import es.uclm.esi.iso2.servidor.red.OperacionesCitas;
import es.uclm.esi.iso2.servidor.red.OperacionesCitasPaciente;
import es.uclm.esi.iso2.servidor.red.OperacionesConsultaSeguimientos;
import es.uclm.esi.iso2.servidor.red.OperacionesEnCurso;
import es.uclm.esi.iso2.servidor.red.OperacionesGestionSolicitudes;
import es.uclm.esi.iso2.servidor.red.OperacionesEstadisticas;
import es.uclm.esi.iso2.servidor.red.OperacionesEstadisticasGlobales;
import es.uclm.esi.iso2.servidor.red.OperacionesHistorial;
import es.uclm.esi.iso2.servidor.red.OperacionesInformes;
import es.uclm.esi.iso2.servidor.red.OperacionesInformesOperativos;
import es.uclm.esi.iso2.servidor.red.OperacionesListasEspera;
import es.uclm.esi.iso2.servidor.red.OperacionesNotificaciones;
import es.uclm.esi.iso2.servidor.red.OperacionesConfiguracion;
import es.uclm.esi.iso2.servidor.red.OperacionesCopiasSeguridad;
import es.uclm.esi.iso2.servidor.red.OperacionesIntegracion;
import es.uclm.esi.iso2.servidor.red.OperacionesOpinion;
import es.uclm.esi.iso2.servidor.red.OperacionesPacientes;
import es.uclm.esi.iso2.servidor.red.OperacionesPruebas;
import es.uclm.esi.iso2.servidor.red.OperacionesRolesPermisos;
import es.uclm.esi.iso2.servidor.red.OperacionesSeguimientos;
import es.uclm.esi.iso2.servidor.red.OperacionesSolicitudes;
import es.uclm.esi.iso2.servidor.red.ServidorSockets;
import es.uclm.esi.iso2.servidor.roles.IRolesPermisosService;
import es.uclm.esi.iso2.servidor.roles.RolesPermisosDAO;
import es.uclm.esi.iso2.servidor.roles.RolesPermisosService;
import es.uclm.esi.iso2.servidor.seguimientos.ConsultaSeguimientosDAO;
import es.uclm.esi.iso2.servidor.seguimientos.ConsultaSeguimientosService;
import es.uclm.esi.iso2.servidor.seguimientos.IConsultaSeguimientosService;
import es.uclm.esi.iso2.servidor.seguimientos.ISeguimientoService;
import es.uclm.esi.iso2.servidor.seguimientos.PlanificadorSeguimientos;
import es.uclm.esi.iso2.servidor.seguimientos.SeguimientoDAO;
import es.uclm.esi.iso2.servidor.seguimientos.SeguimientoService;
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
import java.util.Set;
import java.util.List;

/**
 * Monta las piezas del servidor: conexiones, servicios y operaciones del protocolo (DEC-091).
 * Cada caso de uso añade aquí sus servicios y registra sus operaciones.
 */
public final class Servidor implements AutoCloseable {

    private final ServidorSockets sockets;
    private final IPacienteService pacientes;
    private final ISolicitudService solicitudes;
    private final IConsultaPruebas consultaPruebas;
    private final ICitaPacienteService citasPaciente;
    private final IListaEsperaService listasEspera;
    private final ISeguimientoService seguimientos;
    private final IRolesPermisosService rolesPermisos;
    private final PlanificadorAvisos planificador;
    private final PlanificadorSeguimientos planificadorSeguimientos;

    private Servidor(ServidorSockets sockets, IPacienteService pacientes, ISolicitudService solicitudes,
            IConsultaPruebas consultaPruebas, ICitaPacienteService citasPaciente,
            IListaEsperaService listasEspera, ISeguimientoService seguimientos,
            IRolesPermisosService rolesPermisos,
            PlanificadorAvisos planificador, PlanificadorSeguimientos planificadorSeguimientos) {
        this.sockets = sockets;
        this.pacientes = pacientes;
        this.solicitudes = solicitudes;
        this.consultaPruebas = consultaPruebas;
        this.citasPaciente = citasPaciente;
        this.listasEspera = listasEspera;
        this.seguimientos = seguimientos;
        this.rolesPermisos = rolesPermisos;
        this.planificador = planificador;
        this.planificadorSeguimientos = planificadorSeguimientos;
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
        return crear(puerto, conexiones, directorioImagenes, false);
    }

    /**
     * Igual que {@link #crear(int, FabricaConexiones, Path)}, indicando si el servidor exige sesión
     * (CU23, DEC-162). Con {@code false}, las operaciones funcionan sin iniciar sesión como hasta
     * ahora; {@code INICIAR_SESION} y {@code CERRAR_SESION} se atienden en los dos casos. {@code Principal} lo
     * pone a {@code true} desde que el cliente envía el sobre de la sesión (CU23 cliente).
     */
    public static Servidor crear(int puerto, FabricaConexiones conexiones, Path directorioImagenes,
            boolean exigirSesion) throws SQLException, IOException {
        return crear(puerto, conexiones, directorioImagenes, exigirSesion, IVolcadorBaseDatos.NO_CONFIGURADO,
                Path.of(Configuracion.COPIAS_POR_DEFECTO));
    }

    /**
     * Igual que {@link #crear(int, FabricaConexiones, Path, boolean)}, indicando cómo se vuelca la base de
     * datos y en qué carpeta se guardan las copias de seguridad de CU24 (DEC-165 y DEC-166). Las demás
     * sobrecargas usan {@link IVolcadorBaseDatos#NO_CONFIGURADO}, que responde que la herramienta no está
     * disponible, y la carpeta {@value Configuracion#COPIAS_POR_DEFECTO}.
     */
    public static Servidor crear(int puerto, FabricaConexiones conexiones, Path directorioImagenes,
            boolean exigirSesion, IVolcadorBaseDatos volcador, Path directorioCopias)
            throws SQLException, IOException {
        try (Connection prueba = conexiones.abrir()) {
            // solo comprueba que la base de datos responde
        }
        PacienteDAO pacienteDao = new PacienteDAO(conexiones);
        // Comprobación de pacientes sin cancelación de citas: la usan CU06 y CU13 (DEC-064 y DEC-083)
        // sin crear ciclos entre PacienteService, SolicitudService y CitaService (DEC-088 y DEC-090).
        IPacienteService comprobadorPacientes = new PacienteService(pacienteDao, CancelacionCitas.NINGUNA);
        ComprobacionPaciente comprobacion = comprobadorPacientes::comprobar;
        // CU06 usa el catálogo de tipos de prueba y la comprobación de pacientes de CU12 (DEC-082 y DEC-083).
        ICatalogoPruebas catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        ISolicitudService solicitudes = new SolicitudService(
                new SolicitudDAO(conexiones), comprobadorPacientes, catalogo);
        // CU14: agendas de los recursos. CitaService las consulta para decidir el horario (DEC-122).
        IAgendaService agendas = new AgendaService(new AgendaDAO(conexiones), Clock.systemDefaultZone());
        // CU13 comprueba pacientes (DEC-064) y enlaza/libera solicitudes de CU06 (DEC-088 y DEC-089).
        ICitaService citas = new CitaService(new CitaDAO(conexiones), comprobacion, solicitudes, agendas);
        // Al dar de baja a un paciente se cancelan sus citas pendientes (DEC-048).
        IPacienteService pacientes = new PacienteService(pacienteDao, citas::cancelarCitasPendientes);

        ManejadorPeticiones manejador = new ManejadorPeticiones();
        OperacionesPacientes.registrar(manejador, pacientes);
        OperacionesCitas.registrar(manejador, citas);
        OperacionesSolicitudes.registrar(manejador, solicitudes, catalogo);

        // CU10 conectado a CU06 mediante el adaptador (DEC-090).
        SolicitudesDePrueba adaptadorSolicitudes = new SolicitudesDePruebaAdapter(solicitudes, catalogo);
        PruebaService pruebas = new PruebaService(new PruebaDAO(conexiones), citas, adaptadorSolicitudes,
                pacientes, Clock.systemDefaultZone());
        OperacionesPruebas.registrar(manejador, pruebas);
        // CU02 envía los avisos a los pacientes con el canal simulado hasta que exista un servicio real (DEC-104).
        // Comprueba pacientes con CU12, busca citas con CU13 y lee la preparación del catálogo de CU06, sin cambiar ninguno.
        NotificacionService notificaciones = new NotificacionService(new NotificacionDAO(conexiones), citas,
                catalogo, comprobacion, new CanalNotificacionSimulado(), Clock.systemDefaultZone());
        OperacionesNotificaciones.registrar(manejador, notificaciones);
        // CU09 consulta las pruebas con la interfaz de solo lectura de CU10 (DEC-075). El aviso al paciente
        // lo envía CU02 a través de INotificador (DEC-069 y DEC-104): es la línea que DEC-069 dejó prevista.
        IInformeService informes = new InformeService(new InformeDAO(conexiones), pruebas, notificaciones,
                new AlmacenImagenesEnDisco(directorioImagenes));
        OperacionesInformes.registrar(manejador, informes);
        // CU03: el paciente consulta su historial con una consulta de solo lectura (DEC-100); se identifica
        // por DNI hasta que exista CU23 (DEC-099) y se comprueba con CU12 como en CU13 (DEC-064).
        OperacionesHistorial.registrar(manejador, new HistorialService(new HistorialDAO(conexiones), comprobacion));
        // CU04: el paciente registra incidencias y encuestas de las pruebas que se ha hecho (DEC-139); se identifica
        // por DNI hasta que exista CU23 (DEC-099), se comprueba con CU12 (DEC-064) y las pruebas se leen de CU10.
        OperacionesOpinion.registrar(manejador, new OpinionService(new OpinionDAO(conexiones), comprobacion,
                Clock.systemDefaultZone()));
        // CU17: el administrador configura los tipos de prueba (la tabla que ya leen CU06, CU13 y CU14) y el
        // horario general del centro. Solo guarda y sirve los datos; no cambia a ningún otro caso de uso (DEC-147).
        OperacionesConfiguracion.registrar(manejador, new ConfiguracionService(new ConfiguracionDAO(conexiones)));
        // CU20: el administrador da de alta los sistemas hospitalarios externos (historia clínica, admisión y
        // RIS/PACS) y prueba su conexión a través de un adaptador por tipo, hoy simulado (DEC-155).
        OperacionesIntegracion.registrar(manejador, new IntegracionService(new IntegracionDAO(conexiones),
                RegistroAdaptadores.conSimulados(), Clock.systemDefaultZone()));
        // CU01: el paciente consulta y gestiona sus citas integrándose sobre la tabla cita de CU13.
        ICitaPacienteService citasPaciente = new CitaPacienteServiceImpl(
                new CitaPacienteDAO(conexiones), comprobadorPacientes, citas, Clock.systemDefaultZone());
        OperacionesCitasPaciente.registrar(manejador, citasPaciente);
        // CU22 guarda lo que el usuario lleva escrito de un alta o una cita y lo confirma con CU12 y CU13 mediante sus
        // interfaces, sin cambiarlas (DEC-112). El usuario se identifica como en DEC-099 hasta que exista CU23.
        OperacionesEnCurso.registrar(manejador, new OperacionEnCursoService(new OperacionEnCursoDAO(conexiones),
                List.of(new EjecutorAltaPaciente(pacientes), new EjecutorProgramarCita(citas),
                        new EjecutorReprogramarCitas(citas)), Clock.systemDefaultZone()));
        // CU14: operaciones de agendas (DEC-120 y DEC-123). LISTAR_RECURSOS ya lo registra CU13.
        OperacionesAgendas.registrar(manejador, agendas);
        // CU15: listas de espera reutilizando pacientes (CU12), solicitudes (CU06), citas (CU13) y agendas (CU14).
        IListaEsperaService listasEspera = new ListaEsperaService(
                new ListaEsperaDAO(conexiones), comprobadorPacientes, solicitudes, citas, agendas,
                Clock.systemDefaultZone());
        OperacionesListasEspera.registrar(manejador, listasEspera);
        // CU08: el médico consulta el detalle de sus solicitudes y las cancela con las interfaces de CU06 y CU13,
        // sin cambiarlas (DEC-083, DEC-109 y DEC-124). La búsqueda es BUSCAR_SOLICITUDES, que ya registra CU06.
        OperacionesGestionSolicitudes.registrar(manejador,
                new GestionSolicitudesService(solicitudes, citas, catalogo));
        // CU16: informes operativos con una consulta de solo lectura (DEC-126). Los recursos y los tipos de prueba
        // son los de CU13, que ya registra LISTAR_RECURSOS y LISTAR_TIPOS_PRUEBA para los filtros (DEC-127).
        OperacionesInformesOperativos.registrar(manejador, new InformeOperativoService(
                new InformeOperativoDAO(conexiones), citas, Clock.systemDefaultZone()));
        // CU07: prescripción de pruebas de seguimiento (especialización periódica de CU06) con temporizador.
        ISeguimientoService seguimientos = new SeguimientoService(
                new SeguimientoDAO(conexiones), pacientes, catalogo, solicitudes, Clock.systemDefaultZone());
        OperacionesSeguimientos.registrar(manejador, seguimientos);
        // CU05: consulta de seguimientos del paciente con una consulta de solo lectura (DEC-143 a DEC-146).
        // Reutiliza el servicio de CU07, la comprobación de CU12 y los recursos de CU13 sin modificarlos.
        IConsultaSeguimientosService consultaSeguimientos = new ConsultaSeguimientosService(
                seguimientos, pacientes, citas, new ConsultaSeguimientosDAO(conexiones), Clock.systemDefaultZone());
        OperacionesConsultaSeguimientos.registrar(manejador, consultaSeguimientos);
        // CU11: estadísticas del médico con una consulta de solo lectura (DEC-130). Los tipos de prueba y los
        // recursos son los de CU13, que ya registra LISTAR_TIPOS_PRUEBA para el filtro (DEC-131).
        OperacionesEstadisticas.registrar(manejador, new EstadisticasService(
                new EstadisticasDAO(conexiones), citas, Clock.systemDefaultZone()));
        // CU21: estadísticas globales del administrador. Reutiliza la consulta y el cálculo de CU11 sin filtrar por
        // médico y añade el uso por médico (DEC-133 a DEC-135).
        OperacionesEstadisticasGlobales.registrar(manejador, new EstadisticasGlobalesService(
                new EstadisticasDAO(conexiones), new UsoMedicosDAO(conexiones), citas, Clock.systemDefaultZone()));
        // CU24: el administrador crea copias de seguridad de la base de datos y las lista. El volcado lo hace
        // mysqldump detrás de IVolcadorBaseDatos (DEC-165) y las copias van a su carpeta (DEC-166).
        OperacionesCopiasSeguridad.registrar(manejador, new CopiaSeguridadService(volcador,
                new AlmacenCopias(directorioCopias), Clock.systemDefaultZone()));

        // CU18: gestión de roles, usuarios (sobre la tabla usuario de CU23) y matriz de permisos RBAC.
        IRolesPermisosService rolesPermisos = new RolesPermisosService(new RolesPermisosDAO(conexiones));
        OperacionesRolesPermisos.registrar(manejador, rolesPermisos);

        // CU23: iniciar y cerrar sesión. El servidor solo exige sesión cuando el cliente ya la envía (DEC-162).
        SesionService sesiones = new SesionService();
        OperacionesAcceso.registrar(manejador, new AutenticacionService(new CredencialDAO(conexiones), sesiones,
                new HasheadorContrasenas(), Clock.systemDefaultZone()), sesiones);
        if (exigirSesion) {
            manejador.exigirSesion(sesiones, Set.of(Protocolo.PING, ProtocoloAcceso.INICIAR_SESION,
                    ProtocoloAcceso.CERRAR_SESION));
            manejador.exigirPermisos(rolesPermisos::comprobarOperacion);
        }

        IAuditoriaDAO auditoriaDao = new AuditoriaDAO(conexiones);
        IAuditoriaService auditoria = new AuditoriaService(auditoriaDao, comprobadorPacientes,
                Clock.systemDefaultZone());
        manejador.configurarAuditoria(auditoria,
                new ResolutorPacienteAuditoria(pruebas, citas, solicitudes));
        OperacionesAuditoria.registrar(manejador, auditoria);

        // Revisión periódica de avisos de citas (DEC-105) y de seguimientos (CU07, RN-07), cada hora y al arrancar.
        return new Servidor(new ServidorSockets(puerto, manejador), pacientes, solicitudes, pruebas,
                citasPaciente, listasEspera, seguimientos, rolesPermisos,
                new PlanificadorAvisos(notificaciones), new PlanificadorSeguimientos(seguimientos));
    }

    public void arrancar() {
        sockets.arrancar();
        planificador.arrancar();
        planificadorSeguimientos.arrancar();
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

    /** Servicio de gestión de citas del paciente (CU01). */
    public ICitaPacienteService citasPaciente() {
        return citasPaciente;
    }

    /** Servicio de administración de listas de espera (CU15). */
    public IListaEsperaService listasEspera() {
        return listasEspera;
    }

    /** Servicio de pruebas de seguimiento (CU07, reutilizable por CU05). */
    public ISeguimientoService seguimientos() {
        return seguimientos;
    }

    /** Servicio de gestión de roles y permisos (CU18). */
    public IRolesPermisosService rolesPermisos() {
        return rolesPermisos;
    }

    @Override
    public void close() throws IOException {
        planificadorSeguimientos.close();
        planificador.close();
        sockets.close();
    }
}
