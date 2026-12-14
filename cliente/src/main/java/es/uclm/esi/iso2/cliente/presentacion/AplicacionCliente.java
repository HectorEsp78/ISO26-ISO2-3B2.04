package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.GestorAgendasCliente;
import es.uclm.esi.iso2.cliente.logica.GestorCitasCliente;
import es.uclm.esi.iso2.cliente.logica.GestorCitasPacienteCliente;
import es.uclm.esi.iso2.cliente.logica.GestorEstadisticasCliente;
import es.uclm.esi.iso2.cliente.logica.GestorConfiguracionCliente;
import es.uclm.esi.iso2.cliente.logica.GestorIntegracionesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorEstadisticasGlobalesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorConsultaSeguimientosCliente;
import es.uclm.esi.iso2.cliente.logica.GestorHistorialCliente;
import es.uclm.esi.iso2.cliente.logica.GestorInformesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorInformesOperativosCliente;
import es.uclm.esi.iso2.cliente.logica.GestorListasEsperaCliente;
import es.uclm.esi.iso2.cliente.logica.GestorNotificacionesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorOpinionCliente;
import es.uclm.esi.iso2.cliente.logica.GestorOperacionesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorPacientesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorPruebasCliente;
import es.uclm.esi.iso2.cliente.logica.GestorGestionSolicitudesCliente;
import es.uclm.esi.iso2.cliente.logica.GestorSeguimientosCliente;
import es.uclm.esi.iso2.cliente.logica.GestorSolicitudesCliente;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicio;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioAgendas;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioCitasPaciente;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioEstadisticas;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioHistorial;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioListasEspera;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioNotificaciones;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioOperaciones;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioConfiguracion;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioIntegracion;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioInformes;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioInformesOperativos;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioPruebas;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioGestionSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.FabricaServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.IServicioCitasPaciente;
import es.uclm.esi.iso2.cliente.servicio.IServicioListasEspera;
import es.uclm.esi.iso2.cliente.servicio.IServicioSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.ServicioAgendas;
import es.uclm.esi.iso2.cliente.servicio.ServicioAgendasSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitasPacienteSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitasSocket;
import es.uclm.esi.iso2.cliente.servicio.IServicioConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.ServicioConsultaSeguimientosSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioHistorial;
import es.uclm.esi.iso2.cliente.servicio.ServicioHistorialSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioListasEsperaSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioNotificaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformes;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesOperativos;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesOperativosSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioPruebas;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientes;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientesSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioGestionSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioGestionSolicitudesSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioSeguimientosSocket;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudesSocket;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.function.Supplier;

/**
 * Aplicación JavaFX del cliente. Mientras no exista CU23, arranca en una ventana con pestañas para
 * navegar por los casos de uso disponibles (DEC-059), o en una pantalla concreta si se indica
 * {@link #PROPIEDAD_PANTALLA}.
 */
public class AplicacionCliente extends Application {

    /**
     * Con {@code -Dradiodiagnostico.pantalla=menu} (por defecto) se abre la ventana con las
     * pestañas correspondientes al rol indicado en {@link #PROPIEDAD_ROL} ({@code administrativo},
     * {@code medico}, {@code paciente} o {@code administrador}, que es el de CU21). También se puede abrir una pantalla concreta:
     * {@code pacientes} (CU12), {@code citas} (CU13), {@code agendas} (CU14),
     * {@code disponibilidad} (CU14), {@code listasespera} (CU15), {@code miscitas} (CU01),
     * {@code historial} (CU03), {@code notificaciones} (CU02), {@code solicitudes} (CU06),
     * {@code missolicitudes} (CU08), {@code pruebas} (CU10), {@code informes} (CU09),
     * {@code informesoperativos} (CU16), {@code estadisticas} (CU11, en la ventana del médico) o
     * {@code estadisticasglobales} (CU21), {@code configuracion} (CU17) o {@code integraciones} (CU20), las tres en la
     * ventana del administrador.
     */
    public static final String PROPIEDAD_PANTALLA = "radiodiagnostico.pantalla";
    public static final String PROPIEDAD_ROL = "radiodiagnostico.rol";
    public static final String ROL_ADMINISTRATIVO = "administrativo";
    public static final String ROL_MEDICO = "medico";
    public static final String ROL_PACIENTE = "paciente";
    /** Rol provisional de CU21, hasta que CU18 defina los roles (DEC-136). */
    public static final String ROL_ADMINISTRADOR = "administrador";
    public static final String PANTALLA_MENU = "menu";
    public static final String PANTALLA_PACIENTES = "pacientes";
    public static final String PANTALLA_CITAS = "citas";
    public static final String PANTALLA_AGENDAS = "agendas";
    public static final String PANTALLA_DISPONIBILIDAD = "disponibilidad";
    public static final String PANTALLA_LISTAS_ESPERA = "listasespera";
    public static final String PANTALLA_MIS_CITAS = "miscitas";
    public static final String PANTALLA_PRUEBAS = "pruebas";
    public static final String PANTALLA_SOLICITUDES = "solicitudes";
    public static final String PANTALLA_SEGUIMIENTOS = "seguimientos";
    public static final String PANTALLA_MIS_SOLICITUDES = "missolicitudes";
    public static final String PANTALLA_INFORMES = "informes";
    public static final String PANTALLA_INFORMES_OPERATIVOS = "informesoperativos";
    public static final String PANTALLA_HISTORIAL = "historial";
    public static final String PANTALLA_NOTIFICACIONES = "notificaciones";
    public static final String PANTALLA_INCIDENCIAS = "incidencias";
    public static final String PANTALLA_MIS_SEGUIMIENTOS = "mis-seguimientos";
    public static final String PANTALLA_ESTADISTICAS = "estadisticas";
    public static final String PANTALLA_ESTADISTICAS_GLOBALES = "estadisticasglobales";
    public static final String PANTALLA_CONFIGURACION = "configuracion";
    public static final String PANTALLA_INTEGRACIONES = "integraciones";

    @Override
    public void start(Stage ventana) throws IOException {
        String pantalla = System.getProperty(PROPIEDAD_PANTALLA);
        if (PANTALLA_PACIENTES.equals(pantalla)) {
            abrirPacientes(ventana);
            return;
        }
        if (PANTALLA_CITAS.equals(pantalla)) {
            abrirCitas(ventana);
            return;
        }
        if (PANTALLA_AGENDAS.equals(pantalla)) {
            abrirAgendas(ventana);
            return;
        }
        if (PANTALLA_DISPONIBILIDAD.equals(pantalla)) {
            abrirDisponibilidad(ventana);
            return;
        }
        if (PANTALLA_LISTAS_ESPERA.equals(pantalla)) {
            abrirListasEspera(ventana);
            return;
        }
        if (PANTALLA_MIS_CITAS.equals(pantalla)) {
            abrirMisCitas(ventana);
            return;
        }
        if (PANTALLA_PRUEBAS.equals(pantalla)) {
            abrirPruebas(ventana);
            return;
        }
        if (PANTALLA_SOLICITUDES.equals(pantalla)) {
            abrirSolicitudes(ventana);
            return;
        }
        if (PANTALLA_SEGUIMIENTOS.equals(pantalla)) {
            abrirSeguimientos(ventana);
            return;
        }
        if (PANTALLA_MIS_SOLICITUDES.equals(pantalla)) {
            abrirMisSolicitudes(ventana);
            return;
        }
        if (PANTALLA_INFORMES.equals(pantalla)) {
            abrirInformes(ventana);
            return;
        }
        if (PANTALLA_INFORMES_OPERATIVOS.equals(pantalla)) {
            abrirInformesOperativos(ventana);
            return;
        }
        if (PANTALLA_HISTORIAL.equals(pantalla)) {
            abrirMenuPaciente(ventana, PANTALLA_HISTORIAL);
            return;
        }
        if (PANTALLA_NOTIFICACIONES.equals(pantalla)) {
            abrirMenuPaciente(ventana, PANTALLA_NOTIFICACIONES);
            return;
        }
        if (PANTALLA_INCIDENCIAS.equals(pantalla)) {
            abrirMenuPaciente(ventana, PANTALLA_INCIDENCIAS);
            return;
        }
        if (PANTALLA_MIS_SEGUIMIENTOS.equals(pantalla)) {
            abrirMenuPaciente(ventana, PANTALLA_MIS_SEGUIMIENTOS);
            return;
        }
        if (PANTALLA_ESTADISTICAS.equals(pantalla)) {
            abrirMenuMedico(ventana, PANTALLA_ESTADISTICAS);
            return;
        }
        if (PANTALLA_ESTADISTICAS_GLOBALES.equals(pantalla)) {
            abrirMenuAdministrador(ventana);
            return;
        }
        if (PANTALLA_CONFIGURACION.equals(pantalla) || PANTALLA_INTEGRACIONES.equals(pantalla)) {
            abrirMenuAdministrador(ventana, pantalla);
            return;
        }
        abrirMenuPorRol(ventana);
    }

    /** Ventana con las pestañas correspondientes al rol de lanzamiento (provisional hasta CU23/CU18). */
    private void abrirMenuPorRol(Stage ventana) {
        String rol = System.getProperty(PROPIEDAD_ROL, ROL_ADMINISTRATIVO).strip().toLowerCase();
        if (ROL_ADMINISTRATIVO.equals(rol)) {
            abrirMenuAdministrativo(ventana);
            return;
        }
        if (ROL_MEDICO.equals(rol)) {
            abrirMenuMedico(ventana);
            return;
        }
        if (ROL_PACIENTE.equals(rol)) {
            abrirMenuPaciente(ventana);
            return;
        }
        if (ROL_ADMINISTRADOR.equals(rol)) {
            abrirMenuAdministrador(ventana);
            return;
        }
        new Alert(Alert.AlertType.ERROR,
                "Rol no válido en -D" + PROPIEDAD_ROL + ": '" + rol
                        + "'. Valores permitidos: administrativo, medico, paciente, administrador.")
                .showAndWait();
    }

    private void abrirMenuAdministrativo(Stage ventana) {
        ServicioPacientes servicioPacientes;
        try {
            servicioPacientes = FabricaServicio.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }

        TabPane pestanas = new TabPane();
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tabPacientes = crearPestana("Pacientes (CU12)", () -> cargarPacientes(servicioPacientes));
        Tab tabCitas = crearPestana("Citas médicas (CU13)", this::cargarCitas);
        Tab tabAgendas = crearPestana("Agendas (CU14)", this::cargarAgendas);
        Tab tabListasEspera = crearPestana("Listas de espera (CU15)", this::cargarListasEspera);

        Tab tabOperaciones = crearPestana("Operaciones guardadas (CU22)", this::cargarOperaciones);
        Tab tabInformesOperativos = crearPestana("Informes operativos (CU16)", this::cargarInformesOperativos);

        pestanas.getTabs().addAll(tabPacientes, tabCitas, tabAgendas, tabListasEspera, tabOperaciones,
                tabInformesOperativos);
        cargarContenidoSiVacio(tabPacientes, () -> cargarPacientes(servicioPacientes));

        mostrarVentanaPestanas(ventana, pestanas,
                "Radiodiagnóstico · Personal Administrativo" + descripcion(servicioPacientes));
    }

    private void abrirMenuAdministrador(Stage ventana) {
        abrirMenuAdministrador(ventana, PANTALLA_ESTADISTICAS_GLOBALES);
    }

    /**
     * Ventana del administrador del sistema (provisional hasta CU18), con las estadísticas globales (CU21), la
     * configuración del sistema (CU17, DEC-152) y los sistemas externos (CU20, DEC-158).
     *
     * @param inicial pantalla que se abre primero
     */
    private void abrirMenuAdministrador(Stage ventana, String inicial) {
        TabPane pestanas = new TabPane();
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tabEstadisticasGlobales = crearPestana("Estadísticas globales (CU21)", this::cargarEstadisticasGlobales);
        Tab tabConfiguracion = crearPestana("Configuración (CU17)", this::cargarConfiguracion);
        Tab tabIntegraciones = crearPestana("Sistemas externos (CU20)", this::cargarIntegraciones);
        pestanas.getTabs().addAll(tabEstadisticasGlobales, tabConfiguracion, tabIntegraciones);
        if (PANTALLA_CONFIGURACION.equals(inicial)) {
            pestanas.getSelectionModel().select(tabConfiguracion);
            cargarContenidoSiVacio(tabConfiguracion, this::cargarConfiguracion);
        } else if (PANTALLA_INTEGRACIONES.equals(inicial)) {
            pestanas.getSelectionModel().select(tabIntegraciones);
            cargarContenidoSiVacio(tabIntegraciones, this::cargarIntegraciones);
        } else {
            cargarContenidoSiVacio(tabEstadisticasGlobales, this::cargarEstadisticasGlobales);
        }

        mostrarVentanaPestanas(ventana, pestanas, "Radiodiagnóstico · Administrador del sistema");
    }

    private void abrirMenuMedico(Stage ventana) {
        abrirMenuMedico(ventana, PANTALLA_SOLICITUDES);
    }

    /**
     * @param pestanaInicial pestaña que se muestra al abrir: {@link #PANTALLA_SOLICITUDES} o
     *                       {@link #PANTALLA_ESTADISTICAS} (CU11)
     */
    private void abrirMenuMedico(Stage ventana, String pestanaInicial) {
        ServicioSolicitudes servicioSolicitudes;
        try {
            servicioSolicitudes = FabricaServicioSolicitudes.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }

        TabPane pestanas = new TabPane();
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tabSolicitudes = crearPestana("Solicitudes (CU06)", () -> cargarSolicitudes(servicioSolicitudes));
        Tab tabSeguimientos = crearPestana("Seguimientos (CU07)", this::cargarSeguimientos);
        Tab tabMisSolicitudes = crearPestana("Mis solicitudes (CU08)", this::cargarMisSolicitudes);
        Tab tabPruebas = crearPestana("Pruebas (CU10)", this::cargarPruebas);
        Tab tabInformes = crearPestana("Informes (CU09)", this::cargarInformes);
        Tab tabDisponibilidad = crearPestana("Disponibilidad (CU14)", this::cargarDisponibilidad);
        Tab tabEstadisticas = crearPestana("Mis estadísticas (CU11)", this::cargarEstadisticas);

        pestanas.getTabs().addAll(tabSolicitudes, tabSeguimientos, tabMisSolicitudes, tabPruebas, tabInformes,
                tabDisponibilidad, tabEstadisticas);
        if (PANTALLA_ESTADISTICAS.equals(pestanaInicial)) {
            pestanas.getSelectionModel().select(tabEstadisticas);
            cargarContenidoSiVacio(tabEstadisticas, this::cargarEstadisticas);
        } else {
            cargarContenidoSiVacio(tabSolicitudes, () -> cargarSolicitudes(servicioSolicitudes));
        }

        String donde = servicioSolicitudes instanceof ServicioSolicitudesSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        mostrarVentanaPestanas(ventana, pestanas, "Radiodiagnóstico · Médico" + donde);
    }

    /**
     * Ventana del paciente (provisional hasta CU23) con las pestañas de CU01 (Mis Citas), CU03
     * (Mi historial de pruebas), CU02 (Mis notificaciones) y CU04 (Incidencias y encuestas). El paciente se identifica con
     * {@code -Dradiodiagnostico.paciente} o escribiendo su DNI/NIE en la pantalla (DEC-099 y
     * DEC-107).
     */
    private void abrirMenuPaciente(Stage ventana) {
        abrirMenuPaciente(ventana, PANTALLA_MIS_CITAS);
    }

    /**
     * @param pestanaInicial pestaña que se muestra al abrir: {@link #PANTALLA_MIS_CITAS},
     *                       {@link #PANTALLA_HISTORIAL}, {@link #PANTALLA_NOTIFICACIONES},
     *                       {@link #PANTALLA_INCIDENCIAS} o {@link #PANTALLA_MIS_SEGUIMIENTOS}
     */
    private void abrirMenuPaciente(Stage ventana, String pestanaInicial) {
        IServicioCitasPaciente servicioCitasPaciente;
        ServicioHistorial servicioHistorial;
        ServicioNotificaciones servicioNotificaciones;
        ServicioOpinion servicioOpinion;
        IServicioConsultaSeguimientos servicioConsultaSeguimientos;
        try {
            servicioCitasPaciente = FabricaServicioCitasPaciente.crear(System::getProperty);
            servicioHistorial = FabricaServicioHistorial.crear(System::getProperty);
            servicioNotificaciones = FabricaServicioNotificaciones.crear(System::getProperty);
            servicioOpinion = FabricaServicioOpinion.crear(System::getProperty);
            servicioConsultaSeguimientos = FabricaServicioConsultaSeguimientos.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }

        TabPane pestanas = new TabPane();
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tabMisCitas = crearPestana("Mis Citas (CU01)", () -> cargarMisCitas(servicioCitasPaciente));
        Tab tabHistorial = crearPestana("Mi historial de pruebas (CU03)", () -> cargarHistorial(servicioHistorial));
        Tab tabNotificaciones = crearPestana("Mis notificaciones (CU02)",
                () -> cargarNotificaciones(servicioNotificaciones));
        Tab tabOpinion = crearPestana("Incidencias y encuestas (CU04)", () -> cargarOpinion(servicioOpinion));
        Tab tabMisSeguimientos = crearPestana("Mis seguimientos (CU05)",
                () -> cargarMisSeguimientos(servicioConsultaSeguimientos));
        pestanas.getTabs().addAll(tabMisCitas, tabHistorial, tabNotificaciones, tabOpinion, tabMisSeguimientos);

        if (PANTALLA_HISTORIAL.equals(pestanaInicial)) {
            pestanas.getSelectionModel().select(tabHistorial);
            cargarContenidoSiVacio(tabHistorial, () -> cargarHistorial(servicioHistorial));
        } else if (PANTALLA_NOTIFICACIONES.equals(pestanaInicial)) {
            pestanas.getSelectionModel().select(tabNotificaciones);
            cargarContenidoSiVacio(tabNotificaciones, () -> cargarNotificaciones(servicioNotificaciones));
        } else if (PANTALLA_INCIDENCIAS.equals(pestanaInicial)) {
            pestanas.getSelectionModel().select(tabOpinion);
            cargarContenidoSiVacio(tabOpinion, () -> cargarOpinion(servicioOpinion));
        } else if (PANTALLA_MIS_SEGUIMIENTOS.equals(pestanaInicial)) {
            pestanas.getSelectionModel().select(tabMisSeguimientos);
            cargarContenidoSiVacio(tabMisSeguimientos, () -> cargarMisSeguimientos(servicioConsultaSeguimientos));
        } else {
            cargarContenidoSiVacio(tabMisCitas, () -> cargarMisCitas(servicioCitasPaciente));
        }

        String donde = servicioHistorial instanceof ServicioHistorialSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        mostrarVentanaPestanas(ventana, pestanas, "Radiodiagnóstico · Paciente" + donde);
    }

    private void mostrarVentanaPestanas(Stage ventana, TabPane pestanas, String titulo) {
        Scene escena = new Scene(pestanas, 1100, 660);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle(titulo);
        ventana.setMinWidth(980);
        ventana.setMinHeight(540);
        ventana.setScene(escena);
        ventana.show();
    }

    private Tab crearPestana(String titulo, Supplier<Parent> cargador) {
        Tab tab = new Tab(titulo);
        tab.setClosable(false);
        tab.setOnSelectionChanged(evento -> {
            if (tab.isSelected()) {
                cargarContenidoSiVacio(tab, cargador);
            }
        });
        return tab;
    }

    private void cargarContenidoSiVacio(Tab tab, Supplier<Parent> cargador) {
        if (tab.getContent() != null) {
            return;
        }
        try {
            tab.setContent(cargador.get());
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
        } catch (RuntimeException e) {
            new Alert(Alert.AlertType.ERROR, "No se pudo cargar la pantalla: " + e.getMessage()).showAndWait();
        }
    }

    private Parent cargarPacientes(ServicioPacientes servicio) {
        GestorPacientesCliente gestor = new GestorPacientesCliente(servicio);
        return cargarFxml("PantallaBusquedaPacientes.fxml", () -> new PantallaBusquedaPacientes(gestor));
    }

    private Parent cargarCitas() {
        ServicioCitas servicio = FabricaServicioCitas.crear(System::getProperty);
        GestorCitasCliente gestor = new GestorCitasCliente(servicio);
        return cargarFxml("PantallaBusquedaCitas.fxml", () -> new PantallaBusquedaCitas(gestor));
    }

    private Parent cargarAgendas() {
        ServicioAgendas servicio = FabricaServicioAgendas.crear(System::getProperty);
        GestorAgendasCliente gestor = new GestorAgendasCliente(servicio);
        return cargarFxml("PantallaAgendas.fxml", () -> new PantallaAgendas(gestor));
    }

    private Parent cargarDisponibilidad() {
        ServicioAgendas servicio = FabricaServicioAgendas.crear(System::getProperty);
        GestorAgendasCliente gestor = new GestorAgendasCliente(servicio);
        return cargarFxml("PantallaDisponibilidad.fxml", () -> new PantallaDisponibilidad(gestor));
    }

    private Parent cargarListasEspera() {
        IServicioListasEspera servicio = FabricaServicioListasEspera.crear(System::getProperty);
        GestorListasEsperaCliente gestor = new GestorListasEsperaCliente(servicio);
        return cargarFxml("PantallaListasEspera.fxml", () -> new PantallaListasEspera(gestor));
    }

    private Parent cargarOperaciones() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(
                FabricaServicioOperaciones.crear(System::getProperty),
                FabricaServicioOperaciones.usuario(System::getProperty));
        return cargarFxml("PantallaOperaciones.fxml", () -> new PantallaOperaciones(gestor));
    }

    private Parent cargarSolicitudes(ServicioSolicitudes servicio) {
        GestorSolicitudesCliente gestor = new GestorSolicitudesCliente(servicio,
                FabricaServicioSolicitudes.idMedico(System::getProperty));
        return cargarFxml("PantallaSolicitudes.fxml", () -> new PantallaSolicitudes(gestor));
    }

    /** CU08: el médico consulta y cancela sus solicitudes (DEC-109 y DEC-124). */
    private Parent cargarMisSolicitudes() {
        ServicioGestionSolicitudes servicio = FabricaServicioGestionSolicitudes.crear(System::getProperty);
        GestorGestionSolicitudesCliente gestor = new GestorGestionSolicitudesCliente(servicio,
                FabricaServicioGestionSolicitudes.idMedico(System::getProperty));
        return cargarFxml("PantallaGestionSolicitudes.fxml", () -> new PantallaGestionSolicitudes(gestor));
    }

    /** CU11: el médico consulta las estadísticas de sus solicitudes (DEC-132). */
    private Parent cargarEstadisticas() {
        GestorEstadisticasCliente gestor = new GestorEstadisticasCliente(
                FabricaServicioEstadisticas.crear(System::getProperty),
                FabricaServicioEstadisticas.idMedico(System::getProperty));
        return cargarFxml("PantallaEstadisticas.fxml", () -> new PantallaEstadisticas(gestor));
    }

    /** CU17: el administrador configura los tipos de prueba y el horario del centro (DEC-152). */
    private Parent cargarConfiguracion() {
        GestorConfiguracionCliente gestor = new GestorConfiguracionCliente(
                FabricaServicioConfiguracion.crear(System::getProperty));
        return cargarFxml("PantallaConfiguracion.fxml", () -> new PantallaConfiguracion(gestor));
    }

    /** CU20: el administrador da de alta los sistemas hospitalarios externos y prueba su conexión (DEC-158). */
    private Parent cargarIntegraciones() {
        GestorIntegracionesCliente gestor = new GestorIntegracionesCliente(
                FabricaServicioIntegracion.crear(System::getProperty));
        return cargarFxml("PantallaIntegraciones.fxml", () -> new PantallaIntegraciones(gestor));
    }

    /** CU21: el administrador consulta las estadísticas de todas las solicitudes (DEC-136). */
    private Parent cargarEstadisticasGlobales() {
        GestorEstadisticasGlobalesCliente gestor = new GestorEstadisticasGlobalesCliente(
                FabricaServicioEstadisticas.crearGlobales(System::getProperty));
        return cargarFxml("PantallaEstadisticasGlobales.fxml", () -> new PantallaEstadisticasGlobales(gestor));
    }

    private Parent cargarPruebas() {
        ServicioPruebas servicio = FabricaServicioPruebas.crear(System::getProperty);
        GestorPruebasCliente gestor = new GestorPruebasCliente(servicio,
                FabricaServicioPruebas.idMedico(System::getProperty));
        return cargarFxml("PantallaPruebas.fxml", () -> new PantallaPruebas(gestor));
    }

    private Parent cargarInformes() {
        ServicioInformes servicio = FabricaServicioInformes.crear(System::getProperty);
        GestorInformesCliente gestor = new GestorInformesCliente(servicio);
        return cargarFxml("PantallaBusquedaInformes.fxml", () -> new PantallaBusquedaInformes(gestor));
    }

    private Parent cargarInformesOperativos() {
        return cargarInformesOperativos(FabricaServicioInformesOperativos.crear(System::getProperty));
    }

    private Parent cargarInformesOperativos(ServicioInformesOperativos servicio) {
        GestorInformesOperativosCliente gestor = new GestorInformesOperativosCliente(servicio);
        return cargarFxml("PantallaInformesOperativos.fxml", () -> new PantallaInformesOperativos(gestor));
    }

    private Parent cargarSeguimientos() {
        return cargarSeguimientos(FabricaServicioSeguimientos.crear(System::getProperty));
    }

    private Parent cargarSeguimientos(IServicioSeguimientos servicio) {
        GestorSeguimientosCliente gestor = new GestorSeguimientosCliente(servicio);
        return cargarFxml("PantallaSeguimientos.fxml", () -> new PantallaSeguimientos(gestor));
    }

    private Parent cargarHistorial(ServicioHistorial servicio) {
        GestorHistorialCliente gestor = new GestorHistorialCliente(servicio);
        String dni = FabricaServicioHistorial.dniPaciente(System::getProperty);
        return cargarFxml("PantallaHistorial.fxml", () -> new PantallaHistorial(gestor, dni));
    }

    private Parent cargarMisSeguimientos(IServicioConsultaSeguimientos servicio) {
        GestorConsultaSeguimientosCliente gestor = new GestorConsultaSeguimientosCliente(servicio);
        String dni = FabricaServicioConsultaSeguimientos.dniPaciente(System::getProperty);
        return cargarFxml("PantallaMisSeguimientos.fxml", () -> new PantallaMisSeguimientos(gestor, dni));
    }

    private Parent cargarOpinion(ServicioOpinion servicio) {
        GestorOpinionCliente gestor = new GestorOpinionCliente(servicio);
        String dni = FabricaServicioOpinion.dniPaciente(System::getProperty);
        return cargarFxml("PantallaOpinion.fxml", () -> new PantallaOpinion(gestor, dni));
    }

    private Parent cargarNotificaciones(ServicioNotificaciones servicio) {
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(servicio,
                FabricaServicioNotificaciones.dniPaciente(System::getProperty));
        return cargarFxml("PantallaNotificaciones.fxml", () -> new PantallaNotificaciones(gestor));
    }

    private Parent cargarMisCitas(IServicioCitasPaciente servicio) {
        GestorCitasPacienteCliente gestor = new GestorCitasPacienteCliente(servicio,
                FabricaServicioCitasPaciente.dniPaciente(System::getProperty));
        return cargarFxml("PantallaMisCitas.fxml", () -> new PantallaMisCitas(gestor));
    }

    private Parent cargarFxml(String recurso, Supplier<Object> fabricaControlador) {
        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource(recurso));
            cargador.setControllerFactory(tipo -> fabricaControlador.get());
            return cargador.load();
        } catch (IOException e) {
            throw new IllegalStateException("Error al cargar " + recurso, e);
        }
    }

    private void abrirPacientes(Stage ventana) throws IOException {
        ServicioPacientes servicio;
        try {
            servicio = FabricaServicio.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorPacientesCliente gestor = new GestorPacientesCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaBusquedaPacientes.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaBusquedaPacientes(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 820, 560);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Gestión de pacientes" + descripcion(servicio));
        ventana.setMinWidth(700);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    private static String descripcion(ServicioPacientes servicio) {
        if (servicio instanceof ServicioPacientesSocket socket) {
            return " · servidor " + socket.host() + ":" + socket.puerto();
        }
        return " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
    }

    /** Pantalla de CU13, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirCitas(Stage ventana) throws IOException {
        ServicioCitas servicio;
        try {
            servicio = FabricaServicioCitas.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorCitasCliente gestor = new GestorCitasCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaBusquedaCitas.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaBusquedaCitas(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1020, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioCitasSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Gestión de citas" + donde);
        ventana.setMinWidth(900);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU14 (administración de agendas), provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirAgendas(Stage ventana) throws IOException {
        ServicioAgendas servicio;
        try {
            servicio = FabricaServicioAgendas.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorAgendasCliente gestor = new GestorAgendasCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaAgendas.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaAgendas(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1080, 640);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Agendas de recursos" + descripcionAgendas(servicio));
        ventana.setMinWidth(940);
        ventana.setMinHeight(520);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU14 (disponibilidad), provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirDisponibilidad(Stage ventana) throws IOException {
        ServicioAgendas servicio;
        try {
            servicio = FabricaServicioAgendas.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorAgendasCliente gestor = new GestorAgendasCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaDisponibilidad.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaDisponibilidad(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1020, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Disponibilidad de recursos" + descripcionAgendas(servicio));
        ventana.setMinWidth(900);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    private static String descripcionAgendas(ServicioAgendas servicio) {
        if (servicio instanceof ServicioAgendasSocket socket) {
            return " · servidor " + socket.host() + ":" + socket.puerto();
        }
        return " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
    }

    /** Pantalla de CU10, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirPruebas(Stage ventana) throws IOException {
        ServicioPruebas servicio;
        try {
            servicio = FabricaServicioPruebas.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorPruebasCliente gestor = new GestorPruebasCliente(servicio,
                FabricaServicioPruebas.idMedico(System::getProperty));

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaPruebas.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaPruebas(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 900, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Registro de pruebas");
        ventana.setMinWidth(760);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU06, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirSolicitudes(Stage ventana) throws IOException {
        ServicioSolicitudes servicio;
        try {
            servicio = FabricaServicioSolicitudes.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorSolicitudesCliente gestor = new GestorSolicitudesCliente(servicio,
                FabricaServicioSolicitudes.idMedico(System::getProperty));

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaSolicitudes.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaSolicitudes(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 960, 640);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioSolicitudesSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Solicitudes de pruebas" + donde);
        ventana.setMinWidth(820);
        ventana.setMinHeight(520);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU08, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirMisSolicitudes(Stage ventana) {
        ServicioGestionSolicitudes servicio;
        try {
            servicio = FabricaServicioGestionSolicitudes.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorGestionSolicitudesCliente gestor = new GestorGestionSolicitudesCliente(servicio,
                FabricaServicioGestionSolicitudes.idMedico(System::getProperty));
        Parent raiz = cargarFxml("PantallaGestionSolicitudes.fxml", () -> new PantallaGestionSolicitudes(gestor));

        Scene escena = new Scene(raiz, 1000, 700);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioGestionSolicitudesSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Mis solicitudes de pruebas" + donde);
        ventana.setMinWidth(860);
        ventana.setMinHeight(560);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU09, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirInformes(Stage ventana) throws IOException {
        ServicioInformes servicio;
        try {
            servicio = FabricaServicioInformes.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorInformesCliente gestor = new GestorInformesCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaBusquedaInformes.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaBusquedaInformes(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1080, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioInformesSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Informes diagnósticos" + donde);
        ventana.setMinWidth(980);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU16, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirInformesOperativos(Stage ventana) {
        ServicioInformesOperativos servicio;
        try {
            servicio = FabricaServicioInformesOperativos.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        Parent raiz = cargarInformesOperativos(servicio);

        Scene escena = new Scene(raiz, 1040, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioInformesOperativosSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Informes operativos" + donde);
        ventana.setMinWidth(900);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU07, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirSeguimientos(Stage ventana) {
        IServicioSeguimientos servicio;
        try {
            servicio = FabricaServicioSeguimientos.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        Parent raiz = cargarSeguimientos(servicio);

        Scene escena = new Scene(raiz, 1040, 620);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        String donde = servicio instanceof ServicioSeguimientosSocket socket
                ? " · servidor " + socket.host() + ":" + socket.puerto()
                : " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
        ventana.setTitle("Radiodiagnóstico · Pruebas de seguimiento" + donde);
        ventana.setMinWidth(900);
        ventana.setMinHeight(500);
        ventana.setScene(escena);
        ventana.show();
    }

    /** Pantalla de CU01, provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirMisCitas(Stage ventana) throws IOException {
        IServicioCitasPaciente servicio;
        try {
            servicio = FabricaServicioCitasPaciente.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorCitasPacienteCliente gestor = new GestorCitasPacienteCliente(servicio,
                FabricaServicioCitasPaciente.dniPaciente(System::getProperty));

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaMisCitas.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaMisCitas(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1020, 600);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Mis Citas" + descripcionCitasPaciente(servicio));
        ventana.setMinWidth(900);
        ventana.setMinHeight(480);
        ventana.setScene(escena);
        ventana.show();
    }

    private static String descripcionCitasPaciente(IServicioCitasPaciente servicio) {
        if (servicio instanceof ServicioCitasPacienteSocket socket) {
            return " · servidor " + socket.host() + ":" + socket.puerto();
        }
        return " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
    }

    /** Pantalla de CU15 (listas de espera), provisional hasta que CU23 ofrezca el menú principal. */
    private void abrirListasEspera(Stage ventana) throws IOException {
        IServicioListasEspera servicio;
        try {
            servicio = FabricaServicioListasEspera.crear(System::getProperty);
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, "Configuración no válida: " + e.getMessage()).showAndWait();
            return;
        }
        GestorListasEsperaCliente gestor = new GestorListasEsperaCliente(servicio);

        FXMLLoader cargador = new FXMLLoader(getClass().getResource("PantallaListasEspera.fxml"));
        cargador.setControllerFactory(tipo -> new PantallaListasEspera(gestor));
        Parent raiz = cargador.load();

        Scene escena = new Scene(raiz, 1080, 640);
        escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        ventana.setTitle("Radiodiagnóstico · Listas de espera" + descripcionListasEspera(servicio));
        ventana.setMinWidth(960);
        ventana.setMinHeight(540);
        ventana.setScene(escena);
        ventana.show();
    }

    private static String descripcionListasEspera(IServicioListasEspera servicio) {
        if (servicio instanceof ServicioListasEsperaSocket socket) {
            return " · servidor " + socket.host() + ":" + socket.puerto();
        }
        return " · MODO SIN SERVIDOR (datos de ejemplo, no se guardan)";
    }
}